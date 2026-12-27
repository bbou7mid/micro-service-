
import { useEffect, useState } from 'react'
import {
    GraduationCap,
    BookOpen,
    CalendarClock,
    ChartColumn,
    MessagesSquare,
    Target,
    Users,
    Eye,
    EyeOff,
    LockKeyhole,
    ArrowRight,
    LogOut,
    ShieldCheck,
} from 'lucide-react'

import authService from './services/authService'
import keycloakService from './services/keycloakService'
import CourseSpace from './courses/CourseSpace'
import QuizSpace from './quiz/QuizSpace'
import TutoringSpace from './tutoring/TutoringSpace'
import ProfileSpace from './profiles/ProfileSpace'
import ForumSpace from './forum/ForumSpace'
import AnalyticsSpace from './analytics/AnalyticsSpace'
import AccountSpace from './accounts/AccountSpace'
import { ROLES } from './common/format'
import './App.css'

const SPACES = [
    { key: 'courses', label: 'Cours', icon: BookOpen, page: CourseSpace },
    { key: 'quiz', label: 'Quiz', icon: Target, page: QuizSpace },
    { key: 'tutoring', label: 'Tutorat', icon: CalendarClock, page: TutoringSpace },
    { key: 'profile', label: 'Profil et tuteurs', icon: Users, page: ProfileSpace },
    { key: 'forum', label: 'Forum et chat', icon: MessagesSquare, page: ForumSpace },
    { key: 'analytics', label: 'Statistiques', icon: ChartColumn, page: AnalyticsSpace },
    { key: 'accounts', label: 'Comptes', icon: ShieldCheck, page: AccountSpace, admin: true },
]

function App() {
    const [isRegister, setIsRegister] = useState(false)
    const [showPassword, setShowPassword] = useState(false)
    const [fullName, setFullName] = useState('')
    const [email, setEmail] = useState('')
    const [password, setPassword] = useState('')
    const [rememberMe, setRememberMe] = useState(false)
    const [message, setMessage] = useState('')
    const [loading, setLoading] = useState(false)
    const [account, setAccount] = useState(null)
    const [space, setSpace] = useState(null)

    // Retour de la page de connexion de Keycloak
    useEffect(() => {
        let active = true
        const finish = async () => {
            const tokens = await keycloakService.finishLogin()
            if (!tokens || !active) return
            authService.saveSession({ ...tokens, account: null })
            const user = await authService.getCurrentUser()
            if (active) setAccount(user)
        }
        finish().catch(() => {
            if (!active) return
            authService.logout()
            setMessage('La connexion avec Keycloak a échoué. Réessayez.')
        })
        return () => { active = false }
    }, [])

    const changeMode = (register) => {
        setIsRegister(register)
        setMessage('')
        setPassword('')
        setShowPassword(false)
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
                    setAccount(user)
                    setPassword('')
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

    const handleLogout = () => {
        const idToken = sessionStorage.getItem('idToken')
        authService.logout()
        // ferme aussi la session ouverte sur la page de Keycloak
        if (idToken) keycloakService.logout(idToken)
        setAccount(null)
        setSpace(null)
        setPassword('')
        setMessage('')
    }

    if (account && space) {
        const Page = SPACES.find((s) => s.key === space).page
        return <Page account={account} onBack={() => setSpace(null)} onLogout={handleLogout} />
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
                        ✦ L'AVENIR DE L'APPRENTISSAGE
                    </div>

                    <h1>
                        Apprenez ensemble.
                        <br />
                        <span>Progressez ensemble.</span>
                    </h1>

                    <p>
                        Découvrez une nouvelle façon d'apprendre,
                        de partager vos connaissances et de développer
                        vos compétences.
                    </p>

                    <div className="learning-visual">

                        <div className="floating-card card-one">
              <span className="feature-icon">
                <BookOpen size={25} />
              </span>
                            <div>
                                <strong>Explorez les cours</strong>
                                <small>Développez vos compétences</small>
                            </div>
                        </div>

                        <div className="floating-card card-two">
              <span className="feature-icon">
                <Target size={25} />
              </span>
                            <div>
                                <strong>Atteignez vos objectifs</strong>
                                <small>Progressez à votre rythme</small>
                            </div>
                        </div>

                        <div className="floating-card card-three">
              <span className="feature-icon">
                <Users size={25} />
              </span>
                            <div>
                                <strong>Apprenez ensemble</strong>
                                <small>Partagez vos connaissances</small>
                            </div>
                        </div>

                    </div>
                </div>

                <footer className="brand-footer">
                    © 2026 PeerLearn — Apprendre sans limites.
                </footer>

            </section>

            <section className="form-panel">

                <div className="auth-container">

                    {account ? (

                        <>
                            <div className="welcome-label">
                                <ShieldCheck size={22} />
                                {' '} CONNEXION RÉUSSIE
                            </div>

                            <h2>
                                Bienvenue, {account.fullName || account.email} !
                            </h2>

                            <p className="subtitle">
                                Vous êtes connecté à votre espace PeerLearn.
                            </p>

                            <div className="form-group">
                                <label>Adresse e-mail</label>
                                <input value={account.email} readOnly />
                            </div>

                            <div className="form-group">
                                <label>Votre rôle</label>
                                <input
                                    value={ROLES[account.role] || account.role}
                                    readOnly
                                />
                            </div>

                            <nav className="home-links" aria-label="Pages">
                                {SPACES.filter((s) => !s.admin || account.role === 'ADMIN').map(({ key, label, icon: Icon }) => (
                                    <button key={key} type="button" onClick={() => setSpace(key)}>
                                        <Icon size={20} /> {label}
                                    </button>
                                ))}
                            </nav>

                            <button
                                className="submit-button"
                                onClick={handleLogout}
                            >
                                <LogOut size={20} />
                                Se déconnecter
                            </button>
                        </>

                    ) : (

                        <>
                            <div className="welcome-label">
                                ✦ VOTRE AVENIR COMMENCE ICI
                            </div>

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

                                    <div className="password-field">

                                        <input
                                            id="password"
                                            type={showPassword ? 'text' : 'password'}
                                            placeholder="Votre mot de passe"
                                            value={password}
                                            onChange={(e) => setPassword(e.target.value)}
                                            minLength={isRegister ? 6 : undefined}
                                            maxLength={100}
                                            autoComplete={
                                                isRegister ? 'new-password' : 'current-password'
                                            }
                                            required
                                        />

                                        <button
                                            type="button"
                                            className="password-toggle"
                                            aria-label={
                                                showPassword
                                                    ? 'Masquer le mot de passe'
                                                    : 'Afficher le mot de passe'
                                            }
                                            onClick={() => setShowPassword(!showPassword)}
                                        >
                                            {showPassword
                                                ? <EyeOff size={20} />
                                                : <Eye size={20} />}
                                        </button>

                                    </div>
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
                                            onClick={() => setMessage(
                                                'La récupération du mot de passe est actuellement indisponible.'
                                            )}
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
                                    {loading
                                        ? 'Veuillez patienter...'
                                        : isRegister
                                            ? "S'inscrire"
                                            : 'Se connecter'}

                                    {!loading && <ArrowRight size={20} />}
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

export default App
