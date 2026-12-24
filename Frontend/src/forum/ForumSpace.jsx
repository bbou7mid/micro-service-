import { useEffect, useState } from 'react'
import Space from '../common/Space'
import forumService, { errorMessage } from '../services/forumService'
import QuestionList from './QuestionList'
import QuestionForm from './QuestionForm'
import QuestionPage from './QuestionPage'
import CourseChat from './CourseChat'
import './forum.css'

export default function ForumSpace({ account, onBack, onLogout }) {
    const [view, setView] = useState({ name: 'list' })
    const [courses, setCourses] = useState([])
    const [message, setMessage] = useState('')
    const showList = () => setView({ name: 'list' })

    useEffect(() => {
        let active = true
        forumService.courses()
            .then((list) => active && setCourses(list))
            .catch((error) => active && setMessage(errorMessage(error)))
        return () => { active = false }
    }, [])

    return (
        <Space
            tabs={{ list: 'Forum', chat: 'Chat' }}
            tab={view.name === 'chat' ? 'chat' : 'list'}
            onTab={(name) => setView({ name })}
            onBack={onBack}
            onLogout={onLogout}
        >
            {message && <p className="quiz-message" role="alert">{message}</p>}

            {view.name === 'list' && (
                <QuestionList
                    account={account}
                    courses={courses}
                    onOpen={(id) => setView({ name: 'question', id })}
                    onAsk={() => setView({ name: 'ask' })}
                />
            )}
            {view.name === 'ask' && (
                <QuestionForm
                    courses={courses}
                    onCancel={showList}
                    onCreated={(id) => setView({ name: 'question', id })}
                />
            )}
            {view.name === 'question' && (
                <QuestionPage id={view.id} account={account} courses={courses} onBack={showList} />
            )}
            {view.name === 'chat' && <CourseChat account={account} courses={courses} />}
        </Space>
    )
}
