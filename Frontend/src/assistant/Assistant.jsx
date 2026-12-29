import { useEffect, useRef, useState } from 'react'
import { RotateCcw, Send, Sparkles, X } from 'lucide-react'
import assistantService, { errorMessage } from '../services/assistantService'
import RichText from './RichText'

const IDEAS = {
    STUDENT: ["J'ai raté un quiz, que faire ?", 'Quel cours dois-je revoir ?', 'Trouve-moi un tuteur en Java', 'Quel quiz puis-je passer maintenant ?', 'Que dit le forum sur Docker ?'],
    ADMIN: ['Donne-moi la liste des comptes', 'Combien y a-t-il d\'enseignants ?', 'Quels cours parlent de bases de données ?', 'Quels tuteurs aident en Java ?'],
    other: ['Quels cours parlent de bases de données ?', 'Quelles questions du forum concernent Java ?', 'Quels tuteurs aident en Java ?', 'Quels quiz existent sur Docker ?', 'Quelles ressources pour apprendre SQL ?'],
}

// Bouton présent sur toutes les pages : la conversation reste ouverte quand on change de page.
export default function Assistant({ account }) {
    const [open, setOpen] = useState(false)
    const [messages, setMessages] = useState([])
    const [text, setText] = useState('')
    const [busy, setBusy] = useState(false)
    const [error, setError] = useState('')
    const list = useRef(null)
    const input = useRef(null)
    const button = useRef(null)

    useEffect(() => { if (open) input.current?.focus() }, [open])
    useEffect(() => { list.current?.scrollTo(0, list.current.scrollHeight) }, [messages, busy, open])

    // les questions déjà posées ne sont plus proposées
    const ideas = (IDEAS[account.role] ?? IDEAS.other).filter((idea) => !messages.some((m) => m.content === idea))

    const restart = () => { setMessages([]); setText(''); setError(''); input.current?.focus() }

    const close = () => { setOpen(false); button.current?.focus() }

    const ask = async (question) => {
        if (busy || !question) return
        const next = [...messages, { role: 'user', content: question }]
        setMessages(next)
        setText('')
        setError('')
        setBusy(true)
        input.current?.focus()
        try {
            const { answer, ...details } = await assistantService.ask(next)
            setMessages([...next, { role: 'assistant', content: answer, ...details }])
        } catch (e) {
            // la question revient dans le champ : rien à retaper
            setMessages(messages)
            setText(question)
            setError(errorMessage(e))
        } finally {
            setBusy(false)
        }
    }

    // sur téléphone la fenêtre cache la page : on la ferme pour montrer le lien ouvert
    const followLink = () => { if (window.matchMedia('(max-width: 900px)').matches) setOpen(false) }

    return (
        <>
            <button
                ref={button} type="button" className="ai-button" aria-expanded={open} aria-controls="assistant"
                onClick={() => (open ? close() : setOpen(true))}
            >
                <Sparkles size={20} /> <span>Assistant</span>
            </button>

            {open && (
                <section
                    id="assistant" className="ai-panel" role="dialog" aria-label="Assistant PeerLearn"
                    onKeyDown={(e) => e.key === 'Escape' && close()}
                >
                    <header>
                        <Sparkles size={20} />
                        <div><strong>Assistant PeerLearn</strong><small>IA : elle peut se tromper. N'écrivez rien de personnel.</small></div>
                        {messages.length > 0 && (
                            <button type="button" className="icon-button" aria-label="Nouvelle conversation" title="Nouvelle conversation" disabled={busy} onClick={restart}><RotateCcw size={18} /></button>
                        )}
                        <button type="button" className="icon-button" aria-label="Fermer l'assistant" onClick={close}><X size={20} /></button>
                    </header>

                    <ul ref={list} aria-live="polite">
                        {messages.length === 0 && (
                            <li className="ai-welcome">
                                <p>Bonjour ! Je peux regarder vos quiz, les cours, les tuteurs et le forum pour vous aider.</p>
                                {ideas.slice(0, 3).map((idea) => (
                                    <button key={idea} type="button" disabled={busy} onClick={() => ask(idea)}>{idea}</button>
                                ))}
                            </li>
                        )}
                        {messages.map((m, i) => (
                            <li key={i} className={`ai-message ${m.role}`}>
                                {m.ai === false && <small className="ai-off">Réponse sans IA. {m.reason}</small>}
                                <p>{m.role === 'user' ? m.content : <RichText text={m.content} onLink={followLink} />}</p>
                                {m.services?.length > 0 && (
                                    <small className="ai-sources">Consulté : {m.services.map((s) => <span key={s}>{s}</span>)}</small>
                                )}
                            </li>
                        ))}
                        {busy && <li className="ai-message assistant ai-wait" role="status">Je consulte PeerLearn<i /><i /><i /></li>}
                    </ul>

                    {error && <p className="quiz-message" role="alert">{error}</p>}
                    {messages.length > 0 && !busy && ideas.length > 0 && (
                        <div className="ai-ideas" aria-label="Autres questions">
                            {ideas.slice(0, 2).map((idea) => <button key={idea} type="button" onClick={() => ask(idea)}>{idea}</button>)}
                        </div>
                    )}
                    <form onSubmit={(e) => { e.preventDefault(); ask(text.trim()) }}>
                        <input
                            ref={input} aria-label="Votre question" placeholder={messages.length > 0 ? 'Posez une autre question' : 'Votre question'} maxLength={1000}
                            value={text} onChange={(e) => setText(e.target.value)}
                        />
                        <button type="submit" className="quiz-button" aria-label="Envoyer" disabled={busy || !text.trim()}><Send size={16} /></button>
                    </form>
                </section>
            )}
        </>
    )
}
