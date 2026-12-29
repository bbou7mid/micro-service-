// Ajoute les cours, quiz, etudiants, seances, resultats et questions de demonstration, en passant par les API du projet.
// Le projet doit etre demarre. Ce qui existe deja (meme titre) n'est pas ajoute une deuxieme fois.
//   node demo/remplir.mjs
import { readFileSync } from 'node:fs'
import { COURSES, FORUM, MODULES, QUIZZES } from './contenu.mjs'
import * as community from './communaute.mjs'
import { spreadDates } from './dates.mjs'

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
let added = 0
const add = async (...args) => { added++; return call(...args) }
for (const { who, ...account } of community.ACCOUNTS) {
  const password = accounts.student1.password
  const login = () => call('POST', '/auth/login', null, { email: account.email, password }, [401])
  let session = await login()
  if (!session) {
    await add('POST', '/auth/register', null, { ...account, password })
    session = await login()
  }
  users[who] = { token: session.accessToken, ...session.account }
}
const teacher = users.teacher.token
const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms))
/** Date a "jour" jours d'aujourd'hui. */
const dateOf = (day, hour, minute = 0) => {
  const date = new Date()
  date.setDate(date.getDate() + day)
  date.setHours(hour, minute, 0, 0)
  return date
}
// ce qui est ajoute maintenant mais doit avoir une date passee
const dated = { sessions: [], attempts: [], questions: [], answers: [], messages: [] }

const modules = await call('GET', '/modules', teacher)
for (const [name, level] of MODULES) {
  if (!modules.some((m) => m.name === name)) modules.push(await add('POST', '/modules', teacher, { name, level }))
}

const courses = (await call('GET', '/courses?size=100', teacher)).content
for (const { by = 'teacher', module, title, description, resources } of COURSES) {
  let course = courses.find((c) => c.title === title)
  if (!course) {
    course = await add('POST', '/courses', users[by].token, { title, description, moduleId: modules.find((m) => m.name === module).id })
    courses.push(course)
  }
  const existing = await call('GET', `/courses/${course.id}/resources`, teacher)
  for (const [name, type, url] of resources) {
    if (!existing.some((r) => r.title === name)) await add('POST', `/courses/${course.id}/resources`, users[by].token, { title: name, type, url })
  }
}
const courseId = (title) => courses.find((c) => c.title === title).id

const quizzes = await call('GET', '/quizzes', teacher)
for (const { by = 'teacher', course, questions, ...quiz } of QUIZZES) {
  if (quizzes.some((q) => q.title === quiz.title)) continue
  quizzes.push(await add('POST', '/quizzes', users[by].token, {
    ...quiz, courseId: courseId(course),
    questions: questions.map(([text, correctAnswer, ...others], i) => {
      const options = [...others]
      options.splice((i * 3 + quiz.title.length) % (options.length + 1), 0, correctAnswer)
      return { text, options, correctAnswer }
    }),
  }))
}

const profileId = {}
for (const { who, level, help, need = [], slots } of community.PROFILES) {
  const { token, id, fullName } = users[who]
  const find = () => call('GET', `/profiles/by-account/${id}`, token, undefined, [404])
  let profile = await find()
  // MS2 cree le profil quand il recoit l'evenement AccountRegistered
  for (let i = 0; !profile && i < 20; i++) {
    await wait(500)
    profile = await find()
  }
  profile ??= await add('POST', '/profiles', token, { fullName, level })
  profileId[who] = profile.id
  if (profile.level !== level) await add('PUT', `/profiles/${profile.id}`, token, { fullName, level })
  for (const [type, titles] of [['STRENGTH', help], ['NEED', need]]) {
    for (const title of titles) {
      if (!profile.subjects?.some((s) => s.courseId === courseId(title) && s.type === type)) {
        await add('POST', `/profiles/${profile.id}/subjects`, token, { courseId: courseId(title), type })
      }
    }
  }
  for (const [dayOfWeek, startTime, endTime] of slots) {
    if (!profile.availabilities?.some((a) => a.dayOfWeek === dayOfWeek)) {
      await add('POST', `/profiles/${profile.id}/availabilities`, token, { dayOfWeek, startTime, endTime })
    }
  }
}
const visit = (who, title) => call('GET', `/courses/${courseId(title)}`, users[who].token)

const byDay = (index) => (a, b) => a[index] - b[index]
for (const [i, [student, tutor, course, topic, day, hour, durationMin, state]] of [...community.SESSIONS].sort(byDay(4)).entries()) {
  const { token, id } = users[student]
  const mine = await call('GET', '/tutoring/sessions', token)
  if (mine.some((s) => s.helpRequest.topic === topic)) continue
  await visit(student, course)
  // MS4 refuse une date passee : la seance est creee dans le futur, puis datee par dates.mjs
  const scheduled = day > 0 ? dateOf(day, hour) : dateOf(30 + i, hour)
  const local = new Date(scheduled - scheduled.getTimezoneOffset() * 60000).toISOString().slice(0, 19)
  const request = await add('POST', '/tutoring/requests', token, { studentId: id, courseId: courseId(course), topic })
  const session = await call('POST', `/tutoring/requests/${request.id}/accept`, token, { tutorId: profileId[tutor], scheduledAt: local, durationMin })
  if (state === 'PLANNED') continue
  await call('PATCH', `/tutoring/sessions/${session.id}/status`, users[tutor].token, { status: state === 'CANCELLED' ? state : 'DONE' })
  if (typeof state === 'number') {
    await wait(300)
    await call('POST', `/tutoring/sessions/${session.id}/rating`, token, { rating: state })
  }
  dated.sessions.push({ id: session.id, at: dateOf(day, hour), durationMin, done: state !== 'CANCELLED' })
}

const answersOf = new Map([...QUIZZES.map((q) => [q.title, q.questions]), ...Object.entries(community.OLD_QUIZZES)]
  .map(([title, questions]) => [title, new Map(questions.map(([text, correct]) => [text, correct]))]))
for (const [who, title, correct, day, hour] of [...community.ATTEMPTS].sort(byDay(3))) {
  const { token, id } = users[who]
  const summary = quizzes.find((q) => q.title === title)
  const done = await call('GET', `/students/${id}/results`, token, undefined, [404])
  if (done?.results.some((r) => r.quizId === summary.id)) continue
  await call('GET', `/courses/${summary.courseId}`, token)
  const quiz = await call('GET', `/quizzes/${summary.id}`, token)
  const solutions = answersOf.get(title)
  const answers = quiz.questions.map((question, i) => {
    const solution = solutions.get(question.text)
    if (!question.options.includes(solution)) throw new Error(`Reponse inconnue : ${question.text}`)
    // les erreurs ne tombent pas toujours sur les dernieres questions
    const right = (i + id) % quiz.questions.length < correct
    return { questionId: question.id, answer: right ? solution : question.options.find((o) => o !== solution) }
  })
  const attempt = await add('POST', `/quizzes/${quiz.id}/attempts`, token, { studentId: id, answers })
  dated.attempts.push({ id: attempt.attemptId ?? attempt.id, quizId: quiz.id, studentId: id, at: dateOf(day, hour, (id * 7) % 50), minutes: 4 + (id % 5) })
}

const questions = (await call('GET', '/forum/questions?size=100', teacher)).content
for (const { who, course, title, content, answers, day, hour } of [...FORUM, ...community.FORUM]) {
  if (questions.some((q) => q.title === title)) continue
  await visit(who, course)
  const question = await add('POST', '/forum/questions', users[who].token, { courseId: courseId(course), title, content })
  if (day) dated.questions.push({ id: question.id, at: dateOf(day, hour, 12) })
  for (const [i, [author, text, accepted, voters = []]] of answers.entries()) {
    const answer = await add('POST', `/forum/questions/${question.id}/answers`, users[author].token, { content: text })
    if (day) dated.answers.push({ id: answer.id, at: dateOf(day, hour + i * 2, 47) })
    for (const voter of voters) await call('POST', `/forum/answers/${answer.id}/vote`, users[voter].token)
    if (accepted) await call('PATCH', `/forum/answers/${answer.id}/accept`, users[who].token)
  }
}

/** Envoie un message comme le fait le site : WebSocket + STOMP, avec le jeton de l'auteur. */
const say = (token, room, content) => new Promise((resolve, reject) => {
  const socket = new WebSocket(`${API.replace(/^http/, 'ws').replace(/\/api$/, '')}/ws`)
  const frame = (command, headers, body = '') => socket.send(
    `${command}\n${Object.entries(headers).map(([k, v]) => `${k}:${v}`).join('\n')}\n\n${body}\0`)
  const timer = setTimeout(() => { socket.close(); reject(new Error('Le chat ne repond pas')) }, 10000)
  socket.onopen = () => frame('CONNECT', { 'accept-version': '1.2', host: 'peerlearn', Authorization: `Bearer ${token}` })
  socket.onerror = () => { clearTimeout(timer); reject(new Error('Connexion au chat impossible')) }
  socket.onmessage = ({ data }) => {
    if (String(data).startsWith('CONNECTED')) {
      frame('SEND', { destination: `/app/chat/${room}`, 'content-type': 'application/json', receipt: 'ok' }, JSON.stringify({ content }))
    } else if (String(data).startsWith('RECEIPT')) {
      clearTimeout(timer)
      socket.close()
      resolve()
    } else if (String(data).startsWith('ERROR')) {
      clearTimeout(timer)
      reject(new Error(`Chat : ${data}`))
    }
  }
})
for (const { course, day, hour, messages } of community.CHAT) {
  const history = () => call('GET', `/forum/chat/${courseId(course)}/messages`, teacher)
  const before = await history()
  for (const [i, [author, content]] of messages.entries()) {
    if (before.some((m) => m.content === content)) continue
    await say(users[author].token, courseId(course), content)
    added++
    const saved = (await history()).find((m) => m.content === content)
    dated.messages.push({ id: saved.id, at: dateOf(day, hour, 5 + i * 4) })
  }
}

if (Object.values(dated).some((list) => list.length)) await spreadDates(dated)

console.log(`${added} elements ajoutes. Total : ${courses.length} cours, ${(await call('GET', '/quizzes', teacher)).length} quiz.`)
