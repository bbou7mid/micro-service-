import { useCallback, useEffect, useRef, useState } from 'react'
import { Clock } from 'lucide-react'
import quizService, { errorMessage } from '../services/quizService'

const format = (seconds) =>
    `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}`

export default function QuizPlayer({ quizId, onDone }) {
    const [quiz, setQuiz] = useState(null)
    const [deadline, setDeadline] = useState(null)
    const [left, setLeft] = useState(null)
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
        return (
            <section className="quiz-result">
                <h1>{result.passed ? 'Quiz réussi !' : 'Quiz non réussi'}</h1>
                <p className={`quiz-big-score ${result.passed ? 'ok' : 'ko'}`}>{result.score} %</p>
                <p>
                    {result.correctAnswers} bonne{result.correctAnswers > 1 && 's'} réponse{result.correctAnswers > 1 && 's'} sur {result.totalQuestions}.
                    Il faut 50 % pour réussir.
                </p>
                <button type="button" className="quiz-button" onClick={onDone}>Retour aux quiz</button>
            </section>
        )
    }

    if (!quiz) {
        return (
            <section>
                {message
                    ? <p className="quiz-message" role="alert">{message}</p>
                    : <p className="quiz-muted">Chargement...</p>}
                {message && <button type="button" className="quiz-button" onClick={onDone}>Retour aux quiz</button>}
            </section>
        )
    }

    const answered = Object.keys(answers).length

    return (
        <section>
            <div className="quiz-title-row sticky">
                <h1>{quiz.title}</h1>
                <span className={`quiz-timer ${left <= 60 ? 'ko' : ''}`} role="timer">
                    <Clock size={18} /> {format(left)}
                </span>
            </div>

            <form onSubmit={(e) => { e.preventDefault(); submit() }}>
                {quiz.questions.map((question, index) => (
                    <fieldset key={question.id} className="quiz-question" disabled={sending}>
                        <legend>{index + 1}. {question.text}</legend>
                        {question.options.map((option) => (
                            <label key={option} className="quiz-option">
                                <input
                                    type="radio"
                                    name={`q${question.id}`}
                                    checked={answers[question.id] === option}
                                    onChange={() => setAnswers({ ...answers, [question.id]: option })}
                                />
                                {option}
                            </label>
                        ))}
                    </fieldset>
                ))}

                {message && <p className="quiz-message" role="alert">{message}</p>}

                <div className="quiz-form-end">
                    <span className="quiz-muted">
                        {answered} sur {quiz.questions.length} répondue{answered > 1 && 's'}. Une seule tentative est permise.
                    </span>
                    <button type="submit" className="quiz-button" disabled={sending}>
                        {sending ? 'Envoi...' : 'Envoyer mes réponses'}
                    </button>
                </div>
            </form>
        </section>
    )
}
