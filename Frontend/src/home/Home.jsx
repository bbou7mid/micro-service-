import { ArrowRight, BookOpen, CalendarClock, CircleHelp, MessagesSquare, Plus, Target, TrendingUp, Trophy, Users } from 'lucide-react'
import api, { allCourses } from '../services/api'
import quizService from '../services/quizService'
import forumService from '../services/forumService'
import useLoad from '../common/useLoad'
import useNames from '../common/useNames'
import Avatar from '../common/Avatar'
import Status, { Loading } from '../common/Status'
import { courseName, plural } from '../common/format'
import { link } from '../common/router'
import { Figures } from '../analytics/Figures'
import CourseCard from '../courses/CourseCard'
import QuizCard from '../quiz/QuizCard'

const get = async (url, params) => (await api.get(url, { params })).data
// Un service arrêté ne doit pas bloquer l'accueil : sa partie est simplement absente.
const optional = (promise) => promise.catch(() => null)

async function loadHome(account) {
    const student = account.role === 'STUDENT'
    const [courses, quizzes, questions, results, sessions, dashboard] = await Promise.all([
        optional(allCourses()),
        optional(quizService.list()),
        optional(forumService.list('', 0)),
        student ? optional(quizService.results(account.id)) : null,
        student ? optional(get('/tutoring/sessions')) : null,
        student ? null : optional(get('/analytics/dashboard')),
    ])
    return { courses, quizzes, questions, results, sessions, dashboard }
}

const greeting = () => (new Date().getHours() >= 18 ? 'Bonsoir' : 'Bonjour')
const firstName = (account) => (account.role === 'STUDENT' ? account.fullName?.split(' ')[0] : account.fullName) || account.email

export default function Home({ account }) {
    const { data } = useLoad(() => loadHome(account))
    const student = account.role === 'STUDENT'
    const done = new Set(data?.results?.results.map((r) => r.quizId))
    const todo = data?.quizzes?.filter((q) => !done.has(q.id)) ?? []
    const popular = [...(data?.courses ?? [])].sort((a, b) => b.viewsCount - a.viewsCount).slice(0, 3)

    return (
        <>
            <section className="hero">
                <div>
                    <h1>{greeting()}, {firstName(account)}</h1>
                    <p>
                        {student
                            ? (todo.length > 0 ? `${todo.length} quiz à découvrir. Par lequel commencer ?` : 'Que voulez-vous apprendre aujourd’hui ?')
                            : 'Suivez l’activité de la plateforme et enrichissez les cours.'}
                    </p>
                    <div className="hero-actions">
                        {student ? (
                            <>
                                <a className="quiz-button bright" href={link('quiz')}><Target size={18} /> Voir les quiz</a>
                                <a className="quiz-button ghost" href={link('tutoring', 'ask')}>Demander de l’aide</a>
                            </>
                        ) : (
                            <>
                                <a className="quiz-button bright" href={link('quiz', 'new')}><Plus size={18} /> Nouveau quiz</a>
                                <a className="quiz-button ghost" href={link('courses', 'new')}><Plus size={18} /> Nouveau cours</a>
                            </>
                        )}
                    </div>
                </div>
                <BookOpen className="hero-art" size={220} strokeWidth={1} aria-hidden="true" />
            </section>

            {!data && <Loading cards />}
            {data && !data.courses && !data.quizzes && <Status error={{}} />}

            {data && <HomeFigures data={data} student={student} todo={data.quizzes && data.results ? todo.length : null} />}

            {student && todo.length > 0 && (
                <Section title="À faire maintenant" space="quiz" more="Tous les quiz">
                    <ul className="card-grid">
                        {todo.slice(0, 3).map((quiz, i) => (
                            <QuizCard key={quiz.id} quiz={quiz} index={i} course={data.courses?.find((c) => c.id === quiz.courseId)}>
                                <a className="quiz-button" href={link('quiz', quiz.id)}>Commencer <ArrowRight className="move" size={16} /></a>
                            </QuizCard>
                        ))}
                    </ul>
                </Section>
            )}

            {popular.length > 0 && (
                <Section title="Les cours les plus consultés" space="courses" more="Tous les cours">
                    <ul className="card-grid">
                        {popular.map((course, i) => <CourseCard key={course.id} course={course} index={i} />)}
                    </ul>
                </Section>
            )}

            {data?.questions?.content.length > 0 && (
                <LatestQuestions questions={data.questions.content.slice(0, 3)} courses={data.courses} account={account} />
            )}
        </>
    )
}

function HomeFigures({ data, student, todo }) {
    const { results, sessions, dashboard, courses, quizzes } = data
    if (!student) {
        return (
            <Figures items={[
                ['Cours', courses?.length, BookOpen],
                ['Quiz', quizzes?.length, Target],
                ...(dashboard ? [
                    ['Quiz réussis', dashboard.quizPassRate, Trophy, ' %'],
                    ['Séances terminées', dashboard.totalSessionsCompleted, CalendarClock],
                ] : []),
            ]} />
        )
    }
    return (
        <Figures items={[
            ['Quiz à faire', todo, Target],
            ['Quiz passés', results?.results.length, Trophy],
            ['Score moyen', results && (results.results.length ? results.averageScore : 'Aucun'), TrendingUp, ' %'],
            ['Séances prévues', sessions?.filter((s) => s.status === 'PLANNED').length, Users],
        ]} />
    )
}

function Section({ title, space, more, children }) {
    return (
        <section className="home-section">
            <div className="section-head">
                <h2>{title}</h2>
                <a className="more-link" href={link(space)}>{more} <ArrowRight className="move" size={16} /></a>
            </div>
            {children}
        </section>
    )
}

function LatestQuestions({ questions, courses, account }) {
    const nameOf = useNames(questions.map((q) => q.authorId), account)
    return (
        <Section title="Dernières questions du forum" space="forum" more="Ouvrir le forum">
            <ul className="quiz-list">
                {questions.map((q) => (
                    <li key={q.id}>
                        <a className="quiz-row row-link" href={link('forum', q.id)}>
                            <Avatar name={nameOf(q.authorId)} />
                            <span className="quiz-row-text">
                                <strong>{q.title}</strong>
                                <span className="quiz-meta">
                                    <span>{nameOf(q.authorId)}</span><span>{courseName(courses, q.courseId)}</span>
                                </span>
                            </span>
                            <span className={`answer-count ${q.answerCount ? '' : 'none'}`}>
                                {q.answerCount ? <MessagesSquare size={16} /> : <CircleHelp size={16} />} {plural(q.answerCount, 'réponse')}
                            </span>
                        </a>
                    </li>
                ))}
            </ul>
        </Section>
    )
}
