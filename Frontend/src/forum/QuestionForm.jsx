import { useState } from 'react'
import forumService, { errorMessage } from '../services/forumService'

export default function QuestionForm({ courses, onCancel, onCreated }) {
    const [courseId, setCourseId] = useState('')
    const [title, setTitle] = useState('')
    const [content, setContent] = useState('')
    const [sending, setSending] = useState(false)
    const [message, setMessage] = useState('')

    const submit = async (event) => {
        event.preventDefault()
        setSending(true)
        setMessage('')
        try {
            const created = await forumService.ask({ courseId: Number(courseId), title, content })
            onCreated(created.id)
        } catch (error) {
            setMessage(errorMessage(error))
            setSending(false)
        }
    }

    return (
        <form className="narrow" onSubmit={submit}>
            <div className="quiz-title-row"><h1>Poser une question</h1></div>
            {message && <p className="quiz-message" role="alert">{message}</p>}

            <div className="quiz-fields">
                <label className="wide">
                    Cours
                    <select required value={courseId} onChange={(e) => setCourseId(e.target.value)}>
                        <option value="">Choisir un cours</option>
                        {courses.map((c) => <option key={c.id} value={c.id}>{c.title}</option>)}
                    </select>
                </label>
                <label className="wide">
                    Titre
                    <input required maxLength={200} value={title} onChange={(e) => setTitle(e.target.value)} />
                </label>
                <label className="wide">
                    Votre question
                    <textarea required maxLength={5000} rows={6} value={content} onChange={(e) => setContent(e.target.value)} />
                </label>
            </div>

            <div className="quiz-form-end">
                <button type="button" className="quiz-button light" onClick={onCancel}>Annuler</button>
                <button type="submit" className="quiz-button" disabled={sending || !title.trim() || !content.trim()}>
                    {sending ? 'Envoi...' : 'Publier'}
                </button>
            </div>
        </form>
    )
}
