import { createServer } from 'node:http'
import { createApp } from './app.js'
import { createAuthenticator } from './auth.js'
import { createChat } from './chat.js'
import { loadConfig } from './config.js'
import { createCourses } from './courses.js'
import { connectDatabase } from './database.js'
import { createEureka } from './eureka.js'
import { createBroker, loggingBroker, startRelay } from './events.js'
import { createForum } from './forum.js'

const config = await loadConfig()
const database = await connectDatabase(config.mongoUri)
const eureka = createEureka(config)
const courses = createCourses(database, config, eureka)
const forum = createForum(database, courses)
const authenticate = createAuthenticator(config.auth)
const broker = config.integrated ? createBroker(config.rabbitUrl, database) : loggingBroker

const server = createServer(createApp({ forum, authenticate, database }))
const chat = createChat(server, { forum, courses, authenticate, allowedOrigins: config.allowedOrigins })

await new Promise((resolve, reject) => server.once('error', reject).listen(config.port, resolve))
console.log(`MS7 forum-chat (Node.js) demarre sur le port ${config.port}`)
await broker.start()
const stopRelay = startRelay(database, broker.publish)
await eureka.start()

let stopping = false
async function stop() {
  if (stopping) return
  stopping = true
  setTimeout(() => process.exit(1), 8000).unref()
  await eureka.stop()
  stopRelay()
  chat.close()
  server.close()
  server.closeIdleConnections()
  await broker.stop()
  await database.client.close()
  process.exit(0)
}
process.on('SIGTERM', stop)
process.on('SIGINT', stop)
