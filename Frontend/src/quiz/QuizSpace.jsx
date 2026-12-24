import { useState } from 'react'
import { ArrowLeft, GraduationCap, LogOut } from 'lucide-react'
import QuizList from './QuizList'
import QuizForm from './QuizForm'
import QuizPlayer from './QuizPlayer'
import StudentResults from './StudentResults'
import './quiz.css'

export default function QuizSpace({ account, onBack, onLogout }) {
    const [view, setView] = useState({ name: 'list' })
    const canManage = account.role === 'TEACHER' || account.role === 'ADMIN'
    const showList = () => setView({ name: 'list' })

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
                {!canManage && (view.name === 'list' || view.name === 'results') && (
                    <nav className="quiz-tabs">
                        <button
                            type="button"
                            className={view.name === 'list' ? 'active' : ''}
                            onClick={showList}
                        >
                            Quiz
                        </button>
                        <button
                            type="button"
                            className={view.name === 'results' ? 'active' : ''}
                            onClick={() => setView({ name: 'results' })}
                        >
                            Mes résultats
                        </button>
                    </nav>
                )}

                {view.name === 'list' && (
                    <QuizList
                        account={account}
                        canManage={canManage}
                        onTake={(id) => setView({ name: 'take', id })}
                        onCreate={() => setView({ name: 'form' })}
                        onEdit={(id) => setView({ name: 'form', id })}
                    />
                )}
                {view.name === 'form' && (
                    <QuizForm quizId={view.id} onDone={showList} />
                )}
                {view.name === 'take' && (
                    <QuizPlayer quizId={view.id} onDone={showList} />
                )}
                {view.name === 'results' && (
                    <StudentResults studentId={account.id} />
                )}
            </main>
        </div>
    )
}
