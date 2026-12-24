import { useState } from 'react'
import { allCourses } from '../services/api'
import Space from '../common/Space'
import useLoad from '../common/useLoad'
import SessionList from './SessionList'
import HelpRequest from './HelpRequest'

export default function TutoringSpace({ account, onBack, onLogout }) {
    const [tab, setTab] = useState('sessions')
    const [planned, setPlanned] = useState(false)
    const courses = useLoad(allCourses)
    const go = (key) => { setPlanned(false); setTab(key) }

    return (
        <Space
            tabs={account.role === 'STUDENT' ? { sessions: 'Mes séances', ask: "Demander de l'aide" } : null}
            tab={tab}
            onTab={go}
            onBack={onBack}
            onLogout={onLogout}
        >
            {planned && <p className="space-done" role="status">Séance planifiée.</p>}
            {tab === 'sessions'
                ? <SessionList account={account} courses={courses.data ?? []} />
                : (
                    <HelpRequest
                        account={account}
                        courses={courses.data ?? []}
                        onPlanned={() => { setTab('sessions'); setPlanned(true) }}
                    />
                )}
        </Space>
    )
}
