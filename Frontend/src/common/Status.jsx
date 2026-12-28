import { Inbox } from 'lucide-react'
import { errorText } from '../services/api'

export function Empty({ children, action }) {
    return (
        <div className="empty">
            <Inbox size={30} aria-hidden="true" />
            <p>{children}</p>
            {action}
        </div>
    )
}

export function Loading({ cards }) {
    return (
        <div className={cards ? 'card-grid' : 'skeleton-list'} role="status" aria-label="Chargement">
            {[1, 2, 3].map((n) => <span key={n} className={`skeleton ${cards ? 'tall' : ''}`} />)}
        </div>
    )
}

// Message d'erreur, chargement ou liste vide.
export default function Status({ error, data, empty, action, cards }) {
    if (error) return <p className="quiz-message" role="alert">{errorText(error)}</p>
    if (data === undefined) return <Loading cards={cards} />
    if (empty && data?.length === 0) return <Empty action={action}>{empty}</Empty>
    return null
}
