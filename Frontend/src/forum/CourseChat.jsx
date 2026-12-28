import { useEffect, useRef, useState } from 'react'
import { Send } from 'lucide-react'
import forumService, { errorMessage } from '../services/forumService'
import Avatar from '../common/Avatar'
import useNames from '../common/useNames'
import { date } from './format'

export default function CourseChat({ account, courses }) {
    const [selected, setSelected] = useState('')
    const courseId = selected || courses[0]?.id

    return (
        <section>
            <div className="quiz-title-row">
                <h1>Chat du cours</h1>
                <select aria-label="Choisir un cours" value={courseId ?? ''} onChange={(e) => setSelected(e.target.value)}>
                    {courses.map((c) => <option key={c.id} value={c.id}>{c.title}</option>)}
                </select>
            </div>
            {courseId
                ? <Room key={courseId} courseId={courseId} account={account} />
                : <p className="quiz-muted">Aucun cours pour le moment.</p>}
        </section>
    )
}

function Room({ courseId, account }) {
    const [messages, setMessages] = useState([])
    const [connected, setConnected] = useState(false)
    const [text, setText] = useState('')
    const [error, setError] = useState('')
    const chat = useRef(null)
    const list = useRef(null)

    useEffect(() => {
        let active = true
        // l'historique et le direct peuvent contenir le même message
        const add = (received) => setMessages((old) => {
            const all = new Map([...old, ...received].map((m) => [m.id, m]))
            return [...all.values()].sort((a, b) => a.sentAt.localeCompare(b.sentAt))
        })
        const room = forumService.openChat(
            courseId,
            (m) => active && add([m]),
            (ok) => {
                if (!active) return
                setConnected(ok)
                // relit l'historique à chaque connexion : rien n'est perdu après une coupure
                if (ok) {
                    forumService.messages(courseId)
                        .then((history) => { if (active) { add(history); setError('') } })
                        .catch((e) => active && setError(errorMessage(e)))
                }
            },
        )
        chat.current = room
        return () => { active = false; room.close() }
    }, [courseId])

    useEffect(() => {
        list.current?.scrollTo(0, list.current.scrollHeight)
    }, [messages])

    const nameOf = useNames(messages.map((m) => m.senderId), account)

    const send = (event) => {
        event.preventDefault()
        chat.current.send(text.trim())
        setText('')
    }

    return (
        <>
            {error && <p className="quiz-message" role="alert">{error}</p>}
            <p className={`chat-state ${connected ? 'on' : ''}`} role="status">{connected ? 'Connecté' : 'Connexion au chat...'}</p>
            <ul className="forum-chat" ref={list} aria-live="polite">
                {messages.length === 0 && connected && <li className="quiz-muted">Aucun message. Écrivez le premier.</li>}
                {messages.map((m) => (
                    <li key={m.id} className={m.senderId === account.id ? 'forum-bubble mine' : 'forum-bubble'}>
                        <Avatar name={nameOf(m.senderId)} size={32} />
                        <div>
                            <small>{m.senderId === account.id ? 'Vous' : nameOf(m.senderId)} · {date(m.sentAt)}</small>
                            <p>{m.content}</p>
                        </div>
                    </li>
                ))}
            </ul>
            <form className="forum-send" onSubmit={send}>
                <input aria-label="Votre message" placeholder="Votre message" maxLength={1000} value={text} onChange={(e) => setText(e.target.value)} />
                <button type="submit" className="quiz-button" disabled={!connected || !text.trim()}>
                    <Send size={16} /> Envoyer
                </button>
            </form>
        </>
    )
}
