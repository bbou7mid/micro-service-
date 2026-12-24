import api from '../services/api'
import useLoad from '../common/useLoad'
import Status from '../common/Status'
import { courseName, number } from '../common/format'
import { Figures } from './Figures'

const TRENDS = {
    UP: 'Vos derniers résultats progressent.',
    DOWN: 'Vos derniers résultats baissent.',
    STABLE: 'Vos résultats sont stables.',
    INSUFFICIENT_DATA: 'Passez plus de quiz pour voir votre tendance.',
}

export default function Progress({ studentId, courses }) {
    const { data, error } = useLoad(async () => (await api.get(`/analytics/students/${studentId}/progress`)).data)

    return (
        <section>
            <div className="quiz-title-row"><h1>Ma progression</h1></div>
            <Status error={error} data={data} />
            {data && (
                <>
                    <Figures items={[
                        ['Quiz passés', data.quizzesTaken],
                        ['Score moyen', data.quizzesTaken ? `${number(data.averageScore)} %` : 'Aucun'],
                        ['Séances de tutorat', data.sessionCount],
                        ['Minutes de tutorat', data.totalTutoringMinutes],
                        ['Questions au forum', data.forumPosts],
                    ]} />
                    <p className="quiz-muted" style={{ marginTop: 16 }}>{TRENDS[data.trend?.direction]}</p>

                    {data.courseSummaries.length > 0 && (
                        <>
                            <h2 className="space-title">Par cours</h2>
                            <div className="stat-scroll">
                                <table className="stat-table">
                                    <thead>
                                        <tr><th>Cours</th><th>Quiz</th><th>Score moyen</th><th>Séances</th><th>Questions</th></tr>
                                    </thead>
                                    <tbody>
                                        {data.courseSummaries.map((c) => (
                                            <tr key={c.courseId}>
                                                <td>{courseName(courses, c.courseId)}</td>
                                                <td>{c.quizzesTaken}</td>
                                                <td>{c.quizzesTaken ? `${number(c.averageScore)} %` : 'Aucun'}</td>
                                                <td>{c.sessionCount}</td>
                                                <td>{c.forumPosts}</td>
                                            </tr>
                                        ))}
                                    </tbody>
                                </table>
                            </div>
                        </>
                    )}
                </>
            )}
        </section>
    )
}
