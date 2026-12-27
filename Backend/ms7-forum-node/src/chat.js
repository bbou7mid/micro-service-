import { WebSocketServer } from 'ws'
import { requireAccount } from './auth.js'
import { HttpError } from './errors.js'
import { buildFrame, parseFrames } from './stomp.js'
import { checkBody } from './validation.js'

const SEND = /^\/app\/chat\/(\d{1,15})$/
const SUBSCRIBE = /^\/topic\/chat\/(\d{1,15})$/
const CONNECT_DELAY_MS = 10_000
const PING_MS = 30_000

/**
 * Chat par cours sur /ws. Un navigateur ne peut pas mettre le jeton dans la requete WebSocket :
 * il l'envoie dans la trame STOMP CONNECT. Sans jeton valable, la connexion est fermee.
 */
export function createChat(server, { forum, courses, authenticate, allowedOrigins }) {
  const wss = new WebSocketServer({ noServer: true, maxPayload: 64 * 1024 })
  const rooms = new Map() // numero du cours -> abonnements { socket, id }

  function originAllowed({ headers: { origin, host } }) {
    if (!origin || allowedOrigins.includes(origin)) return true
    return URL.canParse(origin) && new URL(origin).host === host
  }

  server.on('upgrade', (request, socket, head) => {
    socket.on('error', () => {})
    const refuse = (status) => socket.end(`HTTP/1.1 ${status}\r\nConnection: close\r\nContent-Length: 0\r\n\r\n`)
    if (request.url.split('?')[0] !== '/ws') return refuse('404 Not Found')
    if (!originAllowed(request)) return refuse('403 Forbidden')
    wss.handleUpgrade(request, socket, head, (ws) => open(ws))
  })

  function open(ws) {
    const session = { user: null, authorization: null, courses: new Set(), subscriptions: new Map() }
    const deadline = setTimeout(() => ws.close(1008), CONNECT_DELAY_MS)
    let queue = Promise.resolve()
    ws.alive = true
    ws.on('pong', () => { ws.alive = true })
    ws.on('error', () => {})
    ws.on('close', () => {
      clearTimeout(deadline)
      for (const id of [...session.subscriptions.keys()]) unsubscribe(session, id)
    })
    // les trames d'une connexion sont traitees dans l'ordre d'arrivee
    ws.on('message', (data) => {
      queue = queue.then(async () => {
        for (const frame of parseFrames(data)) {
          if (ws.readyState !== ws.OPEN) return
          await handle(ws, session, frame)
          if (session.user) clearTimeout(deadline)
        }
      }).catch((e) => {
        if (!(e instanceof HttpError)) console.warn(`Chat: ${e.message}`)
        if (ws.readyState !== ws.OPEN) return
        ws.send(buildFrame('ERROR', { message: e instanceof HttpError ? e.message : 'Invalid message' }))
        ws.close(1002)
      })
    })
  }

  async function handle(ws, session, { command, headers, body }) {
    if (command === 'CONNECT' || command === 'STOMP') {
      const user = await authenticate(headers.Authorization)
      requireAccount(user)
      session.user = user
      session.authorization = headers.Authorization
      const versions = (headers['accept-version'] ?? '1.2').split(',')
      ws.send(buildFrame('CONNECTED', {
        version: ['1.2', '1.1', '1.0'].find((v) => versions.includes(v)) ?? '1.2', 'heart-beat': '0,0',
      }))
      return
    }
    if (!session.user) throw new HttpError(401, 'Authentication required')

    if (command === 'SUBSCRIBE') {
      const courseId = await courseOf(session, headers.destination, SUBSCRIBE)
      if (ws.readyState !== ws.OPEN) return // parti pendant la verification
      const id = headers.id ?? '0'
      unsubscribe(session, id)
      const subscription = { ws, id }
      session.subscriptions.set(id, { courseId, subscription })
      if (!rooms.has(courseId)) rooms.set(courseId, new Set())
      rooms.get(courseId).add(subscription)
    } else if (command === 'SEND') {
      // sinon un client pourrait ecrire directement dans /topic avec une fausse identite
      const courseId = await courseOf(session, headers.destination, SEND)
      await send(courseId, body, session.user)
    } else if (command === 'UNSUBSCRIBE') {
      unsubscribe(session, headers.id ?? '0')
    } else if (command !== 'DISCONNECT') {
      throw new HttpError(400, 'Command not supported')
    }
    if (headers.receipt) ws.send(buildFrame('RECEIPT', { 'receipt-id': headers.receipt }))
    if (command === 'DISCONNECT') ws.close(1000)
  }

  /** MS3 n'est interroge qu'une fois par cours et par connexion, pas a chaque message. */
  async function courseOf(session, destination, allowed) {
    const courseId = Number(allowed.exec(destination ?? '')?.[1] ?? NaN)
    if (Number.isNaN(courseId)) throw new HttpError(403, 'Destination not allowed')
    if (!session.courses.has(courseId)) {
      if (!await courses.exists(courseId, session.authorization)) {
        throw new HttpError(400, `Course not found with id: ${courseId}`)
      }
      session.courses.add(courseId)
    }
    return courseId
  }

  async function send(courseId, body, user) {
    let content
    try {
      ({ content } = checkBody(JSON.parse(body), { content: 1000 }))
    } catch {
      return // message vide ou trop long : ignore, la connexion reste ouverte
    }
    const text = JSON.stringify(await forum.saveMessage(courseId, content, user))
    for (const { ws, id } of rooms.get(courseId) ?? []) {
      ws.send(buildFrame('MESSAGE', {
        destination: `/topic/chat/${courseId}`, 'content-type': 'application/json', subscription: id,
        'message-id': crypto.randomUUID(), 'content-length': Buffer.byteLength(text),
      }, text))
    }
  }

  function unsubscribe(session, id) {
    const found = session.subscriptions.get(id)
    if (!found) return
    session.subscriptions.delete(id)
    const room = rooms.get(found.courseId)
    room.delete(found.subscription)
    if (!room.size) rooms.delete(found.courseId)
  }

  // ferme les connexions mortes (ordinateur eteint, reseau coupe)
  const ping = setInterval(() => {
    for (const ws of wss.clients) {
      if (!ws.alive) { ws.terminate(); continue }
      ws.alive = false
      ws.ping()
    }
  }, PING_MS)

  return {
    close() {
      clearInterval(ping)
      for (const ws of wss.clients) ws.close(1001)
    },
  }
}
