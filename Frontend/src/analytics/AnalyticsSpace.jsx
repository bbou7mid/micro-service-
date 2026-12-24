import { useState } from 'react'
import { allCourses } from '../services/api'
import Space from '../common/Space'
import useLoad from '../common/useLoad'
import Progress from './Progress'
import Dashboard from './Dashboard'
import WeeklyReport from './WeeklyReport'
import TopTutors from './TopTutors'

export default function AnalyticsSpace({ account, onBack, onLogout }) {
    const student = account.role === 'STUDENT'
    const [tab, setTab] = useState(student ? 'progress' : 'dashboard')
    const courses = useLoad(allCourses).data ?? []

    return (
        <Space
            tabs={student
                ? { progress: 'Ma progression', tutors: 'Meilleurs tuteurs' }
                : { dashboard: 'Tableau de bord', week: 'Semaine', tutors: 'Meilleurs tuteurs' }}
            tab={tab}
            onTab={setTab}
            onBack={onBack}
            onLogout={onLogout}
        >
            {tab === 'progress' && <Progress studentId={account.id} courses={courses} />}
            {tab === 'dashboard' && <Dashboard courses={courses} />}
            {tab === 'week' && <WeeklyReport />}
            {tab === 'tutors' && <TopTutors courses={courses} />}
        </Space>
    )
}
