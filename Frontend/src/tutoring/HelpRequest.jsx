import { useState } from 'react'
import api, { errorText } from '../services/api'
import { courseName } from '../common/format'

const ERRORS = {
    400: 'Choisissez une date à venir et une durée de 15 minutes ou plus.',
    409: 'Ce tuteur a déjà une séance à cette heure. Choisissez un autre horaire.',
    503: 'Le service des profils ne répond pas. Réessayez dans un instant.',
}

// Heure locale au format attendu par <input type="datetime-local">
const localNow = () => {
    const now = new Date()
    return new Date(now - now.getTimezoneOffset() * 60000).toISOString().slice(0, 16)
}

export default function HelpRequest({ account, courses, onPlanned }) {
    const [courseId, setCourseId] = useState('')
    const [topic, setTopic] = useState('')
    const [request, setRequest] = useState(null)
    const [tutors, setTutors] = useState([])
    const [plan, setPlan] = useState({ tutorId: '', scheduledAt: '', durationMin: 60 })
    const [min] = useState(localNow)
    const [busy, setBusy] = useState(false)
    const [message, setMessage] = useState('')
    const change = (event) => setPlan({ ...plan, [event.target.name]: event.target.value })

    const run = async (event, action) => {
        event.preventDefault()
        setBusy(true)
        setMessage('')
        try {
            await action()
        } catch (error) {
            setMessage(errorText(error, ERRORS))
        } finally {
            setBusy(false)
        }
    }

    const ask = async () => {
        const { data } = await api.post('/tutoring/requests', {
            studentId: account.id, courseId: Number(courseId), topic: topic.trim(),
        })
        const found = (await api.get(`/tutoring/requests/${data.id}/tutors`)).data
        setTutors(found.filter((t) => t.accountId !== account.id))
        setRequest(data)
    }

    const accept = async () => {
        await api.post(`/tutoring/requests/${request.id}/accept`, {
            tutorId: Number(plan.tutorId),
            scheduledAt: `${plan.scheduledAt}:00`,
            durationMin: Number(plan.durationMin),
        })
        onPlanned()
    }

    return (
        <section>
            <div className="quiz-title-row"><h1>Demander de l&apos;aide</h1></div>
            {message && <p className="quiz-message" role="alert">{message}</p>}

            {!request && (
                <form className="panel narrow" onSubmit={(event) => run(event, ask)}>
                    <div className="quiz-fields">
                        <label className="wide">
                            Cours
                            <select required value={courseId} onChange={(e) => setCourseId(e.target.value)}>
                                <option value="">Choisir un cours</option>
                                {courses.map((c) => <option key={c.id} value={c.id}>{c.title}</option>)}
                            </select>
                        </label>
                        <label className="wide">
                            Ce que vous voulez comprendre
                            <input required maxLength={255} value={topic} onChange={(e) => setTopic(e.target.value)} />
                        </label>
                    </div>
                    <div className="quiz-form-end">
                        <button type="submit" className="quiz-button" disabled={busy || !topic.trim()}>Voir les tuteurs</button>
                    </div>
                </form>
            )}

            {request && (
                <p className="quiz-meta">
                    <span>{courseName(courses, request.courseId)}</span>
                    <span>{request.topic}</span>
                </p>
            )}
            {request && tutors.length === 0 && (
                <>
                    <p className="quiz-muted" style={{ marginTop: 16 }}>Aucun tuteur pour ce cours pour le moment.</p>
                    <div className="quiz-form-end">
                        <button type="button" className="quiz-button light" onClick={() => setRequest(null)}>Choisir un autre cours</button>
                    </div>
                </>
            )}
            {request && tutors.length > 0 && (
                <form className="panel narrow" onSubmit={(event) => run(event, accept)}>
                    <div className="quiz-fields">
                        <label className="wide">
                            Tuteur (les mieux notés en premier)
                            <select name="tutorId" required value={plan.tutorId} onChange={change}>
                                <option value="">Choisir un tuteur</option>
                                {tutors.map((t) => (
                                    <option key={t.id} value={t.id}>
                                        {t.fullName ?? `Profil n° ${t.id}`}{t.level ? `, ${t.level}` : ''}
                                    </option>
                                ))}
                            </select>
                        </label>
                        <label>
                            Date et heure
                            <input name="scheduledAt" type="datetime-local" required min={min} value={plan.scheduledAt} onChange={change} />
                        </label>
                        <label>
                            Durée en minutes
                            <input name="durationMin" type="number" required min={15} max={480} value={plan.durationMin} onChange={change} />
                        </label>
                    </div>
                    <div className="quiz-form-end">
                        <button type="submit" className="quiz-button" disabled={busy}>Planifier la séance</button>
                    </div>
                </form>
            )}
        </section>
    )
}
