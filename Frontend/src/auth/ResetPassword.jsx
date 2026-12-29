import { useState } from 'react'
import { ArrowLeft, Check, LoaderCircle, MailCheck } from 'lucide-react'

import authService from '../services/authService'
import { errorText } from '../services/api'
import PasswordInput from './PasswordInput'

// Étape 2 : écrire le code reçu par e-mail et le nouveau mot de passe.
export default function ResetPassword({ email, onDone, onNewCode, onBack }) {
    const [code, setCode] = useState('')
    const [password, setPassword] = useState('')
    const [error, setError] = useState('')
    const [loading, setLoading] = useState(false)

    const submit = async (event) => {
        event.preventDefault()
        if (code.replace(/\D/g, '').length !== 8) {
            setError('Le code a 8 chiffres.')
            return
        }
        setError('')
        setLoading(true)
        try {
            await authService.resetPassword(email, code, password)
            onDone()
        } catch (e) {
            setError(errorText(e, {
                400: "Ce code n'est pas bon ou n'est plus valable. Vérifiez le dernier e-mail reçu, ou demandez un nouveau code.",
            }))
            setLoading(false)
        }
    }

    return (
        <>
            <span className="auth-icon"><MailCheck size={28} /></span>
            <h2>Vérifiez vos e-mails</h2>
            <p className="subtitle">
                Si un compte existe avec l'adresse <strong>{email}</strong>, il vient de recevoir un code à 8 chiffres,
                valable 15 minutes. Vous pouvez le lire sur votre téléphone et l'écrire ici.
            </p>
            <form onSubmit={submit}>
                <div className="form-group">
                    <label htmlFor="reset-code">Code reçu par e-mail</label>
                    <input
                        id="reset-code"
                        className="code-input"
                        type="text"
                        inputMode="numeric"
                        autoComplete="one-time-code"
                        placeholder="1234 5678"
                        value={code}
                        onChange={(e) => setCode(e.target.value)}
                        maxLength={12}
                        autoFocus
                        required
                    />
                </div>
                <div className="form-group">
                    <label htmlFor="new-password">Nouveau mot de passe (6 caractères minimum)</label>
                    <PasswordInput
                        id="new-password"
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        minLength={6}
                        autoComplete="new-password"
                    />
                </div>
                {error && <p className="form-message above" role="alert">{error}</p>}
                <button type="submit" className="submit-button" disabled={loading}>
                    Changer le mot de passe
                    {loading ? <LoaderCircle className="spin" size={20} /> : <Check size={20} />}
                </button>
            </form>
            <p className="subtitle code-help">
                Rien reçu ? Regardez dans les courriers indésirables. Après une minute, vous pouvez{' '}
                <button type="button" onClick={onNewCode}>demander un nouveau code</button>.
            </p>
            <button type="button" className="back-link" onClick={onBack}>
                <ArrowLeft size={16} /> Retour à la connexion
            </button>
        </>
    )
}
