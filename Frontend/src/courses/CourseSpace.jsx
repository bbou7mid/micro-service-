import { useState } from 'react'
import api from '../services/api'
import Space from '../common/Space'
import Status from '../common/Status'
import useLoad from '../common/useLoad'
import toast from '../common/toast'
import { go } from '../common/router'
import CourseList from './CourseList'
import CourseForm from './CourseForm'
import CoursePage from './CoursePage'
import ModuleList from './ModuleList'

export default function CourseSpace({ account, target }) {
    const [tab, setTab] = useState('courses')
    const modules = useLoad(async () => (await api.get('/modules')).data)
    const canManage = account.role !== 'STUDENT'

    if (target === 'new' && canManage) {
        return modules.data ? (
            <CourseForm
                modules={modules.data}
                onCancel={() => go('courses')}
                onSaved={(course) => { toast('Cours créé'); go('courses', course.id) }}
            />
        ) : <Status error={modules.error} data={modules.data} />
    }
    if (target) return <OpenCourse id={target} modules={modules.data} account={account} />

    return (
        <Space tabs={canManage ? { courses: 'Cours', modules: 'Modules' } : null} tab={tab} onTab={setTab}>
            {tab === 'courses'
                ? <CourseList canManage={canManage} />
                : <ModuleList modules={modules} account={account} />}
        </Space>
    )
}

// MS3 compte une vue à chaque lecture : après une modification, on garde la réponse reçue.
function OpenCourse({ id, modules, account }) {
    const { data, error } = useLoad(async () => (await api.get(`/courses/${id}`)).data)
    const [saved, setSaved] = useState(null)
    const [editing, setEditing] = useState(false)
    const course = saved ?? data

    if (!course) return <Status error={error} data={data} />
    if (editing) {
        return (
            <CourseForm
                course={course}
                modules={modules ?? []}
                onCancel={() => setEditing(false)}
                onSaved={(changed) => { toast('Cours modifié'); setSaved(changed); setEditing(false) }}
            />
        )
    }
    return (
        <CoursePage
            course={course}
            module={modules?.find((m) => m.id === course.moduleId)}
            account={account}
            onBack={() => go('courses')}
            onEdit={() => setEditing(true)}
        />
    )
}
