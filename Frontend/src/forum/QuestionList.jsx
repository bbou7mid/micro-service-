import { useEffect, useState } from 'react'
import { MessageCircle, Plus } from 'lucide-react'
import forumService, { errorMessage } from '../services/forumService'
import Avatar from '../common/Avatar'
import Pager from '../common/Pager'
import { Empty, Loading } from '../common/Status'
import useNames from '../common/useNames'
import { date } from './format'

export default function QuestionList({ account, courses, onOpen, onAsk }) {
    const [courseId, setCourseId] = useState('')
    const [page, setPage] = useState(0)
    const [result, setResult] = useState(null)
    const [message, setMessage] = useState('')

    useEffect(() => {
        let active = true
        forumService.list(courseId, page).then((data) => {
            if (!active) return
            setResult(data)
            setMessage('')
        }).catch((error) => {
            if (!active) return
            setResult({ content: [], totalPages: 0 })
            setMessage(errorMessage(error))
        })
        return () => { active = false }
    }, [courseId, page])

    const nameOf = useNames(result?.content.map((q) => q.authorId) ?? [], account)
    const courseTitle = (id) => courses.find((c) => c.id === id)?.title ?? `Cours n° ${id}`

    return (
        <section>
            <div className="quiz-title-row">
                <h1>Forum</h1>
                <select
                    aria-label="Filtrer par cours"
                    value={courseId}
                    onChange={(e) => { setCourseId(e.target.value); setPage(0) }}
                >
                    <option value="">Tous les cours</option>
                    {courses.map((c) => <option key={c.id} value={c.id}>{c.title}</option>)}
                </select>
                {account.role !== 'ADMIN' && (
                    <button type="button" className="quiz-button" onClick={onAsk}>
                        <Plus size={18} /> Poser une question
                    </button>
                )}
            </div>

            {message && <p className="quiz-message" role="alert">{message}</p>}
            {!result && <Loading />}
            {result?.content.length === 0 && !message && (
                <Empty>Aucune question pour le moment.</Empty>
            )}

            <ul className="quiz-list">
                {result?.content.map((q) => (
                    <li key={q.id}>
                        <button type="button" className="quiz-row row-link" onClick={() => onOpen(q.id)}>
                            <Avatar name={nameOf(q.authorId)} />
                            <span className="quiz-row-text">
                                <strong>{q.title}</strong>
                                <span className="quiz-meta">
                                    <span>{courseTitle(q.courseId)}</span>
                                    <span>{nameOf(q.authorId)}</span>
                                    <span>{date(q.createdAt)}</span>
                                </span>
                            </span>
                            <span className={`answer-count ${q.answerCount ? '' : 'none'}`}>
                                <MessageCircle size={16} /> {q.answerCount} réponse{q.answerCount > 1 && 's'}
                            </span>
                        </button>
                    </li>
                ))}
            </ul>

            <Pager page={page} totalPages={result?.totalPages} onPage={setPage} />
        </section>
    )
}
