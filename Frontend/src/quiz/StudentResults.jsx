import { useEffect, useState } from 'react'
import quizService, { errorMessage } from '../services/quizService'

export default function StudentResults({ studentId }) {
    const [data, setData] = useState(null)
    const [message, setMessage] = useState('')

    useEffect(() => {
        let active = true
        quizService.results(studentId)
            .then((value) => active && setData(value))
            .catch((error) => active && setMessage(errorMessage(error)))
        return () => { active = false }
    }, [studentId])

    return (
        <section>
            <div className="quiz-title-row">
                <h1>Mes résultats</h1>
                {data?.results.length > 0 && (
                    <strong className="quiz-average">Moyenne : {data.averageScore} %</strong>
                )}
            </div>

            {message && <p className="quiz-message" role="alert">{message}</p>}
            {!data && !message && <p className="quiz-muted">Chargement...</p>}
            {data?.results.length === 0 && (
                <p className="quiz-muted">Vous n'avez pas encore répondu à un quiz.</p>
            )}

            <ul className="quiz-list">
                {data?.results.map((result) => (
                    <li key={result.attemptId} className="quiz-row">
                        <div className="quiz-row-text">
                            <h2>{result.quizTitle}</h2>
                            <p className="quiz-meta">
                                {/* MS5 envoie l'heure en UTC, sans le Z */}
                                {new Date(`${result.submittedAt}Z`).toLocaleString('fr-FR', {
                                    dateStyle: 'long', timeStyle: 'short',
                                })}
                            </p>
                        </div>
                        <span className={`quiz-score ${result.passed ? 'ok' : 'ko'}`}>
                            {result.score} % · {result.passed ? 'Réussi' : 'Échoué'}
                        </span>
                    </li>
                ))}
            </ul>
        </section>
    )
}
