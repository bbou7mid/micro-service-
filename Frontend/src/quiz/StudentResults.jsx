import quizService from '../services/quizService'
import useLoad from '../common/useLoad'
import Ring from '../common/Ring'
import Status, { Empty } from '../common/Status'

export default function StudentResults({ studentId }) {
    const { data, error } = useLoad(() => quizService.results(studentId))

    return (
        <section>
            <div className="quiz-title-row">
                <h1>Mes résultats</h1>
                {data?.results.length > 0 && <strong className="badge">Moyenne : {data.averageScore} %</strong>}
            </div>
            <Status error={error} data={data} />
            {data?.results.length === 0 && <Empty>Vous n&apos;avez pas encore répondu à un quiz.</Empty>}
            <ul className="quiz-list">
                {data?.results.map((result) => (
                    <li key={result.attemptId} className="quiz-row">
                        <Ring score={result.score} passed={result.passed} size={58} />
                        <div className="quiz-row-text">
                            <h2>{result.quizTitle}</h2>
                            <p className="quiz-meta">
                                {/* MS5 envoie l'heure en UTC, sans le Z */}
                                {new Date(`${result.submittedAt}Z`).toLocaleString('fr-FR', {
                                    dateStyle: 'long', timeStyle: 'short',
                                })}
                            </p>
                        </div>
                        <span className={`quiz-score ${result.passed ? 'ok' : 'ko'}`}>{result.passed ? 'Réussi' : 'Échoué'}</span>
                    </li>
                ))}
            </ul>
        </section>
    )
}
