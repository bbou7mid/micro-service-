import { useState } from 'react'
import { ArrowLeft, Pencil, Plus } from 'lucide-react'
import api, { errorText } from '../services/api'
import useLoad from '../common/useLoad'
import Status from '../common/Status'
import ConfirmButton from '../common/ConfirmButton'
import { plural } from '../common/format'

const TYPES = ['PDF', 'Vidéo', 'Lien', 'Exercice']

export default function CoursePage({ course, modules, account, onBack, onEdit }) {
    const resources = useLoad(async () => (await api.get(`/courses/${course.id}/resources`)).data, course.id)
    const [editing, setEditing] = useState(null)
    const [message, setMessage] = useState('')
    const canManage = account.role !== 'STUDENT'
    const canDelete = account.role === 'ADMIN'

    const remove = async (url, done) => {
        setMessage('')
        try {
            await api.delete(url)
            done()
        } catch (error) {
            setMessage(errorText(error, { 409: "Supprimez d'abord les ressources de ce cours." }))
        }
    }

    return (
        <section>
            <button type="button" className="space-back" onClick={onBack}>
                <ArrowLeft size={16} /> Tous les cours
            </button>
            <div className="quiz-title-row">
                <h1>{course.title}</h1>
                {canManage && (
                    <button type="button" className="quiz-button light" onClick={onEdit}>
                        <Pencil size={16} /> Modifier
                    </button>
                )}
                {canDelete && (
                    <ConfirmButton question="Supprimer ce cours ?" onConfirm={() => remove(`/courses/${course.id}`, onBack)} />
                )}
            </div>
            {message && <p className="quiz-message" role="alert">{message}</p>}
            <p className="quiz-meta">
                <span>{modules?.find((m) => m.id === course.moduleId)?.name}</span>
                <span>{plural(course.viewsCount, 'vue')}</span>
            </p>
            <p className="space-text" style={{ marginTop: 16 }}>{course.description}</p>

            <h2 className="space-title">Ressources</h2>
            <Status error={resources.error} data={resources.data} empty="Aucune ressource pour ce cours." />
            <ul className="quiz-list">
                {resources.data?.map((r) => (
                    <li key={r.id} className="quiz-row">
                        <div className="quiz-row-text">
                            <a className="space-link" href={r.url} target="_blank" rel="noreferrer">{r.title}</a>
                            <p className="quiz-meta"><span>{r.type}</span></p>
                        </div>
                        <div className="quiz-actions">
                            {canManage && (
                                <button type="button" className="quiz-button light" onClick={() => setEditing(r)}>
                                    <Pencil size={16} /> Modifier
                                </button>
                            )}
                            {canDelete && (
                                <ConfirmButton
                                    question="Supprimer cette ressource ?"
                                    onConfirm={() => remove(`/resources/${r.id}`, resources.reload)}
                                />
                            )}
                        </div>
                    </li>
                ))}
            </ul>

            {canManage && !editing && (
                <div className="quiz-form-end">
                    <button type="button" className="quiz-button" onClick={() => setEditing({})}>
                        <Plus size={18} /> Ajouter une ressource
                    </button>
                </div>
            )}
            {editing && (
                <ResourceForm
                    key={editing.id ?? 'new'}
                    courseId={course.id}
                    resource={editing}
                    onClose={() => setEditing(null)}
                    onSaved={() => { setEditing(null); resources.reload() }}
                />
            )}
        </section>
    )
}

function ResourceForm({ courseId, resource, onClose, onSaved }) {
    const [form, setForm] = useState({
        title: resource.title ?? '',
        type: resource.type ?? 'PDF',
        url: resource.url ?? '',
    })
    const [message, setMessage] = useState('')
    const change = (event) => setForm({ ...form, [event.target.name]: event.target.value })
    const types = TYPES.includes(form.type) ? TYPES : [...TYPES, form.type]

    const submit = async (event) => {
        event.preventDefault()
        try {
            if (resource.id) await api.put(`/resources/${resource.id}`, form)
            else await api.post(`/courses/${courseId}/resources`, form)
            onSaved()
        } catch (error) {
            setMessage(errorText(error, { 400: "Vérifiez le titre et l'adresse (http:// ou https://)." }))
        }
    }

    return (
        <form onSubmit={submit}>
            <h2 className="space-title">{resource.id ? 'Modifier la ressource' : 'Nouvelle ressource'}</h2>
            {message && <p className="quiz-message" role="alert">{message}</p>}
            <div className="quiz-fields">
                <label>
                    Titre
                    <input name="title" required maxLength={255} value={form.title} onChange={change} />
                </label>
                <label>
                    Type
                    <select name="type" value={form.type} onChange={change}>
                        {types.map((t) => <option key={t}>{t}</option>)}
                    </select>
                </label>
                <label className="wide">
                    Adresse du document ou de la vidéo
                    <input name="url" type="url" required maxLength={2048} pattern="https?://\S+" placeholder="https://" value={form.url} onChange={change} />
                </label>
            </div>
            <div className="quiz-form-end">
                <button type="button" className="quiz-button light" onClick={onClose}>Annuler</button>
                <button type="submit" className="quiz-button" disabled={!form.title.trim()}>Enregistrer</button>
            </div>
        </form>
    )
}
