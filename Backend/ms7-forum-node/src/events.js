import amqp from 'amqplib'
import { dateText } from './database.js'

const EXCHANGE = 'peerlearn.events'
const COURSE_QUEUE = 'forum.course-created'
const POST_QUEUE = 'analytics.post-created'
const RETRY_MS = 3000

const withTimeout = (promise, ms) => {
  let timer
  const limit = new Promise((_, reject) => { timer = setTimeout(() => reject(new Error('No answer from RabbitMQ')), ms) })
  return Promise.race([promise, limit]).finally(() => clearTimeout(timer))
}

/** Connexion a RabbitMQ, refaite toute seule apres une panne. */
export function createBroker(url, { knownCourses }) {
  let connection = null
  let channel = null
  let timer
  let stopped = false

  async function onCourseCreated(target, message) {
    if (!message) return
    let event
    try {
      event = JSON.parse(message.content.toString())
    } catch {
      return target.nack(message, false, false) // message illisible : inutile de le relire
    }
    try {
      if (event?.courseId) {
        await knownCourses.updateOne({ _id: event.courseId }, { $set: { title: event.title } }, { upsert: true })
      }
      target.ack(message)
    } catch (e) {
      console.warn(`CourseCreated not saved, will retry: ${e.message}`)
      setTimeout(() => { if (target === channel) target.nack(message) }, RETRY_MS)
    }
  }

  function lost() {
    if (!connection) return
    connection = null
    channel = null
    if (!stopped) timer = setTimeout(connect, RETRY_MS)
  }

  async function connect() {
    let opened
    try {
      opened = await amqp.connect(url, { timeout: 5000 })
      opened.on('error', () => {}) // suivi de "close"
      const ready = await opened.createConfirmChannel()
      ready.on('error', (e) => console.warn(`RabbitMQ: ${e.message}`))
      ready.on('close', () => { if (ready === channel) opened.close().catch(() => {}) })
      await ready.assertExchange(EXCHANGE, 'topic', { durable: true })
      await ready.assertQueue(COURSE_QUEUE, { durable: true })
      await ready.bindQueue(COURSE_QUEUE, EXCHANGE, 'CourseCreated')
      // declaree aussi ici pour ne perdre aucun evenement si MS6 demarre apres MS7
      await ready.assertQueue(POST_QUEUE, { durable: true })
      await ready.bindQueue(POST_QUEUE, EXCHANGE, 'PostCreated')
      await ready.prefetch(10)
      connection = opened
      channel = ready
      opened.on('close', lost)
      await ready.consume(COURSE_QUEUE, (message) => onCourseCreated(ready, message))
      console.log('Connecte a RabbitMQ')
    } catch (e) {
      console.warn(`RabbitMQ indisponible, nouvel essai bientot : ${e.message}`)
      if (connection) return lost()
      opened?.close().catch(() => {})
      if (!stopped) timer = setTimeout(connect, RETRY_MS)
    }
  }

  return {
    start: connect,

    /** Se termine seulement quand RabbitMQ a confirme ; leve une erreur sinon. */
    async publish(event) {
      const current = channel
      if (!current) throw new Error('RabbitMQ is not connected')
      const confirmed = new Promise((resolve, reject) => {
        current.publish(EXCHANGE, 'PostCreated', Buffer.from(JSON.stringify(event)),
          { contentType: 'application/json', persistent: true }, (e) => (e ? reject(e) : resolve()))
      })
      await withTimeout(confirmed, 5000)
    },

    async stop() {
      stopped = true
      clearTimeout(timer)
      await connection?.close().catch(() => {})
    },
  }
}

/** MS7 seul : l'evenement est seulement ecrit dans le journal. */
export const loggingBroker = {
  start: async () => {},
  publish: async (event) => console.log('PostCreated:', event),
  stop: async () => {},
}

/** Envoie les PostCreated en attente. MS6 ignore les doublons (meme postId). */
export async function relayOnce({ questions }, publish) {
  for (const q of await questions.find({ eventSent: false }).sort({ createdAt: 1 }).limit(100).toArray()) {
    try {
      await publish({
        postId: q._id.toString(), authorId: q.authorId, courseId: q.courseId, createdAt: dateText(q.createdAt),
      })
    } catch (e) {
      console.warn(`PostCreated not delivered for question ${q._id}, will retry: ${e.message}`)
      return
    }
    await questions.updateOne({ _id: q._id }, { $set: { eventSent: true } })
  }
}

export function startRelay(database, publish, delay = RETRY_MS) {
  let stopped = false
  let timer
  const run = async () => {
    await relayOnce(database, publish).catch((e) => console.warn(`Relay: ${e.message}`))
    if (!stopped) timer = setTimeout(run, delay)
  }
  timer = setTimeout(run, delay)
  return () => { stopped = true; clearTimeout(timer) }
}
