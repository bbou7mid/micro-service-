import { useCallback, useEffect, useState } from 'react'
import {
    BookOpen, CalendarClock, ChartColumn, GraduationCap, House, MessagesSquare, ShieldCheck, Target, Users,
} from 'lucide-react'

import authService from './services/authService'
import keycloakService from './services/keycloakService'
import { SESSION_EXPIRED } from './services/api'
import { useRoute } from './common/router'
import Shell from './layout/Shell'
import AuthPage from './auth/AuthPage'
import Home from './home/Home'
import CourseSpace from './courses/CourseSpace'
import QuizSpace from './quiz/QuizSpace'
import TutoringSpace from './tutoring/TutoringSpace'
import ProfileSpace from './profiles/ProfileSpace'
import ForumSpace from './forum/ForumSpace'
import AnalyticsSpace from './analytics/AnalyticsSpace'
import AccountSpace from './accounts/AccountSpace'
import './ui.css'

const PAGES = [
    { key: 'home', label: 'Accueil', icon: House, page: Home },
    { key: 'courses', label: 'Cours', icon: BookOpen, page: CourseSpace },
    { key: 'quiz', label: 'Quiz', icon: Target, page: QuizSpace },
    { key: 'tutoring', label: 'Tutorat', icon: CalendarClock, page: TutoringSpace },
    { key: 'forum', label: 'Forum et chat', icon: MessagesSquare, page: ForumSpace },
    { key: 'analytics', label: 'Statistiques', icon: ChartColumn, page: AnalyticsSpace },
    { key: 'profile', label: 'Profil et tuteurs', icon: Users, page: ProfileSpace },
    { key: 'accounts', label: 'Comptes', icon: ShieldCheck, page: AccountSpace, admin: true },
]

// Adresse du lien envoyé par e-mail (voir PasswordResetMailer.java dans MS1)
const RESET_SPACE = 'nouveau-mot-de-passe'

// Retour de la page de Keycloak, ou session gardée quand on recharge la page.
async function openSession() {
    const tokens = await keycloakService.finishLogin()
    if (tokens) authService.saveSession({ ...tokens, account: null })
    return authService.isAuthenticated() ? authService.getCurrentUser() : null
}

export default function App() {
    const [account, setAccount] = useState(null)
    const [ready, setReady] = useState(false)
    const [notice, setNotice] = useState('')
    const [visit, setVisit] = useState(0)
    const { space, target } = useRoute()

    const leave = useCallback((message) => {
        authService.logout()
        window.location.hash = ''
        setNotice(message)
        setAccount(null)
    }, [])

    useEffect(() => {
        let active = true
        openSession()
            .then((user) => active && setAccount(user))
            .catch((error) => {
                if (!active) return
                const status = error.response?.status
                if (status >= 500) setNotice('Service indisponible. Vérifiez que le backend est démarré.')
                else leave(status === 401 ? 'Votre session a expiré. Reconnectez-vous.' : 'La connexion a échoué. Réessayez.')
            })
            .finally(() => active && setReady(true))
        return () => { active = false }
    }, [leave])

    useEffect(() => {
        const expired = () => leave('Votre session a expiré. Reconnectez-vous.')
        window.addEventListener(SESSION_EXPIRED, expired)
        return () => window.removeEventListener(SESSION_EXPIRED, expired)
    }, [leave])

    const pages = PAGES.filter((p) => !p.admin || account?.role === 'ADMIN')
    const { key, label, page: Page } = pages.find((p) => p.key === space) ?? pages[0]

    useEffect(() => {
        document.title = account ? `${label} · PeerLearn` : 'PeerLearn'
        window.scrollTo(0, 0)
    }, [account, label, target])

    const logout = () => {
        const idToken = sessionStorage.getItem('idToken')
        leave('')
        // ferme aussi la session ouverte sur la page de Keycloak
        if (idToken) keycloakService.logout(idToken)
    }

    if (!ready) {
        return <div className="splash" role="status" aria-label="Chargement"><GraduationCap size={44} /></div>
    }
    const resetToken = space === RESET_SPACE ? target : ''
    if (!account || resetToken) {
        return (
            <AuthPage
                key={notice}
                notice={notice}
                resetToken={resetToken}
                onLogin={(user) => { setNotice(''); setAccount(user) }}
                // le lien ne reste pas dans l'historique, et une session ouverte avec l'ancien mot de passe est fermée
                onLeaveReset={() => {
                    authService.logout()
                    setAccount(null)
                    window.location.replace('#/')
                }}
            />
        )
    }
    return (
        <Shell
            account={account}
            pages={pages}
            current={key}
            onNavigate={() => setVisit(visit + 1)}
            onLogout={logout}
        >
            {/* une nouvelle clé remet la page à son début, même si on clique deux fois sur le même menu */}
            <div key={`${key}/${target}/${visit}`} className="page">
                <Page account={account} target={target} />
            </div>
        </Shell>
    )
}
