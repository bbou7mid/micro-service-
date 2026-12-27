import { useEffect, useState } from 'react'
import { ArrowLeft, Check, ThumbsUp, Trash2 } from 'lucide-react'
import forumService, { errorMessage } from '../services/forumService'
import { author, date } from './format'

export default function QuestionPage({ id, account, courses, onBack }) {
    const [data, setData] = useState(null)
    const [reply, setReply] = useState('')
    const [confirm, setConfirm] = useState(false)
    const [busy, setBusy] = useState(false)
    const [message, setMessage] = useState('')

    useEffect(() => {
        let active = true
        forumService.get(id)
            .then((d) => active && setData(d))
            .catch((error) => active && setMessage(errorMessage(error)))
        return () => { active = false }
    }, [id])

    const run = async (action) => {
        setBusy(true)
        setMessage('')
        try {
            await action()
            setData(await forumService.get(id))
            return true
        } catch (error) {
            setMessage(errorMessage(error))
            return false
        } finally {
            setBusy(false)
        }
    }

    const sendReply = async (event) => {
        event.preventDefault()
        if (await run(() => forumService.answer(id, reply))) setReply('')
    }

    const remove = async () => {
        setBusy(true)
        try {
            await forumService.remove(id)
            onBack()
        } catch (error) {
            setMessage(errorMessage(error))
            setConfirm(false)
            setBusy(false)
        }
    }

    const question = data?.question
    const isAuthor = question?.authorId === account.id
    const canModerate = account.role === 'TEACHER' || account.role === 'ADMIN'

    return (
        <section>
            <button type="button" className="forum-back" onClick={onBack}>
                <ArrowLeft size={16} /> Toutes les questions
            </button>

            {message && <p className="quiz-message" role="alert">{message}</p>}
            {!data && !message && <p className="quiz-muted">Chargement...</p>}

            {question && (
                <>
                    <div className="quiz-title-row">
                        <h1>{question.title}</h1>
                        {canModerate && !confirm && (
                            <button type="button" className="quiz-button light danger" onClick={() => setConfirm(true)}>
                                <Trash2 size={16} /> Supprimer
                            </button>
                        )}
                        {confirm && (
                            <div className="quiz-actions">
                                <span>Supprimer la question et ses réponses ?</span>
                                <button type="button" className="quiz-button danger-full" disabled={busy} onClick={remove}>
                                    Oui, supprimer
                                </button>
                                <button type="button" className="quiz-button light" onClick={() => setConfirm(false)}>
                                    Annuler
                                </button>
                            </div>
                        )}
                    </div>
                    <p className="quiz-meta">
                        <span>{courses.find((c) => c.id === question.courseId)?.title ?? `Cours n° ${question.courseId}`}</span>
                        <span>{author(question.authorId, account)}</span>
                        <span>{date(question.createdAt)}</span>
                    </p>
                    <p className="forum-text">{question.content}</p>

                    <h2 className="forum-subtitle">
                        {data.answers.length} réponse{data.answers.length > 1 && 's'}
                    </h2>
                    <ul className="quiz-list">
                        {data.answers.map((a) => (
                            <li key={a.id} className="quiz-row">
                                <div className="quiz-row-text">
                                    {a.accepted && (
                                        <span className="forum-accepted"><Check size={16} /> Réponse acceptée</span>
                                    )}
                                    <p className="forum-text">{a.content}</p>
                                    <p className="quiz-meta">
                                        <span>{author(a.authorId, account)}</span>
                                        <span>{date(a.createdAt)}</span>
                                    </p>
                                </div>
                                <div className="quiz-actions">
                                    {isAuthor && !a.accepted && (
                                        <button type="button" className="quiz-button light" disabled={busy} onClick={() => run(() => forumService.accept(a.id))}>
                                            <Check size={16} /> Accepter
                                        </button>
                                    )}
                                    <button
                                        type="button"
                                        className="quiz-button light"
                                        aria-label={`Voter pour cette réponse, ${a.votes} vote${a.votes > 1 ? 's' : ''}`}
                                        title={a.authorId === account.id ? 'Vous ne pouvez pas voter pour votre réponse' : undefined}
                                        disabled={busy || a.authorId === account.id}
                                        onClick={() => run(() => forumService.vote(a.id))}
                                    >
                                        <ThumbsUp size={16} /> {a.votes}
                                    </button>
                                </div>
                            </li>
                        ))}
                    </ul>

                    <form className="forum-reply" onSubmit={sendReply}>
                        <label>
                            Votre réponse
                            <textarea required maxLength={5000} rows={4} value={reply} onChange={(e) => setReply(e.target.value)} />
                        </label>
                        <button type="submit" className="quiz-button" disabled={busy || !reply.trim()}>Répondre</button>
                    </form>
                </>
            )}
        </section>
    )
}
