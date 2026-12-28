import { useState } from 'react'
import Space from '../common/Space'
import { go } from '../common/router'
import toast from '../common/toast'
import QuizList from './QuizList'
import QuizForm from './QuizForm'
import QuizPlayer from './QuizPlayer'
import StudentResults from './StudentResults'

export default function QuizSpace({ account, target }) {
    const [view, setView] = useState({ name: 'list' })
    const canManage = account.role === 'TEACHER' || account.role === 'ADMIN'
    const showList = () => (target ? go('quiz') : setView({ name: 'list' }))

    if (canManage && (target === 'new' || view.name === 'form')) {
        return <QuizForm quizId={view.id} onCancel={showList} onSaved={() => { toast('Quiz enregistré'); showList() }} />
    }
    if (target && !canManage) {
        return <QuizPlayer quizId={Number(target)} account={account} onDone={showList} />
    }
    return (
        <Space
            tabs={canManage ? null : { list: 'Quiz', results: 'Mes résultats' }}
            tab={view.name}
            onTab={(name) => setView({ name })}
        >
            {view.name === 'list' && (
                <QuizList account={account} canManage={canManage} onEdit={(id) => setView({ name: 'form', id })} />
            )}
            {view.name === 'results' && <StudentResults studentId={account.id} />}
        </Space>
    )
}
