import { useState } from 'react'
import { Eye, EyeOff } from 'lucide-react'

// Champ mot de passe avec le bouton « œil ».
export default function PasswordInput(props) {
    const [visible, setVisible] = useState(false)

    return (
        <div className="password-field">
            <input type={visible ? 'text' : 'password'} maxLength={100} required {...props} />
            <button
                type="button"
                className="password-toggle"
                aria-label={visible ? 'Masquer le mot de passe' : 'Afficher le mot de passe'}
                onClick={() => setVisible(!visible)}
            >
                {visible ? <EyeOff size={20} /> : <Eye size={20} />}
            </button>
        </div>
    )
}
