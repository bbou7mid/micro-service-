import assert from 'node:assert/strict'
import { createServer, request } from 'node:http'
import { after, before, beforeEach, test } from 'node:test'
import { SignJWT } from 'jose'
import { WebSocket } from 'ws'
import { createApp } from '../src/app.js'
import { createAuthenticator } from '../src/auth.js'
import { createChat } from '../src/chat.js'
import { createCourses } from '../src/courses.js'
import { connectDatabase } from '../src/database.js'
import { HttpError } from '../src/errors.js'
import { relayOnce } from '../src/events.js'
import { createForum } from '../src/forum.js'
import { buildFrame, parseFrames } from '../src/stomp.js'

// Un vrai MongoDB, dans une base jetable creee puis supprimee par le test.
const MONGO = process.env.MONGO_TEST_URL ?? 'mongodb://localhost:27017'
const SECRET = 'cle-de-test-de-plus-de-trente-deux-octets'
const ORIGIN = 'http://localhost:5173'
let database, server, chat, base, known, checks

before(async () => {
  database = await connectDatabase(`${MONGO}/peerlearn_test_${crypto.randomUUID().slice(0, 8)}`)
  const courses = {
    async exists(id) {
      checks++
      if (known === 'panne') throw new HttpError(503, 'Course service is unavailable')
      return known.includes(id)
    },
  }
  const forum = createForum(database, courses)
  const authenticate = createAuthenticator({ keycloak: false, secret: SECRET })
  server = createServer(createApp({ forum, authenticate, database }))
  chat = createChat(server, { forum, courses, authenticate, allowedOrigins: [ORIGIN] })
  await new Promise((resolve) => server.listen(0, resolve))
  base = `localhost:${server.address().port}`
})

after(async () => {
  chat.close()
  server.close()
  server.closeAllConnections()
  await database.db.dropDatabase()
  await database.client.close()
})

beforeEach(async () => {
  known = [7, 42]
  checks = 0
  await Promise.all([database.questions, database.answers, database.messages, database.knownCourses]
    .map((c) => c.deleteMany({})))
})

// ---- outils
const token = (id, role, { secret = SECRET, expires = '1m' } = {}) => new SignJWT({ accountId: id, role })
  .setProtectedHeader({ alg: 'HS256' }).setExpirationTime(expires).sign(new TextEncoder().encode(secret))

async function call(method, path, user, body, headers = {}) {
  const response = await fetch(`http://${base}${path}`, {
    method,
    headers: {
      ...(body === undefined ? {} : { 'Content-Type': 'application/json' }),
      ...(user ? { Authorization: `Bearer ${await token(...user)}` } : {}), ...headers,
    },
    body: typeof body === 'string' ? body : JSON.stringify(body),
  })
  const text = await response.text()
  return { status: response.status, body: text ? JSON.parse(text) : null }
}

const STUDENT = [1, 'STUDENT']
const OTHER = [2, 'STUDENT']
const TEACHER = [3, 'TEACHER']
const ADMIN = [4, 'ADMIN']
const QUESTION = { title: 'Boucle for', content: 'Comment faire ?', courseId: 7 }
const ask = async () => (await call('POST', '/api/forum/questions', STUDENT, QUESTION)).body.id
const reply = async (question, user) =>
  (await call('POST', `/api/forum/questions/${question}/answers`, user, { content: 'Voici' })).body.id

/** Client du chat : next() donne la trame suivante, ou "ferme". */
async function connect({ authorization, origin } = {}) {
  const ws = new WebSocket(`ws://${base}/ws`, origin ? { origin } : {})
  const received = []
  const waiting = []
  const push = (x) => (waiting.length ? waiting.shift()(x) : received.push(x))
  ws.on('message', (data) => parseFrames(data).forEach(push))
  ws.on('close', () => push('ferme'))
  ws.on('error', () => {})
  const client = {
    next: () => (received.length ? Promise.resolve(received.shift()) : new Promise((resolve) => { waiting.push(resolve) })),
    send: (command, headers, body) => ws.send(buildFrame(command, headers, body)),
    close: () => ws.close(),
  }
  await new Promise((resolve) => { ws.once('open', resolve); ws.once('close', resolve) })
  if (ws.readyState === ws.OPEN) {
    ws.send(`CONNECT\naccept-version:1.2\nhost:x\n${authorization ? `Authorization:${authorization}\n` : ''}\n\0`)
  }
  return client
}
const connected = async (user) => {
  const client = await connect({ authorization: `Bearer ${await token(...user)}` })
  assert.equal((await client.next()).command, 'CONNECTED')
  return client
}

// ---- forum
test('question : jeton, role, contenu et cours sont verifies', async () => {
  const post = async (user, body) => (await call('POST', '/api/forum/questions', user, body)).status
  assert.equal(await post(null, QUESTION), 401)
  assert.equal(await post([1, 'STUDENT', { secret: 'une-autre-cle-de-plus-de-trente-deux-octets' }], QUESTION), 401)
  assert.equal(await post([1, 'STUDENT', { expires: '-5m' }], QUESTION), 401)
  assert.equal(await post(ADMIN, QUESTION), 403)
  assert.equal(await post([undefined, 'STUDENT'], QUESTION), 403)
  assert.equal(await post(STUDENT, { ...QUESTION, title: ' ' }), 400)
  assert.equal(await post(STUDENT, { ...QUESTION, title: 'a'.repeat(201) }), 400)
  assert.equal(await post(STUDENT, { ...QUESTION, courseId: 0 }), 400)
  assert.equal(await post(STUDENT, { ...QUESTION, courseId: 99 }), 400)
  assert.equal(await post(STUDENT, '{casse'), 400)
  assert.equal(await post(STUDENT, QUESTION), 201)
  known = 'panne'
  assert.equal(await post(STUDENT, QUESTION), 503)
})

test('un en-tete X-User-Id ne remplace pas le jeton', async () => {
  assert.equal((await call('GET', '/api/forum/questions', null, undefined, { 'X-User-Id': '1', 'X-User-Role': 'ADMIN' })).status, 401)
})

test('une erreur donne les champs a corriger', async () => {
  const { body } = await call('POST', '/api/forum/questions', STUDENT, { title: '', courseId: 7 })
  assert.equal(body.message, 'Validation failed')
  assert.deepEqual(body.fieldErrors.map((e) => e.field), ['title', 'content'])
})

test('liste : filtre par cours, pages, et parametres refuses', async () => {
  const first = await ask()
  const second = await ask()
  await reply(first, OTHER)
  const { body } = await call('GET', '/api/forum/questions?courseId=7', STUDENT)
  assert.deepEqual(body.content.map((q) => [q.id, q.answerCount]), [[second, 0], [first, 1]])
  assert.match(body.content[0].createdAt, /^\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d\.\d{3}$/)
  const page = (await call('GET', '/api/forum/questions?size=1&page=1', STUDENT)).body
  assert.deepEqual([page.content[0].id, page.totalElements, page.totalPages], [first, 2, 2])
  assert.equal((await call('GET', '/api/forum/questions?courseId=8', STUDENT)).body.totalElements, 0)
  for (const bad of ['size=0', 'size=101', 'page=-1', 'courseId=abc']) {
    assert.equal((await call('GET', `/api/forum/questions?${bad}`, STUDENT)).status, 400, bad)
  }
})

test('vote : une seule fois par personne, meme avec 10 clics simultanes', async () => {
  const url = `/api/forum/answers/${await reply(await ask(), OTHER)}/vote`
  const codes = (await Promise.all(Array.from({ length: 10 }, () => call('POST', url, TEACHER)))).map((r) => r.status)
  assert.deepEqual(codes.sort(), [200, ...Array(9).fill(409)])
  assert.equal((await call('POST', url, STUDENT)).body.votes, 2)
  assert.equal((await call('POST', url, OTHER)).status, 403, 'pas pour sa propre reponse')
  assert.equal((await call('POST', '/api/forum/answers/inconnu/vote', STUDENT)).status, 404)
})

test('accepter : auteur de la question seulement, une seule reponse, affichee en premier', async () => {
  const question = await ask()
  const first = await reply(question, OTHER)
  const second = await reply(question, TEACHER)
  assert.equal((await call('PATCH', `/api/forum/answers/${first}/accept`, OTHER)).status, 403)
  assert.equal((await call('PATCH', `/api/forum/answers/${first}/accept`, STUDENT)).status, 200)
  assert.equal((await call('PATCH', `/api/forum/answers/${second}/accept`, STUDENT)).status, 200)
  const { answers } = (await call('GET', `/api/forum/questions/${question}`, STUDENT)).body
  assert.deepEqual(answers.map((a) => [a.id, a.accepted]), [[second, true], [first, false]])
})

test('supprimer : enseignant ou administrateur, avec les reponses', async () => {
  const question = await ask()
  await reply(question, OTHER)
  assert.equal((await call('DELETE', `/api/forum/questions/${question}`, STUDENT)).status, 403)
  assert.equal((await call('DELETE', `/api/forum/questions/${question}`, ADMIN)).status, 204)
  assert.equal((await call('GET', `/api/forum/questions/${question}`, STUDENT)).status, 404)
  assert.equal(await database.answers.countDocuments(), 0)
})

test('supprimer par la gateway : contenu vide annonce avec Transfer-Encoding', async () => {
  const headers = { Authorization: `Bearer ${await token(...TEACHER)}`, 'Transfer-Encoding': 'chunked' }
  const url = `http://${base}/api/forum/questions/${await ask()}`
  const status = await new Promise((resolve, reject) => {
    request(url, { method: 'DELETE', headers }, (r) => { r.resume(); resolve(r.statusCode) }).on('error', reject).end()
  })
  assert.equal(status, 204)
})

test('adresse, methode ou format inconnus', async () => {
  assert.equal((await call('GET', '/api/forum/rien', STUDENT)).status, 404)
  assert.equal((await call('PUT', '/api/forum/questions', STUDENT, QUESTION)).status, 405)
  assert.equal((await call('POST', '/api/forum/questions', STUDENT, 'x', { 'Content-Type': 'text/plain' })).status, 415)
})

// ---- evenements et cours
test('PostCreated : garde si RabbitMQ est arrete, puis envoye une seule fois', async () => {
  const id = await ask()
  await relayOnce(database, async () => { throw new Error('arrete') })
  const sent = []
  await relayOnce(database, async (event) => sent.push(event))
  await relayOnce(database, async (event) => sent.push(event))
  assert.deepEqual(sent.map(({ postId, authorId, courseId }) => ({ postId, authorId, courseId })),
    [{ postId: id, authorId: 1, courseId: 7 }])
})

test('MS3 arrete : un cours deja annonce est accepte, un autre donne 503', async () => {
  await database.knownCourses.insertOne({ _id: 7, title: 'Java' })
  const courses = createCourses(database, { integrated: true, courseServiceUrl: 'http://127.0.0.1:9' })
  assert.equal(await courses.exists(7, 'Bearer x'), true)
  await assert.rejects(courses.exists(8, 'Bearer x'), { status: 503 })
})

// ---- chat
test('chat : message recu en direct, auteur du jeton, historique', async () => {
  const reader = await connected(OTHER)
  const writer = await connected(STUDENT)
  reader.send('SUBSCRIBE', { id: 'a', destination: '/topic/chat/42', receipt: 'pret' })
  assert.equal((await reader.next()).command, 'RECEIPT')
  writer.send('SEND', { destination: '/app/chat/42' }, JSON.stringify({ content: '  ' })) // ignore
  writer.send('SEND', { destination: '/app/chat/42' }, JSON.stringify({ content: 'Bonjour é', senderId: 999 }))
  const frame = await reader.next()
  assert.equal(frame.headers.subscription, 'a')
  const message = JSON.parse(frame.body)
  assert.deepEqual([message.content, message.senderId, message.courseId], ['Bonjour é', 1, 42])
  assert.deepEqual((await call('GET', '/api/forum/chat/42/messages', OTHER)).body, [message])
  assert.equal(checks, 2, 'MS3 est interroge une seule fois par connexion')
  reader.close()
  writer.close()
})

test('chat : jeton absent ou faux refuse', async () => {
  const forged = await token(1, 'ADMIN', { secret: 'une-autre-cle-de-plus-de-trente-deux-octets' })
  for (const authorization of [undefined, `Bearer ${forged}`]) {
    const client = await connect({ authorization })
    assert.equal((await client.next()).command, 'ERROR')
    assert.equal(await client.next(), 'ferme')
  }
})

test('chat : cours inconnu ou ecriture directe dans le sujet refuses', async () => {
  for (const [command, destination] of [
    ['SEND', '/app/chat/99'], ['SUBSCRIBE', '/topic/chat/99'], ['SEND', '/topic/chat/42'], ['SUBSCRIBE', '/topic/*'],
  ]) {
    const client = await connected(STUDENT)
    client.send(command, { id: '0', destination }, JSON.stringify({ content: 'x' }))
    assert.equal((await client.next()).command, 'ERROR', destination)
    assert.equal(await client.next(), 'ferme')
  }
  assert.equal(await database.messages.countDocuments(), 0)
})

test('chat : un autre site ne peut pas se connecter', async () => {
  assert.equal(await (await connect({ origin: 'http://pirate.example' })).next(), 'ferme')
  const authorization = `Bearer ${await token(...STUDENT)}`
  const client = await connect({ origin: ORIGIN, authorization })
  assert.equal((await client.next()).command, 'CONNECTED')
  client.close()
})

test('STOMP : signal de vie, deux trames ensemble, trame cassee', () => {
  const two = buildFrame('SEND', { destination: '/a:b' }, 'un') + '\n' + buildFrame('SEND', {}, 'deux')
  const frames = parseFrames(Buffer.from(two))
  assert.deepEqual(frames.map((f) => f.body), ['un', 'deux'])
  assert.equal(frames[0].headers.destination, '/a:b')
  assert.deepEqual(parseFrames(Buffer.from('\n')), [])
  assert.throws(() => parseFrames(Buffer.from('SEND\n\npas de fin')))
})
