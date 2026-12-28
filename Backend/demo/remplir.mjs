// Ajoute les cours, quiz et questions de demonstration, en passant par les API du projet.
// Le projet doit etre demarre. Ce qui existe deja (meme titre) n'est pas ajoute une deuxieme fois.
//   node demo/remplir.mjs
import { readFileSync } from 'node:fs'
import { COURSES, FORUM, MODULES, PROFILES, QUIZZES } from './contenu.mjs'

const API = process.env.API_URL ?? 'http://localhost:8080/api'
const SEED = new URL('../ms1-auth/src/main/java/com/peerlearn/auth/service/DevSeedService.java', import.meta.url)

async function call(method, path, token, body, accepted = []) {
  const response = await fetch(API + path, {
    method,
    headers: { ...(body ? { 'Content-Type': 'application/json' } : {}), ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body && JSON.stringify(body),
  })
  const text = await response.text()
  if (!response.ok && !accepted.includes(response.status)) throw new Error(`${method} ${path} : ${response.status} ${text}`)
  return response.ok && text ? JSON.parse(text) : null
}

// comptes de demonstration crees par MS1
const accounts = Object.fromEntries([...readFileSync(SEED, 'utf8')
  .matchAll(/"(\w+)(@peerlearn\.tn)"[\s\S]*?encode\("([^"]+)"\)/g)].map(([, name, domain, password]) => [name, { email: name + domain, password }]))
const users = {}
for (const name of ['teacher', 'student1', 'student2']) {
  const { accessToken, account } = await call('POST', '/auth/login', null, accounts[name])
  users[name] = { token: accessToken, ...account }
}
const teacher = users.teacher.token
let added = 0
const add = async (...args) => { added++; return call(...args) }

const modules = await call('GET', '/modules', teacher)
for (const [name, level] of MODULES) {
  if (!modules.some((m) => m.name === name)) modules.push(await add('POST', '/modules', teacher, { name, level }))
}

const courses = (await call('GET', '/courses?size=100', teacher)).content
for (const { module, title, description, resources } of COURSES) {
  let course = courses.find((c) => c.title === title)
  if (!course) {
    course = await add('POST', '/courses', teacher, { title, description, moduleId: modules.find((m) => m.name === module).id })
    courses.push(course)
  }
  const existing = await call('GET', `/courses/${course.id}/resources`, teacher)
  for (const [name, type, url] of resources) {
    if (!existing.some((r) => r.title === name)) await add('POST', `/courses/${course.id}/resources`, teacher, { title: name, type, url })
  }
}
const courseId = (title) => courses.find((c) => c.title === title).id

const quizzes = await call('GET', '/quizzes', teacher)
for (const { course, questions, ...quiz } of QUIZZES) {
  if (quizzes.some((q) => q.title === quiz.title)) continue
  await add('POST', '/quizzes', teacher, {
    ...quiz, courseId: courseId(course),
    questions: questions.map(([text, correctAnswer, ...others], i) => {
      const options = [...others]
      options.splice((i * 3 + quiz.title.length) % (options.length + 1), 0, correctAnswer)
      return { text, options, correctAnswer }
    }),
  })
}

for (const { who, level, help, slots } of PROFILES) {
  const { token, id, fullName } = users[who]
  const profile = await call('GET', `/profiles/by-account/${id}`, token, undefined, [404])
    ?? await add('POST', '/profiles', token, { fullName, level })
  for (const title of help) {
    if (!profile.subjects?.some((s) => s.courseId === courseId(title) && s.type === 'STRENGTH')) {
      await add('POST', `/profiles/${profile.id}/subjects`, token, { courseId: courseId(title), type: 'STRENGTH' })
    }
  }
  for (const [dayOfWeek, startTime, endTime] of slots) {
    if (!profile.availabilities?.some((a) => a.dayOfWeek === dayOfWeek)) {
      await add('POST', `/profiles/${profile.id}/availabilities`, token, { dayOfWeek, startTime, endTime })
    }
  }
}

const questions = (await call('GET', '/forum/questions?size=100', teacher)).content
for (const { who, course, title, content, answers } of FORUM) {
  if (questions.some((q) => q.title === title)) continue
  const question = await add('POST', '/forum/questions', users[who].token, { courseId: courseId(course), title, content })
  for (const [author, text, accepted] of answers) {
    const answer = await add('POST', `/forum/questions/${question.id}/answers`, users[author].token, { content: text })
    if (accepted) await call('PATCH', `/forum/answers/${answer.id}/accept`, users[who].token)
  }
}

console.log(`${added} elements ajoutes. Total : ${courses.length} cours, ${(await call('GET', '/quizzes', teacher)).length} quiz.`)
