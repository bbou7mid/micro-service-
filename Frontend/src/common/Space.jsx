import { ArrowLeft, GraduationCap, LogOut } from 'lucide-react'
import '../quiz/quiz.css'
import './space.css'

// En-tête et onglets communs à toutes les pages. tabs : { cle: 'Libellé' }
export default function Space({ tabs, tab, onTab, onBack, onLogout, children }) {
    return (
        <div className="quiz-space">
            <header className="quiz-header">
                <button type="button" className="quiz-link" onClick={onBack}>
                    <ArrowLeft size={18} /> Mon espace
                </button>
                <span className="quiz-brand">
                    <GraduationCap size={22} /> PeerLearn
                </span>
                <button type="button" className="quiz-link" onClick={onLogout}>
                    <LogOut size={18} /> Se déconnecter
                </button>
            </header>

            <main className="quiz-main">
                {tabs && Object.keys(tabs).length > 1 && (
                    <nav className="quiz-tabs">
                        {Object.entries(tabs).map(([key, label]) => (
                            <button
                                key={key}
                                type="button"
                                className={tab === key ? 'active' : ''}
                                aria-current={tab === key ? 'page' : undefined}
                                onClick={() => onTab(key)}
                            >
                                {label}
                            </button>
                        ))}
                    </nav>
                )}
                {children}
            </main>
        </div>
    )
}
