import { useState } from 'react'
import { CalendarDays, Check, Clock, Star, X } from 'lucide-react'
import api, { errorText, getOrNull } from '../services/api'
import useLoad from '../common/useLoad'
import toast from '../common/toast'
import Status from '../common/Status'
import { courseName } from '../common/format'

const STATUS = { PLANNED: 'Planifiée', DONE: 'Terminée', CANCELLED: 'Annulée' }

// MS4 ne donne que des numéros : les noms viennent des profils (MS2).
async function loadSessions(account) {
    const { data } = await api.get('/tutoring/sessions')
    const names = {}
    const urls = new Set(data.flatMap((s) => [`/profiles/${s.tutorId}`, `/profiles/by-account/${s.helpRequest.studentId}`]))
    await Promise.all([...urls].map(async (url) => {
        names[url] = (await getOrNull(url).catch(() => null))?.fullName
    }))
    names[`/profiles/by-account/${account.id}`] ??= account.fullName
    return data
        .map((s) => ({
            ...s,
            tutor: names[`/profiles/${s.tutorId}`] ?? `Tuteur n° ${s.tutorId}`,
            student: names[`/profiles/by-account/${s.helpRequest.studentId}`] ?? `Étudiant n° ${s.helpRequest.studentId}`,
        }))
        .sort((a, b) => b.scheduledAt.localeCompare(a.scheduledAt))
}

function DateTile({ value }) {
    const day = new Date(value)
    return (
        <span className="date-tile" aria-hidden="true">
            <strong>{day.getDate()}</strong>
            {day.toLocaleDateString('fr-FR', { month: 'short' })}
        </span>
    )
}

export default function SessionList({ account, courses }) {
    const { data, error, reload } = useLoad(() => loadSessions(account))
    const [busy, setBusy] = useState(false)
    const [message, setMessage] = useState('')

    const run = async (action) => {
        setBusy(true)
        setMessage('')
        try {
            await action()
            toast('Séance mise à jour')
            reload()
        } catch (e) {
            setMessage(errorText(e, { 409: 'Cette séance est déjà terminée ou annulée.' }))
        } finally {
            setBusy(false)
        }
    }
    const setStatus = (id, status) => run(() => api.patch(`/tutoring/sessions/${id}/status`, { status }))

    return (
        <section>
            <div className="quiz-title-row">
                <h1>{account.role === 'ADMIN' ? 'Toutes les séances' : 'Mes séances'}</h1>
            </div>
            {message && <p className="quiz-message" role="alert">{message}</p>}
            <Status error={error} data={data} empty="Aucune séance pour le moment." />
            <ul className="quiz-list">
                {data?.map((s) => (
                    <li key={s.id} className="quiz-row">
                        <DateTile value={s.scheduledAt} />
                        <div className="quiz-row-text">
                            <h2>{s.helpRequest.topic}</h2>
                            <p className="quiz-meta">
                                <span>{courseName(courses, s.helpRequest.courseId)}</span>
                                <span>
                                    <CalendarDays size={14} /> {new Date(s.scheduledAt).toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' })}
                                </span>
                                <span><Clock size={14} /> {s.durationMin} min</span>
                            </p>
                            <p className="quiz-meta">
                                <span>Tuteur : {s.tutor}</span>
                                <span>Étudiant : {s.student}</span>
                            </p>
                        </div>
                        <div className="quiz-actions">
                            {s.status === 'PLANNED' ? (
                                <>
                                    <button type="button" className="quiz-button light" disabled={busy} onClick={() => setStatus(s.id, 'DONE')}>
                                        <Check size={16} /> Terminer
                                    </button>
                                    <button type="button" className="quiz-button light danger" disabled={busy} onClick={() => setStatus(s.id, 'CANCELLED')}>
                                        <X size={16} /> Annuler la séance
                                    </button>
                                </>
                            ) : <span className={`badge ${s.status.toLowerCase()}`}>{STATUS[s.status]}</span>}
                            {s.rating && <span className="stars-given"><Star size={16} /> {s.rating} / 5</span>}
                            {s.status === 'DONE' && !s.rating && s.helpRequest.studentId === account.id && (
                                <span className="space-stars" role="group" aria-label="Noter le tuteur">
                                    {[1, 2, 3, 4, 5].map((n) => (
                                        <button
                                            key={n}
                                            type="button"
                                            aria-label={`Donner ${n} sur 5`}
                                            disabled={busy}
                                            onClick={() => run(() => api.post(`/tutoring/sessions/${s.id}/rating`, { rating: n }))}
                                        >
                                            <Star size={22} />
                                        </button>
                                    ))}
                                </span>
                            )}
                        </div>
                    </li>
                ))}
            </ul>
        </section>
    )
}
