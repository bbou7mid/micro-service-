
import { useState } from 'react'
import {
    GraduationCap,
    BookOpen,
    MessagesSquare,
    Target,
    LoaderCircle,
    LockKeyhole,
    ArrowRight,
    ShieldCheck,
} from 'lucide-react'

import authService from '../services/authService'
import keycloakService from '../services/keycloakService'
import ForgotPassword from './ForgotPassword'
import PasswordInput from './PasswordInput'
import ResetPassword from './ResetPassword'
import './auth.css'

// notice : message à afficher à l'ouverture, par exemple une session expirée.
// resetToken : présent quand la page est ouverte par le lien « mot de passe oublié » de l'e-mail.
export default function AuthPage({ notice, resetToken, onLogin, onLeaveReset }) {
    const [isForgot, setIsForgot] = useState(false)
    const [isRegister, setIsRegister] = useState(false)
    const [fullName, setFullName] = useState('')
    const [email, setEmail] = useState('')
    const [password, setPassword] = useState('')
    const [rememberMe, setRememberMe] = useState(false)
    const [message, setMessage] = useState(notice)
    const [loading, setLoading] = useState(false)

    const changeMode = (register) => {
        setIsRegister(register)
        setMessage('')
        setPassword('')
    }

    const handleSubmit = async (event) => {
        event.preventDefault()
        setMessage('')
        setLoading(true)

        try {
            if (isRegister) {
                await authService.register(
                    fullName.trim(),
                    email.trim(),
                    password
                )

                setIsRegister(false)
                setPassword('')
                setMessage(
                    'Compte créé avec succès ! Vous pouvez vous connecter.'
                )
            } else {
                const data = await authService.login(
                    email.trim(),
                    password
                )

                authService.saveSession(data, rememberMe)

                try {
                    const user = await authService.getCurrentUser()
                    onLogin(user)
                } catch (error) {
                    authService.logout()
                    throw error
                }
            }
        } catch (error) {
            const status = error.response?.status

            if (status === 401) {
                setMessage('Adresse e-mail ou mot de passe incorrect.')
            } else if (status === 403) {
                setMessage('Accès refusé ou compte désactivé.')
            } else if (status === 409) {
                setMessage('Cette adresse e-mail est déjà utilisée.')
            } else if (status === 400) {
                setMessage('Veuillez vérifier les informations saisies.')
            } else {
                setMessage(
                    'Service indisponible. Vérifiez que le backend est démarré.'
                )
            }
        } finally {
            setLoading(false)
        }
    }

    return (
        <main className="auth-page">

            <section className="brand-panel">

                <div className="brand-logo">
          <span className="logo-icon">
            <GraduationCap size={29} />
          </span>

                    <span>
            PeerLearn<span className="logo-dot">.</span>
          </span>
                </div>

                <div className="brand-content">

                    <div className="brand-tag">
                        Tutorat entre étudiants
                    </div>

                    <h1>
                        Apprenez ensemble.
                        <br />
                        <span>Progressez ensemble.</span>
                    </h1>

                    <p>
                        Des cours, des quiz corrigés tout de suite
                        et des étudiants prêts à vous aider.
                    </p>

                    <div className="learning-visual">

                        <div className="floating-card card-one">
              <span className="feature-icon">
                <BookOpen size={25} />
              </span>
                            <div>
                                <strong>Explorez les cours</strong>
                                <small>Ressources et exercices par module</small>
                            </div>
                        </div>

                        <div className="floating-card card-two">
              <span className="feature-icon">
                <Target size={25} />
              </span>
                            <div>
                                <strong>Testez vos connaissances</strong>
                                <small>Quiz chronométrés, score immédiat</small>
                            </div>
                        </div>

                        <div className="floating-card card-three">
              <span className="feature-icon">
                <MessagesSquare size={25} />
              </span>
                            <div>
                                <strong>Posez vos questions</strong>
                                <small>Forum, chat et tuteurs</small>
                            </div>
                        </div>

                    </div>
                </div>

                <footer className="brand-footer">
                    © 2026 PeerLearn, projet ESPRIT
                </footer>

            </section>

            <section className="form-panel">

                <div className="auth-container">

                    {resetToken ? (
                        <ResetPassword
                            key={resetToken}
                            token={resetToken}
                            onDone={() => {
                                setIsForgot(false)
                                setMessage('Mot de passe changé. Vous pouvez vous connecter.')
                                onLeaveReset()
                            }}
                            onNewLink={() => { setIsForgot(true); onLeaveReset() }}
                            onBack={() => { setIsForgot(false); onLeaveReset() }}
                        />
                    ) : isForgot ? (
                        <ForgotPassword initialEmail={email} onBack={() => setIsForgot(false)} />
                    ) : (
                        <>
                            <h2>
                                {isRegister ? 'Créer un compte' : 'Bienvenue !'}
                            </h2>

                            <p className="subtitle">
                                {isRegister
                                    ? 'Rejoignez la communauté PeerLearn.'
                                    : 'Connectez-vous pour continuer votre apprentissage.'}
                            </p>

                            <div className="auth-tabs">

                                <button
                                    type="button"
                                    className={!isRegister ? 'active' : ''}
                                    onClick={() => changeMode(false)}
                                    disabled={loading}
                                >
                                    Connexion
                                </button>

                                <button
                                    type="button"
                                    className={isRegister ? 'active' : ''}
                                    onClick={() => changeMode(true)}
                                    disabled={loading}
                                >
                                    Inscription
                                </button>

                            </div>

                            <form onSubmit={handleSubmit}>

                                {isRegister && (
                                    <div className="form-group">
                                        <label htmlFor="name">Nom complet</label>
                                        <input
                                            id="name"
                                            type="text"
                                            placeholder="Votre nom complet"
                                            value={fullName}
                                            onChange={(e) => setFullName(e.target.value)}
                                            maxLength={120}
                                            autoComplete="name"
                                            required
                                        />
                                    </div>
                                )}

                                <div className="form-group">

                                    <label htmlFor="email">Adresse e-mail</label>

                                    <input
                                        id="email"
                                        type="email"
                                        placeholder="exemple@email.com"
                                        value={email}
                                        onChange={(e) => setEmail(e.target.value)}
                                        maxLength={180}
                                        autoComplete="email"
                                        required
                                    />

                                </div>

                                <div className="form-group">

                                    <label htmlFor="password">Mot de passe</label>

                                    <PasswordInput
                                        key={isRegister ? 'register' : 'login'}
                                        id="password"
                                        placeholder="Votre mot de passe"
                                        value={password}
                                        onChange={(e) => setPassword(e.target.value)}
                                        minLength={isRegister ? 6 : undefined}
                                        autoComplete={isRegister ? 'new-password' : 'current-password'}
                                    />
                                </div>

                                {!isRegister && (
                                    <div className="form-options">

                                        <label className="remember">
                                            <input
                                                type="checkbox"
                                                checked={rememberMe}
                                                onChange={(e) => setRememberMe(e.target.checked)}
                                            />
                                            Se souvenir de moi
                                        </label>

                                        <button
                                            type="button"
                                            className="forgot-password"
                                            onClick={() => { setMessage(''); setIsForgot(true) }}
                                        >
                                            Mot de passe oublié ?
                                        </button>

                                    </div>
                                )}

                                <button
                                    type="submit"
                                    className="submit-button"
                                    disabled={loading}
                                >
                                    {isRegister ? "S'inscrire" : 'Se connecter'}
                                    {loading
                                        ? <LoaderCircle className="spin" size={20} />
                                        : <ArrowRight className="move" size={20} />}
                                </button>

                                {!isRegister && (
                                    <button
                                        type="button"
                                        className="keycloak-button"
                                        disabled={loading}
                                        onClick={() => keycloakService.login()}
                                    >
                                        <ShieldCheck size={18} />
                                        Se connecter avec Keycloak
                                    </button>
                                )}

                                {message && (
                                    <p className="form-message" role="status">
                                        {message}
                                    </p>
                                )}

                            </form>

                            <div className="switch-mode">

                                {isRegister
                                    ? 'Vous avez déjà un compte ?'
                                    : 'Vous êtes nouveau sur PeerLearn ?'}

                                <button
                                    type="button"
                                    disabled={loading}
                                    onClick={() => changeMode(!isRegister)}
                                >
                                    {isRegister ? 'Se connecter' : 'Créer un compte'}
                                </button>

                            </div>

                        </>
                    )}

                    <div className="security-note">
                        <LockKeyhole size={14} />
                        {' '} Votre sécurité est notre priorité.
                    </div>

                </div>

            </section>

        </main>
    )
}
