import { useEffect, useRef } from 'react'
import { Bell as BellIcon, BookOpen, CalendarCheck, MessageCircleQuestion, Star, Target, UserPlus, X } from 'lucide-react'

const ICONS = {
    AccountRegistered: UserPlus, CourseCreated: BookOpen, QuizSubmitted: Target,
    SessionCompleted: CalendarCheck, SessionRated: Star, PostCreated: MessageCircleQuestion,
}

function ago(date) {
    const minutes = Math.floor((Date.now() - new Date(date)) / 60_000)
    if (minutes < 1) return "À l'instant"
    if (minutes < 60) return `Il y a ${minutes} min`
    if (minutes < 24 * 60) return `Il y a ${Math.floor(minutes / 60)} h`
    return new Date(date).toLocaleDateString('fr-FR', { day: 'numeric', month: 'long' })
}

export function Bell({ unread, open, toggle }) {
    const label = unread ? `Notifications : ${unread} non lue${unread > 1 ? 's' : ''}` : 'Notifications'
    return (
        <button type="button" className="icon-button bell" aria-label={label} title={label} aria-expanded={open} onClick={toggle}>
            <BellIcon size={18} />
            {unread > 0 && <span className="bell-count" aria-hidden="true">{unread > 9 ? '9+' : unread}</span>}
        </button>
    )
}

export function NotificationPanel({ items, unread, failed, close, read, readAll }) {
    const closeButton = useRef(null)

    useEffect(() => { closeButton.current?.focus() }, [])

    return (
        <>
            <div className="bell-shade" onClick={close} />
            <section className="bell-panel" role="dialog" aria-label="Notifications" onKeyDown={(e) => e.key === 'Escape' && close()}>
                <header>
                    <h2>Notifications</h2>
                    {unread > 0 && <button type="button" className="bell-all" onClick={readAll}>Tout marquer comme lu</button>}
                    <button ref={closeButton} type="button" className="icon-button" aria-label="Fermer les notifications" onClick={close}><X size={18} /></button>
                </header>
                {failed && <p className="bell-empty" role="alert">Les notifications ne sont pas disponibles pour le moment.</p>}
                {!failed && items.length === 0 && <p className="bell-empty">Rien de nouveau. Vos résultats, vos séances et les nouveaux cours apparaîtront ici.</p>}
                <ul>
                    {items.map((n) => {
                        const Icon = ICONS[n.type] ?? BellIcon
                        return (
                            <li key={n.id}>
                                <a href={n.link} className={n.read ? '' : 'unread'} onClick={() => { if (!n.read) read(n.id); close() }}>
                                    <span className="row-icon"><Icon size={18} /></span>
                                    <span className="bell-text">
                                        <strong>{n.title}{!n.read && <span className="sr-only"> (non lue)</span>}</strong>
                                        <span>{n.text}</span>
                                        <small>{ago(n.createdAt)}</small>
                                    </span>
                                </a>
                            </li>
                        )
                    })}
                </ul>
            </section>
        </>
    )
}
