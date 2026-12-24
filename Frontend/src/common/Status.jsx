import { errorText } from '../services/api'

// Message d'erreur, chargement ou liste vide.
export default function Status({ error, data, empty }) {
    if (error) return <p className="quiz-message" role="alert">{errorText(error)}</p>
    if (data === undefined) return <p className="quiz-muted">Chargement...</p>
    if (empty && data?.length === 0) return <p className="quiz-muted">{empty}</p>
    return null
}
