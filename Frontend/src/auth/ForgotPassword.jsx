import { useState } from 'react'
import { ArrowLeft, LoaderCircle, MailCheck, Send } from 'lucide-react'

import authService from '../services/authService'
import { errorText } from '../services/api'

// Étape 1 : demander le lien par e-mail.
export default function ForgotPassword({ initialEmail, onBack }) {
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

    const back = (
        <button type="button" className="back-link" onClick={onBack}>
            <ArrowLeft size={16} /> Retour à la connexion
        </button>
    )

    if (sent) {
        return (
            <div role="status">
                <span className="auth-icon"><MailCheck size={28} /></span>
                <h2>Vérifiez vos e-mails</h2>
                <p className="subtitle">
                    Si un compte existe avec l'adresse <strong>{email.trim()}</strong>, un lien vient
                    d'être envoyé. Il est valable 15 minutes.
                </p>
                <p className="subtitle">
                    Rien reçu ? Regardez dans les courriers indésirables, ou refaites une demande dans une minute.
                </p>
                {back}
            </div>
        )
    }

    return (
        <>
            <h2>Mot de passe oublié ?</h2>
            <p className="subtitle">
                Écrivez l'adresse e-mail de votre compte. Vous recevrez un lien pour choisir un nouveau mot de passe.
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
                    Envoyer le lien
                    {loading ? <LoaderCircle className="spin" size={20} /> : <Send size={18} />}
                </button>
                {error && <p className="form-message" role="alert">{error}</p>}
            </form>
            {back}
        </>
    )
}
