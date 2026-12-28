import { useState } from 'react'
import {
    ArrowLeft, ArrowRight, Dumbbell, ExternalLink, Eye, FileText, Link2, MessageCircleQuestion, Pencil, Play, Plus,
} from 'lucide-react'
import api, { errorText } from '../services/api'
import useLoad from '../common/useLoad'
import Status from '../common/Status'
import ConfirmButton from '../common/ConfirmButton'
import toast from '../common/toast'
import { plural } from '../common/format'
import { link } from '../common/router'
import quizService from '../services/quizService'
import { DIFFICULTIES } from '../quiz/difficulties'
import Cover from './Cover'

const TYPES = ['PDF', 'Vidéo', 'Lien', 'Exercice']
const ICONS = { PDF: FileText, 'Vidéo': Play, Lien: Link2, Exercice: Dumbbell }

export default function CoursePage({ course, module, account, onBack, onEdit }) {
    const resources = useLoad(async () => (await api.get(`/courses/${course.id}/resources`)).data, course.id)
    const quizzes = useLoad(async () => (await quizService.list()).filter((q) => q.courseId === course.id), course.id)
    const [editing, setEditing] = useState(null)
    const [message, setMessage] = useState('')
    const canManage = account.role !== 'STUDENT'
    const canDelete = account.role === 'ADMIN'

    const remove = async (url, done) => {
        setMessage('')
        try {
            await api.delete(url)
            toast('Suppression faite')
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
            <header className="course-head rise">
                <Cover module={module?.name} />
                <div>
                    <span className="card-tag">{module?.name}</span>
                    <h1>{course.title}</h1>
                    <p className="quiz-meta">
                        <span>{module?.level}</span>
                        <span><Eye size={14} /> {plural(course.viewsCount, 'vue')}</span>
                    </p>
                </div>
            </header>
            <div className="quiz-actions course-actions">
                {!canDelete && (
                    <a className="quiz-button light" href={link('forum', 'ask')}>
                        <MessageCircleQuestion size={16} /> Poser une question
                    </a>
                )}
                {canManage && (
                    <button type="button" className="quiz-button light" onClick={onEdit}>
                        <Pencil size={16} /> Modifier
                    </button>
                )}
                {canDelete && (
                    <ConfirmButton question={`Supprimer « ${course.title} » ?`} onConfirm={() => remove(`/courses/${course.id}`, onBack)} />
                )}
            </div>
            {message && <p className="quiz-message" role="alert">{message}</p>}
            <p className="space-text panel">{course.description}</p>

            {quizzes.data?.length > 0 && (
                <>
                    <h2 className="space-title">Quiz de ce cours</h2>
                    <ul className="quiz-list">
                        {quizzes.data.map((q) => (
                            <li key={q.id} className="quiz-row">
                                <div className="quiz-row-text">
                                    <h3>{q.title}</h3>
                                    <p className="quiz-meta">
                                        <span className={`quiz-level ${q.difficulty.toLowerCase()}`}>{DIFFICULTIES[q.difficulty]}</span>
                                        <span>{plural(q.questionCount, 'question')}</span>
                                        <span>{q.durationMin} min</span>
                                    </p>
                                </div>
                                <a className="quiz-button" href={link('quiz', canManage ? '' : q.id)}>
                                    {canManage ? 'Gérer les quiz' : 'Ouvrir le quiz'} <ArrowRight className="move" size={16} />
                                </a>
                            </li>
                        ))}
                    </ul>
                </>
            )}

            <h2 className="space-title">Ressources</h2>
            <Status error={resources.error} data={resources.data} empty="Aucune ressource pour ce cours." />
            <ul className="quiz-list">
                {resources.data?.map((r) => (
                    <li key={r.id} className="quiz-row">
                        <ResourceIcon type={r.type} />
                        <div className="quiz-row-text">
                            <a className="space-link" href={r.url} target="_blank" rel="noreferrer">{r.title} <ExternalLink size={14} /></a>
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

function ResourceIcon({ type }) {
    const Icon = ICONS[type] ?? Link2
    return <span className="row-icon"><Icon size={18} /></span>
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
            toast('Ressource enregistrée')
            onSaved()
        } catch (error) {
            setMessage(errorText(error, { 400: "Vérifiez le titre et l'adresse (http:// ou https://)." }))
        }
    }

    return (
        <form className="panel" onSubmit={submit}>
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
