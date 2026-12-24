import { useState } from 'react'
import { Trash2 } from 'lucide-react'

export default function ConfirmButton({ label = 'Supprimer', question, onConfirm }) {
    const [asking, setAsking] = useState(false)

    if (!asking) {
        return (
            <button type="button" className="quiz-button light danger" onClick={() => setAsking(true)}>
                <Trash2 size={16} /> {label}
            </button>
        )
    }
    return (
        <span className="quiz-actions">
            <span>{question}</span>
            <button type="button" className="quiz-button danger-full" onClick={() => { setAsking(false); onConfirm() }}>
                Oui
            </button>
            <button type="button" className="quiz-button light" onClick={() => setAsking(false)}>Non</button>
        </span>
    )
}
