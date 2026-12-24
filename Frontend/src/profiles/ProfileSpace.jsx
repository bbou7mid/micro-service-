import { useState } from 'react'
import { allCourses } from '../services/api'
import Space from '../common/Space'
import useLoad from '../common/useLoad'
import MyProfile from './MyProfile'
import TutorSearch from './TutorSearch'

export default function ProfileSpace({ account, onBack, onLogout }) {
    const [tab, setTab] = useState('mine')
    const courses = useLoad(allCourses)

    return (
        <Space
            tabs={{ mine: 'Mon profil', tutors: 'Trouver un tuteur' }}
            tab={tab}
            onTab={setTab}
            onBack={onBack}
            onLogout={onLogout}
        >
            {tab === 'mine'
                ? <MyProfile account={account} courses={courses.data ?? []} />
                : <TutorSearch courses={courses.data ?? []} />}
        </Space>
    )
}
