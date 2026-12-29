// Les API donnent la date du jour a tout ce qu'elles enregistrent. Pour que les statistiques couvrent
// deux semaines, ce fichier change la date des elements que remplir.mjs vient d'ajouter, et d'eux seuls.
import { execFileSync } from 'node:child_process'

const docker = (args, input) => execFileSync('docker', args, { input, encoding: 'utf8', stdio: ['pipe', 'pipe', 'pipe'] }).trim()
const number = (value) => { if (!Number.isSafeInteger(value)) throw new Error(`Numero invalide : ${value}`); return value }
const objectId = (value) => { if (!/^[0-9a-f]{24}$/.test(value)) throw new Error(`Numero invalide : ${value}`); return value }
const plus = (date, minutes) => new Date(date.getTime() + minutes * 60000)
/** Heure locale, sans fuseau, comme les dates enregistrees par les services. */
const sqlDate = (date) => `'${new Date(date - date.getTimezoneOffset() * 60000).toISOString().slice(0, 19).replace('T', ' ')}'`

function mysql(sql, { host = 'localhost', user = 'root', password = 'root' } = {}) {
  return docker(['exec', '-i', '-e', `MYSQL_PWD=${password}`, 'peerlearn-mysql', 'mysql', '-N', `-h${host}`, `-u${user}`], sql)
}

/** La base de MS5 est dans XAMPP ou dans Docker, selon le demarrage. */
function ms5Database() {
  const [url, user, password = ''] = ['DB_URL', 'DB_USER', 'DB_PASSWORD']
    .map((name) => docker(['exec', 'peerlearn-ms5-assessment', 'printenv', name]))
  return { host: new URL(url.replace(/^jdbc:/, '')).hostname, user, password }
}

export async function spreadDates({ sessions, attempts, questions, answers, messages }) {
  try {
    const done = sessions.filter((s) => s.done)
    const count = (table, column, ids) => ids.length === 0 ? 0
      : Number(mysql(`select count(*) from peerlearn_analytics.${table} where ${column} in (${ids.join()})`))
    // MS6 recoit les evenements par RabbitMQ, quelques secondes plus tard
    const expected = done.length + attempts.length + questions.length
    const received = () => count('session_stats', 'session_id', done.map((s) => number(s.id)))
      + count('quiz_stats', 'attempt_id', attempts.map((a) => number(a.id)))
      + count('forum_activities', 'post_id', questions.map((q) => `'${objectId(q.id)}'`))
    for (let i = 0; received() < expected && i < 30; i++) await new Promise((resolve) => setTimeout(resolve, 1000))
    if (received() < expected) console.warn(`MS6 n'a recu que ${received()} evenements sur ${expected}.`)

    mysql(['start transaction;',
      ...sessions.map((s) => `update tutoring_db.tutoring_session set scheduled_at=${sqlDate(s.at)} where id=${number(s.id)};`),
      ...done.map((s) => `update peerlearn_analytics.session_stats set completed_at=${sqlDate(plus(s.at, s.durationMin))} where session_id=${number(s.id)};`),
      ...attempts.map((a) => `update peerlearn_analytics.quiz_stats set submitted_at=${sqlDate(plus(a.at, a.minutes))} where attempt_id=${number(a.id)};`),
      ...questions.map((q) => `update peerlearn_analytics.forum_activities set created_at=${sqlDate(q.at)} where post_id='${objectId(q.id)}';`),
      'commit;'].join('\n'))
    if (attempts.length) {
      mysql(['start transaction;', ...attempts.flatMap((a) => [
        `update peerlearn_assessment.attempt set started_at=${sqlDate(a.at)}, submitted_at=${sqlDate(plus(a.at, a.minutes))} where id=${number(a.id)};`,
        `update peerlearn_assessment.quiz_start set started_at=${sqlDate(a.at)} where quiz_id=${number(a.quizId)} and student_id=${number(a.studentId)};`,
      ]), 'commit;'].join('\n'), ms5Database())
    }
    const set = (collection, field, list) => list.map(({ id, at }) =>
      `db.${collection}.updateOne({_id:ObjectId('${objectId(id)}')},{$set:{${field}:ISODate('${at.toISOString()}')}})`)
    docker(['exec', '-i', 'peerlearn-mongodb', 'mongosh', '--quiet', 'peerlearn_forum'], [
      ...set('questions', 'createdAt', questions), ...set('answers', 'createdAt', answers), ...set('chat_messages', 'sentAt', messages),
    ].join('\n') + '\n')
  } catch (error) {
    console.warn(`Les donnees sont ajoutees, mais leurs dates n'ont pas pu etre reparties : ${error.stderr || error.message}`)
  }
}
