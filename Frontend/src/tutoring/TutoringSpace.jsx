import { useState } from 'react'
import { allCourses } from '../services/api'
import Space from '../common/Space'
import useLoad from '../common/useLoad'
import toast from '../common/toast'
import SessionList from './SessionList'
import HelpRequest from './HelpRequest'

export default function TutoringSpace({ account, target }) {
    const [tab, setTab] = useState(target === 'ask' && account.role === 'STUDENT' ? 'ask' : 'sessions')
    const courses = useLoad(allCourses)

    return (
        <Space
            tabs={account.role === 'STUDENT' ? { sessions: 'Mes séances', ask: "Demander de l'aide" } : null}
            tab={tab}
            onTab={setTab}
        >
            {tab === 'sessions'
                ? <SessionList account={account} courses={courses.data ?? []} />
                : (
                    <HelpRequest
                        account={account}
                        courses={courses.data ?? []}
                        onPlanned={() => { setTab('sessions'); toast('Séance planifiée') }}
                    />
                )}
        </Space>
    )
}
