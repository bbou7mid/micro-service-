import { useEffect, useState } from 'react'
import toast from '../common/toast'
import { go } from '../common/router'
import Space from '../common/Space'
import forumService, { errorMessage } from '../services/forumService'
import QuestionList from './QuestionList'
import QuestionForm from './QuestionForm'
import QuestionPage from './QuestionPage'
import CourseChat from './CourseChat'

export default function ForumSpace({ account, target }) {
    const [view, setView] = useState('list')
    const [courses, setCourses] = useState([])
    const [message, setMessage] = useState('')
    const showList = () => go('forum')
    const open = (id) => go('forum', id)

    useEffect(() => {
        let active = true
        forumService.courses()
            .then((list) => active && setCourses(list))
            .catch((error) => active && setMessage(errorMessage(error)))
        return () => { active = false }
    }, [])

    const error = message && <p className="quiz-message" role="alert">{message}</p>

    if (target === 'ask') {
        return (
            <>
                {error}
                <QuestionForm courses={courses} onCancel={showList} onCreated={(id) => { toast('Question publiée'); open(id) }} />
            </>
        )
    }
    if (target) return <QuestionPage id={target} account={account} courses={courses} onBack={showList} />

    return (
        <Space tabs={{ list: 'Forum', chat: 'Chat en direct' }} tab={view} onTab={setView}>
            {error}
            {view === 'list'
                ? <QuestionList account={account} courses={courses} onOpen={open} onAsk={() => open('ask')} />
                : <CourseChat account={account} courses={courses} />}
        </Space>
    )
}
