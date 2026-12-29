import { useState } from 'react'
import { ArrowLeft, LoaderCircle, Send } from 'lucide-react'

import authService from '../services/authService'
import { errorText } from '../services/api'
import ResetPassword from './ResetPassword'

// Étape 1 : demander le code par e-mail.
export default function ForgotPassword({ initialEmail, onDone, onBack }) {
    const [email, setEmail] = useState(initialEmail)
    const [sent, setSent] = useState(false)
    const [error, setError] = useState('')
    const [loading, setLoading] = useState(false)

    const submit = async (event) => {
        event.preventDefault()
        setError('')
        setLoading(true)
        try {
            await authService.forgotPassword(email.trim())
            setSent(true)
        } catch (e) {
            setError(errorText(e, { 400: 'Vérifiez votre adresse e-mail.' }))
        } finally {
            setLoading(false)
        }
    }

    if (sent) {
        return <ResetPassword email={email.trim()} onDone={onDone} onNewCode={() => setSent(false)} onBack={onBack} />
    }

    return (
        <>
            <h2>Mot de passe oublié ?</h2>
            <p className="subtitle">
                Écrivez l'adresse e-mail de votre compte. Vous recevrez un code pour choisir un nouveau mot de passe.
            </p>
            <form onSubmit={submit}>
                <div className="form-group">
                    <label htmlFor="forgot-email">Adresse e-mail</label>
                    <input
                        id="forgot-email"
                        type="email"
                        placeholder="exemple@email.com"
                        value={email}
                        onChange={(e) => setEmail(e.target.value)}
                        maxLength={180}
                        autoComplete="email"
                        autoFocus
                        required
                    />
                </div>
                <button type="submit" className="submit-button" disabled={loading}>
                    Envoyer le code
                    {loading ? <LoaderCircle className="spin" size={20} /> : <Send size={18} />}
                </button>
                {error && <p className="form-message" role="alert">{error}</p>}
            </form>
            <button type="button" className="back-link" onClick={onBack}>
                <ArrowLeft size={16} /> Retour à la connexion
            </button>
        </>
    )
}
