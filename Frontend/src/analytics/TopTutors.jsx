import { useState } from 'react'
import { Star } from 'lucide-react'
import Avatar from '../common/Avatar'
import api, { getOrNull } from '../services/api'
import useLoad from '../common/useLoad'
import Status from '../common/Status'
import { plural, rating } from '../common/format'

export default function TopTutors({ courses }) {
    const [courseId, setCourseId] = useState('')
    const { data, error } = useLoad(async () => {
        const list = (await api.get('/analytics/top-tutors', { params: { limit: 10, courseId: courseId || undefined } })).data
        return Promise.all(list.map(async (t) => ({
            ...t,
            name: (await getOrNull(`/profiles/${t.tutorId}`).catch(() => null))?.fullName ?? `Tuteur n° ${t.tutorId}`,
        })))
    }, courseId)

    return (
        <section>
            <div className="quiz-title-row">
                <h1>Meilleurs tuteurs</h1>
                <select aria-label="Filtrer par cours" value={courseId} onChange={(e) => setCourseId(e.target.value)}>
                    <option value="">Tous les cours</option>
                    {courses.map((c) => <option key={c.id} value={c.id}>{c.title}</option>)}
                </select>
            </div>
            <Status error={error} data={data} empty="Aucune séance terminée pour le moment." />
            <ol className="quiz-list">
                {data?.map((t) => (
                    <li key={t.tutorId} className="quiz-row">
                        <strong className={`rank rank-${t.rank}`}>{t.rank}</strong>
                        <Avatar name={t.name} size={44} />
                        <div className="quiz-row-text">
                            <h2>{t.name}</h2>
                            <p className="quiz-meta"><span>{plural(t.sessionsCompleted, 'séance')}</span></p>
                        </div>
                        <span className="stars-given"><Star size={16} /> {rating(t.averageRating, t.ratingCount)}</span>
                    </li>
                ))}
            </ol>
        </section>
    )
}
