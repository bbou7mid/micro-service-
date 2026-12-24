import { useState } from 'react'
import api, { errorText } from '../services/api'
import Space from '../common/Space'
import useLoad from '../common/useLoad'
import CourseList from './CourseList'
import CourseForm from './CourseForm'
import CoursePage from './CoursePage'
import ModuleList from './ModuleList'

export default function CourseSpace({ account, onBack, onLogout }) {
    const [view, setView] = useState({ name: 'courses' })
    const [message, setMessage] = useState('')
    const modules = useLoad(async () => (await api.get('/modules')).data)
    const canManage = account.role !== 'STUDENT'

    // MS3 compte une vue à chaque lecture : on lit le cours au clic, une seule fois.
    const open = async (id) => {
        setMessage('')
        try {
            setView({ name: 'course', course: (await api.get(`/courses/${id}`)).data })
        } catch (error) {
            setMessage(errorText(error))
        }
    }
    const go = (name) => { setMessage(''); setView({ name }) }

    return (
        <Space
            tabs={canManage ? { courses: 'Cours', modules: 'Modules' } : null}
            tab={view.name === 'modules' ? 'modules' : 'courses'}
            onTab={go}
            onBack={onBack}
            onLogout={onLogout}
        >
            {message && <p className="quiz-message" role="alert">{message}</p>}
            {view.name === 'courses' && (
                <CourseList modules={modules.data} canManage={canManage} onOpen={open} onCreate={() => go('form')} />
            )}
            {view.name === 'form' && (
                <CourseForm
                    course={view.course}
                    modules={modules.data ?? []}
                    onCancel={() => (view.course ? setView({ name: 'course', course: view.course }) : go('courses'))}
                    onSaved={(course) => setView({ name: 'course', course })}
                    onModules={() => go('modules')}
                />
            )}
            {view.name === 'course' && (
                <CoursePage
                    course={view.course}
                    modules={modules.data}
                    account={account}
                    onBack={() => go('courses')}
                    onEdit={() => setView({ name: 'form', course: view.course })}
                />
            )}
            {view.name === 'modules' && <ModuleList modules={modules} account={account} />}
        </Space>
    )
}
