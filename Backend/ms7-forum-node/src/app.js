import { readFileSync } from 'node:fs'
import { STATUS_CODES } from 'node:http'
import express from 'express'
import { MongoNetworkError, MongoServerSelectionError } from 'mongodb'
import client from 'prom-client'
import swaggerUi from 'swagger-ui-express'
import { HttpError } from './errors.js'
import { checkBody, integer } from './validation.js'

const openapi = JSON.parse(readFileSync(new URL('./openapi.json', import.meta.url), 'utf8'))

function createMetrics() {
  const registry = new client.Registry()
  registry.setDefaultLabels({ application: 'forum-chat' })
  client.collectDefaultMetrics({ register: registry })
  // meme nom que dans les services Spring
  const requests = new client.Histogram({
    name: 'http_server_requests_seconds', help: 'Duree des requetes HTTP',
    labelNames: ['method', 'uri', 'status'], registers: [registry],
  })
  return { registry, requests }
}

export function createApp({ forum, authenticate, database }) {
  const app = express()
  const { registry, requests } = createMetrics()
  app.disable('x-powered-by')

  app.use((req, res, next) => {
    const stop = requests.startTimer({ method: req.method })
    res.on('finish', () => stop({ uri: req.route?.path?.toString() ?? 'autre', status: res.statusCode }))
    next()
  })

  // ---- surveillance et documentation (sans jeton)
  app.get('/actuator/health', async (req, res) => {
    const up = await database.db.command({ ping: 1 }, { timeoutMS: 2000 }).then(() => true, () => false)
    res.status(up ? 200 : 503).json({ status: up ? 'UP' : 'DOWN' })
  })
  app.get('/actuator/info', (req, res) => res.json({ service: 'forum-chat', language: 'Node.js' }))
  app.get('/actuator/prometheus', async (req, res) => {
    res.type(registry.contentType).send(await registry.metrics())
  })
  app.get('/v3/api-docs', (req, res) => res.json(openapi))
  app.get('/swagger-ui.html', (req, res) => res.redirect('/swagger-ui/'))
  app.use('/swagger-ui', swaggerUi.serve, swaggerUi.setup(openapi))

  // ---- le reste demande un jeton, verifie ici : les en-tetes X-User-* ne sont jamais crus
  app.use(async (req, res, next) => {
    req.user = await authenticate(req.headers.authorization)
    next()
  })
  app.use((req, res, next) => {
    // sans Content-Type, il n'y a rien a lire : la gateway annonce un contenu vide sur les DELETE
    if (req.headers['content-type'] && req.is('json') === false) throw new HttpError(415, 'Content-Type is not supported')
    next()
  })
  app.use(express.json({ limit: '1mb' }))

  const route = (path, methods) => {
    const target = app.route(path)
    for (const [method, handler] of Object.entries(methods)) target[method](handler)
    target.all((req) => { throw new HttpError(405, `Method '${req.method}' is not supported.`) })
  }

  route('/api/forum/questions', {
    async post(req, res) {
      const body = checkBody(req.body ?? null, { title: 200, content: 5000 }, { courseId: true })
      const created = await forum.ask(body, req.user, req.headers.authorization)
      res.status(201).location(`/api/forum/questions/${created.id}`).json(created)
    },
    async get(req, res) {
      res.json(await forum.list(
        integer(req.query.courseId, 'courseId'),
        integer(req.query.page, 'page', { fallback: 0, min: 0, max: 2 ** 31 - 1 }),
        integer(req.query.size, 'size', { fallback: 20, min: 1, max: 100 }),
      ))
    },
  })
  route('/api/forum/questions/:id', {
    async get(req, res) { res.json(await forum.get(req.params.id)) },
    async delete(req, res) {
      await forum.remove(req.params.id, req.user)
      res.status(204).end()
    },
  })
  route('/api/forum/questions/:id/answers', {
    async post(req, res) {
      res.status(201).json(await forum.answer(req.params.id, checkBody(req.body ?? null, { content: 5000 }), req.user))
    },
  })
  route('/api/forum/answers/:id/vote', {
    async post(req, res) { res.json(await forum.vote(req.params.id, req.user)) },
  })
  route('/api/forum/answers/:id/accept', {
    async patch(req, res) { res.json(await forum.accept(req.params.id, req.user)) },
  })
  route('/api/forum/chat/:courseId/messages', {
    async get(req, res) {
      res.json(await forum.history(
        integer(req.params.courseId, 'courseId'),
        integer(req.query.limit, 'limit', { fallback: 50, min: 1, max: 200 }),
      ))
    },
  })

  app.use((req) => { throw new HttpError(404, `No resource ${req.path}.`) })

  // ---- toutes les erreurs ont la meme forme que dans les services Spring
  // eslint-disable-next-line no-unused-vars -- Express reconnait ce gestionnaire a ses 4 parametres
  app.use((error, req, res, next) => {
    let status = 500
    let message = 'An unexpected error occurred'
    if (error instanceof HttpError) {
      status = error.status
      message = error.message
    } else if (error.status >= 400 && error.status < 500) { // JSON illisible, URL mal codee...
      status = error.status
      message = 'Invalid request'
    } else if (error instanceof MongoServerSelectionError || error instanceof MongoNetworkError) {
      status = 503
      message = 'Database is unavailable'
    }
    if (status >= 500 && !(error instanceof HttpError)) console.error(`Unexpected error on ${req.path}`, error)
    if (status === 401) res.set('WWW-Authenticate', 'Bearer')
    res.status(status).json({
      timestamp: new Date().toISOString().slice(0, -1), status, error: STATUS_CODES[status], message, path: req.path,
      ...(error.fieldErrors ? { fieldErrors: error.fieldErrors } : {}),
    })
  })
  return app
}
