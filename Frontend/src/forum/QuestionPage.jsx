import { useEffect, useState } from 'react'
import { ArrowLeft, Check, Send, ThumbsUp } from 'lucide-react'
import forumService, { errorMessage } from '../services/forumService'
import Avatar from '../common/Avatar'
import ConfirmButton from '../common/ConfirmButton'
import { Loading } from '../common/Status'
import toast from '../common/toast'
import useNames from '../common/useNames'
import { date } from './format'

export default function QuestionPage({ id, account, courses, onBack }) {
    const [data, setData] = useState(null)
    const [reply, setReply] = useState('')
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
        if (await run(() => forumService.answer(id, reply))) {
            setReply('')
            toast('Réponse publiée')
        }
    }

    const remove = async () => {
        setBusy(true)
        try {
            await forumService.remove(id)
            toast('Question supprimée')
            onBack()
        } catch (error) {
            setMessage(errorMessage(error))
            setBusy(false)
        }
    }

    const question = data?.question
    const nameOf = useNames(data ? [question.authorId, ...data.answers.map((a) => a.authorId)] : [], account)
    const isAuthor = question?.authorId === account.id
    const canModerate = account.role === 'TEACHER' || account.role === 'ADMIN'

    return (
        <section>
            <button type="button" className="space-back" onClick={onBack}>
                <ArrowLeft size={16} /> Toutes les questions
            </button>

            {message && <p className="quiz-message" role="alert">{message}</p>}
            {!data && !message && <Loading />}

            {question && (
                <>
                    <article className="panel rise">
                        <div className="quiz-title-row">
                            <h1>{question.title}</h1>
                            {canModerate && (
                                <ConfirmButton question="Supprimer cette question ?" detail="Ses réponses seront aussi supprimées." disabled={busy} onConfirm={remove} />
                            )}
                        </div>
                        <p className="quiz-meta">
                            <span className="by"><Avatar name={nameOf(question.authorId)} size={24} /> {nameOf(question.authorId)}</span>
                            <span>{courses.find((c) => c.id === question.courseId)?.title ?? `Cours n° ${question.courseId}`}</span>
                            <span>{date(question.createdAt)}</span>
                        </p>
                        <p className="space-text">{question.content}</p>
                    </article>

                    <h2 className="space-title">
                        {data.answers.length} réponse{data.answers.length > 1 && 's'}
                    </h2>
                    <ul className="quiz-list">
                        {data.answers.map((a) => (
                            <li key={a.id} className={`quiz-row ${a.accepted ? 'accepted' : ''}`}>
                                <div className="quiz-row-text">
                                    {a.accepted && (
                                        <span className="forum-accepted"><Check size={16} /> Réponse acceptée</span>
                                    )}
                                    <p className="space-text">{a.content}</p>
                                    <p className="quiz-meta">
                                        <span className="by"><Avatar name={nameOf(a.authorId)} size={24} /> {nameOf(a.authorId)}</span>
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

                    <form className="forum-reply panel" onSubmit={sendReply}>
                        <label>
                            Votre réponse
                            <textarea required maxLength={5000} rows={4} value={reply} onChange={(e) => setReply(e.target.value)} />
                        </label>
                        <button type="submit" className="quiz-button" disabled={busy || !reply.trim()}><Send size={16} /> Répondre</button>
                    </form>
                </>
            )}
        </section>
    )
}
