import { useState } from 'react'
import Space from '../common/Space'
import QuizList from './QuizList'
import QuizForm from './QuizForm'
import QuizPlayer from './QuizPlayer'
import StudentResults from './StudentResults'

export default function QuizSpace({ account, onBack, onLogout }) {
    const [view, setView] = useState({ name: 'list' })
    const canManage = account.role === 'TEACHER' || account.role === 'ADMIN'
    const showList = () => setView({ name: 'list' })

    return (
        <Space
            tabs={!canManage && (view.name === 'list' || view.name === 'results')
                ? { list: 'Quiz', results: 'Mes résultats' }
                : null}
            tab={view.name}
            onTab={(name) => setView({ name })}
            onBack={onBack}
            onLogout={onLogout}
        >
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
        </Space>
    )
}
