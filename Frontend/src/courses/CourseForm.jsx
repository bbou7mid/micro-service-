import { useState } from 'react'
import api, { errorText } from '../services/api'

export default function CourseForm({ course, modules, onCancel, onSaved }) {
    const [form, setForm] = useState({
        title: course?.title ?? '',
        description: course?.description ?? '',
        moduleId: course?.moduleId ?? '',
    })
    const [sending, setSending] = useState(false)
    const [message, setMessage] = useState('')
    const change = (event) => setForm({ ...form, [event.target.name]: event.target.value })

    const submit = async (event) => {
        event.preventDefault()
        setSending(true)
        const body = { ...form, moduleId: Number(form.moduleId) }
        try {
            const { data } = course
                ? await api.put(`/courses/${course.id}`, body)
                : await api.post('/courses', body)
            onSaved(data)
        } catch (error) {
            setMessage(errorText(error))
            setSending(false)
        }
    }

    if (modules.length === 0) {
        return (
            <section>
                <div className="quiz-title-row"><h1>Nouveau cours</h1></div>
                <p className="quiz-muted">Un cours appartient à un module. Créez d&apos;abord un module, dans l&apos;onglet Modules.</p>
                <div className="quiz-form-end">
                    <button type="button" className="quiz-button" onClick={onCancel}>Retour aux cours</button>
                </div>
            </section>
        )
    }

    return (
        <form className="narrow" onSubmit={submit}>
            <div className="quiz-title-row"><h1>{course ? 'Modifier le cours' : 'Nouveau cours'}</h1></div>
            {message && <p className="quiz-message" role="alert">{message}</p>}
            <div className="quiz-fields">
                <label className="wide">
                    Titre
                    <input name="title" required maxLength={255} value={form.title} onChange={change} />
                </label>
                <label className="wide">
                    Module
                    <select name="moduleId" required value={form.moduleId} onChange={change}>
                        <option value="">Choisir un module</option>
                        {modules.map((m) => <option key={m.id} value={m.id}>{m.name} ({m.level})</option>)}
                    </select>
                </label>
                <label className="wide">
                    Description
                    <textarea name="description" required maxLength={10000} rows={6} value={form.description} onChange={change} />
                </label>
            </div>
            <div className="quiz-form-end">
                <button type="button" className="quiz-button light" onClick={onCancel}>Annuler</button>
                <button type="submit" className="quiz-button" disabled={sending || !form.title.trim() || !form.description.trim()}>
                    Enregistrer
                </button>
            </div>
        </form>
    )
}
