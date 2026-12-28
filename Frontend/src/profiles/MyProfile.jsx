import { useState } from 'react'
import { Star } from 'lucide-react'
import api, { errorText, getOrNull } from '../services/api'
import useLoad from '../common/useLoad'
import toast from '../common/toast'
import Status from '../common/Status'
import { DAYS, courseName, rating } from '../common/format'

export default function MyProfile({ account, courses }) {
    const { data: profile, error, reload } = useLoad(() => getOrNull(`/profiles/by-account/${account.id}`))
    const [message, setMessage] = useState('')

    // Rend true quand l'enregistrement a réussi.
    const run = async (action) => {
        setMessage('')
        try {
            await action()
            reload()
            return true
        } catch (e) {
            setMessage(errorText(e))
            return false
        }
    }

    return (
        <section>
            <div className="quiz-title-row"><h1>Mon profil</h1></div>
            {message && <p className="quiz-message" role="alert">{message}</p>}
            <Status error={error} data={profile} />
            {profile === null && (
                <p className="quiz-muted">Vous n&apos;avez pas encore de profil. Créez-le pour demander ou proposer de l&apos;aide.</p>
            )}
            {profile !== undefined && (
                <IdentityForm key={profile?.id ?? 'new'} account={account} profile={profile} run={run} />
            )}
            {profile && (
                <>
                    <p className="badge"><Star size={16} /> Ma note de tuteur : {rating(profile.rating, profile.ratingCount)}</p>
                    <Subjects profile={profile} courses={courses} run={run} />
                    <Availabilities profile={profile} run={run} />
                </>
            )}
        </section>
    )
}

function IdentityForm({ account, profile, run }) {
    const [fullName, setFullName] = useState(profile?.fullName ?? account.fullName ?? '')
    const [level, setLevel] = useState(profile?.level ?? '')

    const submit = async (event) => {
        event.preventDefault()
        const body = { fullName, level }
        const saved = await run(() => (profile ? api.put(`/profiles/${profile.id}`, body) : api.post('/profiles', body)))
        if (saved) toast('Profil enregistré')
    }

    return (
        <form className="panel" onSubmit={submit}>
            <div className="quiz-fields">
                <label>
                    Nom complet
                    <input required maxLength={255} value={fullName} onChange={(e) => setFullName(e.target.value)} />
                </label>
                <label>
                    Niveau
                    <input maxLength={255} placeholder="4e année" value={level} onChange={(e) => setLevel(e.target.value)} />
                </label>
            </div>
            <div className="quiz-form-end">
                <button type="submit" className="quiz-button" disabled={!fullName.trim()}>
                    {profile ? 'Enregistrer' : 'Créer mon profil'}
                </button>
            </div>
        </form>
    )
}

function Subjects({ profile, courses, run }) {
    const [courseId, setCourseId] = useState('')
    const [type, setType] = useState('NEED')
    const of = (wanted) => profile.subjects.filter((s) => s.type === wanted)

    const submit = async (event) => {
        event.preventDefault()
        if (await run(() => api.post(`/profiles/${profile.id}/subjects`, { courseId: Number(courseId), type }))) {
            setCourseId('')
            toast('Matière ajoutée')
        }
    }

    return (
        <>
            <h2 className="space-title">Mes matières</h2>
            <ul className="quiz-list">
                {[['STRENGTH', 'Je peux aider en'], ['NEED', "J'ai besoin d'aide en"]].map(([key, label]) => (
                    <li key={key} className="quiz-row">
                        <div className="quiz-row-text">
                            <h2>{label}</h2>
                            <p className="quiz-meta">
                                {of(key).length === 0 && <span>Aucune matière</span>}
                                {of(key).map((s) => <span key={s.id} className="badge">{courseName(courses, s.courseId)}</span>)}
                            </p>
                        </div>
                    </li>
                ))}
            </ul>
            <form className="panel" onSubmit={submit}>
                <div className="quiz-fields">
                    <label>
                        Cours
                        <select required value={courseId} onChange={(e) => setCourseId(e.target.value)}>
                            <option value="">Choisir un cours</option>
                            {courses.map((c) => <option key={c.id} value={c.id}>{c.title}</option>)}
                        </select>
                    </label>
                    <label>
                        Mon choix
                        <select value={type} onChange={(e) => setType(e.target.value)}>
                            <option value="NEED">J&apos;ai besoin d&apos;aide</option>
                            <option value="STRENGTH">Je peux aider</option>
                        </select>
                    </label>
                </div>
                <div className="quiz-form-end">
                    <button type="submit" className="quiz-button light">Ajouter la matière</button>
                </div>
            </form>
        </>
    )
}

function Availabilities({ profile, run }) {
    const [slot, setSlot] = useState({ dayOfWeek: 'MONDAY', startTime: '14:00', endTime: '16:00' })
    const change = (event) => setSlot({ ...slot, [event.target.name]: event.target.value })
    const submit = async (event) => {
        event.preventDefault()
        if (await run(() => api.post(`/profiles/${profile.id}/availabilities`, slot))) toast('Disponibilité ajoutée')
    }
    const valid = slot.startTime && slot.endTime > slot.startTime

    return (
        <>
            <h2 className="space-title">Mes disponibilités</h2>
            {profile.availabilities.length === 0 && <p className="quiz-muted">Aucune disponibilité.</p>}
            <ul className="quiz-list">
                {profile.availabilities.map((a) => (
                    <li key={a.id} className="quiz-row">
                        {DAYS[a.dayOfWeek]}, de {a.startTime.slice(0, 5)} à {a.endTime.slice(0, 5)}
                    </li>
                ))}
            </ul>
            <form className="panel" onSubmit={submit}>
                <div className="quiz-fields">
                    <label>
                        Jour
                        <select name="dayOfWeek" value={slot.dayOfWeek} onChange={change}>
                            {Object.entries(DAYS).map(([key, label]) => <option key={key} value={key}>{label}</option>)}
                        </select>
                    </label>
                    <label>
                        De
                        <input name="startTime" type="time" required value={slot.startTime} onChange={change} />
                    </label>
                    <label>
                        À
                        <input name="endTime" type="time" required value={slot.endTime} onChange={change} />
                    </label>
                </div>
                <div className="quiz-form-end">
                    {!valid && <span className="quiz-muted">L&apos;heure de fin doit être après le début.</span>}
                    <button type="submit" className="quiz-button light" disabled={!valid}>Ajouter la disponibilité</button>
                </div>
            </form>
        </>
    )
}
