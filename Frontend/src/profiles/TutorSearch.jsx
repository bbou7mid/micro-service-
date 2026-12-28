import { useState } from 'react'
import { Star } from 'lucide-react'
import Avatar from '../common/Avatar'
import api from '../services/api'
import useLoad from '../common/useLoad'
import Status from '../common/Status'
import { DAYS, rating } from '../common/format'

export default function TutorSearch({ courses }) {
    const [selected, setSelected] = useState('')
    const courseId = selected || courses[0]?.id
    const { data, error } = useLoad(
        async () => (courseId ? (await api.get('/profiles/tutors', { params: { courseId } })).data : []),
        courseId,
    )

    return (
        <section>
            <div className="quiz-title-row">
                <h1>Trouver un tuteur</h1>
                <select aria-label="Choisir un cours" value={courseId ?? ''} onChange={(e) => setSelected(e.target.value)}>
                    {courses.map((c) => <option key={c.id} value={c.id}>{c.title}</option>)}
                </select>
            </div>
            <Status error={error} data={data} empty="Aucun tuteur pour ce cours." />
            <ul className="quiz-list">
                {data?.map((tutor) => (
                    <li key={tutor.id} className="quiz-row">
                        <Avatar name={tutor.fullName ?? ''} size={48} />
                        <div className="quiz-row-text">
                            <h2>{tutor.fullName ?? `Profil n° ${tutor.id}`}</h2>
                            <p className="quiz-meta">
                                {tutor.level && <span>{tutor.level}</span>}
                                {tutor.availabilities.map((a) => (
                                    <span key={a.id}>{DAYS[a.dayOfWeek]} {a.startTime.slice(0, 5)}-{a.endTime.slice(0, 5)}</span>
                                ))}
                            </p>
                        </div>
                        <span className="stars-given"><Star size={16} /> {rating(tutor.rating, tutor.ratingCount)}</span>
                    </li>
                ))}
            </ul>
        </section>
    )
}
