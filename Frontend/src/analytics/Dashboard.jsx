import api from '../services/api'
import useLoad from '../common/useLoad'
import Status from '../common/Status'
import { courseName, number } from '../common/format'
import { Bars, Figures } from './Figures'

export default function Dashboard({ courses }) {
    const { data, error } = useLoad(async () => (await api.get('/analytics/dashboard')).data)

    return (
        <section>
            <div className="quiz-title-row"><h1>Tableau de bord</h1></div>
            <Status error={error} data={data} />
            {data && (
                <>
                    <Figures items={[
                        ['Séances terminées', data.totalSessionsCompleted],
                        ['Tuteurs actifs', data.distinctTutors],
                        ['Étudiants aidés', data.distinctStudents],
                        ['Score moyen aux quiz', `${number(data.averageQuizScore)} %`],
                        ['Quiz réussis', `${number(data.quizPassRate)} %`],
                        ['Questions au forum', data.totalForumPosts],
                    ]} />
                    {data.sessionsPerCourse.length > 0 && (
                        <Bars
                            title="Séances par cours"
                            rows={data.sessionsPerCourse.map((c) => [courseName(courses, c.courseId), c.sessionCount])}
                        />
                    )}
                </>
            )}
        </section>
    )
}
