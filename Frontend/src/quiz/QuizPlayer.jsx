import { useCallback, useEffect, useRef, useState } from 'react'
import { ArrowLeft, ArrowRight, CircleAlert, CircleHelp, Clock, Play, Send } from 'lucide-react'
import quizService, { errorMessage } from '../services/quizService'
import useLoad from '../common/useLoad'
import Ring from '../common/Ring'
import Status, { Empty, Loading } from '../common/Status'
import Cover from '../courses/Cover'
import { DIFFICULTIES } from './difficulties'

const format = (seconds) =>
    `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}`

// Présente le quiz : le chronomètre ne démarre qu'au clic sur Commencer.
export default function QuizPlayer({ quizId, account, onDone }) {
    const [started, setStarted] = useState(false)
    const { data, error } = useLoad(async () => {
        const [quizzes, courses, mine] = await Promise.all([
            quizService.list(), quizService.courses().catch(() => []), quizService.results(account.id),
        ])
        const quiz = quizzes.find((q) => q.id === quizId) ?? null
        return {
            quiz,
            course: courses.find((c) => c.id === quiz?.courseId),
            result: mine.results.find((r) => r.quizId === quizId),
        }
    })

    if (started) return <Questions quizId={quizId} onDone={onDone} />

    const back = <button type="button" className="space-back" onClick={onDone}><ArrowLeft size={16} /> Tous les quiz</button>
    if (!data) return <>{back}<Status error={error} data={data} /></>
    if (!data.quiz) return <>{back}<Empty>Ce quiz n&apos;existe plus.</Empty></>

    const { quiz, course, result } = data
    return (
        <>
            {back}
            <section className="quiz-intro rise">
                <Cover module={course?.moduleName} />
                <div className="quiz-intro-body">
                    <span className={`quiz-level ${quiz.difficulty.toLowerCase()}`}>{DIFFICULTIES[quiz.difficulty]}</span>
                    <h1>{quiz.title}</h1>
                    <p className="quiz-muted">{course?.title}</p>
                    {result ? (
                        <>
                            <Ring score={result.score} passed={result.passed} size={110} />
                            <p>Vous avez déjà répondu à ce quiz. Une seule tentative est permise.</p>
                            <button type="button" className="quiz-button" onClick={onDone}>Voir les autres quiz</button>
                        </>
                    ) : (
                        <>
                            <ul className="quiz-rules">
                                <li><CircleHelp size={20} /> <span><strong>{quiz.questionCount}</strong> question{quiz.questionCount > 1 && 's'}, une bonne réponse à chaque fois</span></li>
                                <li><Clock size={20} /> <span><strong>{quiz.durationMin} minutes</strong>, le temps commence au clic</span></li>
                                <li><CircleAlert size={20} /> <span><strong>Une seule tentative</strong>, il faut 50 % pour réussir</span></li>
                            </ul>
                            <button type="button" className="quiz-button big" onClick={() => setStarted(true)}>
                                <Play size={18} /> Commencer le quiz
                            </button>
                        </>
                    )}
                </div>
            </section>
        </>
    )
}

function Questions({ quizId, onDone }) {
    const [quiz, setQuiz] = useState(null)
    const [deadline, setDeadline] = useState(null)
    const [left, setLeft] = useState(null)
    const [step, setStep] = useState(0)
    const [answers, setAnswers] = useState({})
    const [result, setResult] = useState(null)
    const [message, setMessage] = useState('')
    const [sending, setSending] = useState(false)
    const sent = useRef(false)

    // Ouvrir le quiz démarre le chronomètre côté serveur.
    useEffect(() => {
        let active = true
        quizService.get(quizId).then((data) => {
            if (!active) return
            if (data.remainingSeconds === 0) {
                setMessage('Le temps de ce quiz est écoulé.')
                return
            }
            setQuiz(data)
            setLeft(data.remainingSeconds)
            setDeadline(Date.now() + data.remainingSeconds * 1000)
        }).catch((error) => active && setMessage(errorMessage(error)))
        return () => { active = false }
    }, [quizId])

    const submit = useCallback(async () => {
        if (sent.current) return
        sent.current = true
        setSending(true)
        setMessage('')
        try {
            setResult(await quizService.submit(quizId, quiz.questions.map((q) => ({
                questionId: q.id,
                answer: answers[q.id] ?? null,
            }))))
        } catch (error) {
            setMessage(errorMessage(error))
            // une panne réseau peut être retentée ; un refus de MS5 est définitif
            sent.current = error.response?.status === 409
        } finally {
            setSending(false)
        }
    }, [quizId, quiz, answers])

    useEffect(() => {
        if (!deadline || result) return undefined
        const timer = setInterval(() => {
            const seconds = Math.max(0, Math.ceil((deadline - Date.now()) / 1000))
            setLeft(seconds)
            if (seconds === 0) {
                clearInterval(timer)
                submit()
            }
        }, 500)
        return () => clearInterval(timer)
    }, [deadline, result, submit])

    if (result) {
        const many = result.correctAnswers > 1 ? 's' : ''
        return (
            <section className="quiz-result rise" role="status">
                <Ring score={result.score} passed={result.passed} size={180} />
                <h1>{result.passed ? 'Quiz réussi !' : 'Quiz non réussi'}</h1>
                <p>{result.correctAnswers} bonne{many} réponse{many} sur {result.totalQuestions}. Il faut 50 % pour réussir.</p>
                <button type="button" className="quiz-button big" onClick={onDone}>Retour aux quiz</button>
            </section>
        )
    }

    if (!quiz) {
        return message ? (
            <>
                <p className="quiz-message" role="alert">{message}</p>
                <button type="button" className="quiz-button" onClick={onDone}>Retour aux quiz</button>
            </>
        ) : <Loading />
    }

    const total = quiz.questions.length
    const question = quiz.questions[step]
    const missing = total - Object.keys(answers).length
    const last = step === total - 1

    return (
        <section className="player">
            <div className="player-head">
                <h1>{quiz.title}</h1>
                <span className={`quiz-timer ${left <= 60 ? 'ko' : ''}`} role="timer"><Clock size={18} /> {format(left)}</span>
            </div>

            <nav className="player-steps" aria-label="Questions">
                {quiz.questions.map((q, i) => (
                    <button
                        key={q.id}
                        type="button"
                        className={answers[q.id] === undefined ? '' : 'done'}
                        aria-current={i === step ? 'step' : undefined}
                        aria-label={`Question ${i + 1}${answers[q.id] === undefined ? '' : ', répondue'}`}
                        onClick={() => setStep(i)}
                    >
                        {i + 1}
                    </button>
                ))}
            </nav>

            <form onSubmit={(e) => { e.preventDefault(); if (last) submit(); else setStep(step + 1) }}>
                <fieldset key={question.id} className="quiz-question slide" disabled={sending}>
                    <legend>
                        <small>Question {step + 1} sur {total}</small>
                        {question.text}
                    </legend>
                    {question.options.map((option, i) => (
                        <label key={option} className="quiz-option">
                            <input
                                type="radio"
                                name={`q${question.id}`}
                                checked={answers[question.id] === option}
                                onChange={() => setAnswers({ ...answers, [question.id]: option })}
                            />
                            <span className="option-letter" aria-hidden="true">{String.fromCharCode(65 + i)}</span>
                            {option}
                        </label>
                    ))}
                </fieldset>

                {message && <p className="quiz-message" role="alert">{message}</p>}

                <div className="player-foot">
                    <button type="button" className="quiz-button light" disabled={step === 0 || sending} onClick={() => setStep(step - 1)}>
                        <ArrowLeft size={16} /> Précédente
                    </button>
                    <span className="quiz-muted">
                        {missing === 0 ? 'Toutes les questions ont une réponse.' : `${missing} question${missing > 1 ? 's' : ''} sans réponse.`}
                    </span>
                    {/* deux clés : un double clic sur Suivante ne doit pas envoyer le quiz */}
                    {last ? (
                        <button key="send" type="submit" className="quiz-button" disabled={sending} aria-busy={sending}>
                            Envoyer mes réponses <Send size={16} />
                        </button>
                    ) : (
                        <button key="next" type="submit" className="quiz-button">Suivante <ArrowRight className="move" size={16} /></button>
                    )}
                </div>
            </form>
        </section>
    )
}
