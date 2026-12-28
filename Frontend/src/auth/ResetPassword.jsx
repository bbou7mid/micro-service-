import { useState } from 'react'
import { ArrowLeft, Check, LoaderCircle } from 'lucide-react'

import authService from '../services/authService'
import { errorText } from '../services/api'
import PasswordInput from './PasswordInput'

// Étape 2 : page ouverte par le lien de l'e-mail.
export default function ResetPassword({ token, onDone, onNewLink, onBack }) {
    const [password, setPassword] = useState('')
    const [confirmation, setConfirmation] = useState('')
    const [error, setError] = useState('')
    const [expired, setExpired] = useState(false)
    const [loading, setLoading] = useState(false)

    const submit = async (event) => {
        event.preventDefault()
        if (password !== confirmation) {
            setError('Les deux mots de passe sont différents.')
            return
        }
        setError('')
        setLoading(true)
        try {
            await authService.resetPassword(token, password)
            onDone()
        } catch (e) {
            setExpired(e.response?.status === 400)
            setError(errorText(e, { 400: "Ce lien n'est plus valable : il a expiré ou a déjà servi." }))
            setLoading(false)
        }
    }

    return (
        <>
            <h2>Nouveau mot de passe</h2>
            <p className="subtitle">Choisissez un mot de passe d'au moins 6 caractères.</p>
            <form onSubmit={submit}>
                <div className="form-group">
                    <label htmlFor="new-password">Nouveau mot de passe</label>
                    <PasswordInput
                        id="new-password"
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        minLength={6}
                        autoComplete="new-password"
                        autoFocus
                    />
                </div>
                <div className="form-group">
                    <label htmlFor="confirm-password">Écrivez-le une deuxième fois</label>
                    <PasswordInput
                        id="confirm-password"
                        value={confirmation}
                        onChange={(e) => setConfirmation(e.target.value)}
                        minLength={6}
                        autoComplete="new-password"
                    />
                </div>
                {error && <p className="form-message above" role="alert">{error}</p>}
                {expired
                    ? <button type="button" className="submit-button" onClick={onNewLink}>Demander un nouveau lien</button>
                    : (
                        <button type="submit" className="submit-button" disabled={loading}>
                            Enregistrer
                            {loading ? <LoaderCircle className="spin" size={20} /> : <Check size={20} />}
                        </button>
                    )}
            </form>
            <button type="button" className="back-link" onClick={onBack}>
                <ArrowLeft size={16} /> Retour à la connexion
            </button>
        </>
    )
}
