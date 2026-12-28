import { useState } from 'react'
import { CalendarClock, MessagesSquare, Target, TrendingUp } from 'lucide-react'
import api from '../services/api'
import useLoad from '../common/useLoad'
import Status from '../common/Status'
import { DAYS } from '../common/format'
import { Bars, Figures } from './Figures'

const shift = (day, days) => {
    const date = new Date(`${day}T00:00:00Z`)
    date.setUTCDate(date.getUTCDate() + days)
    return date.toISOString().slice(0, 10)
}
const show = (day) => new Date(`${day}T00:00:00`).toLocaleDateString('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' })

export default function WeeklyReport() {
    const [weekStart, setWeekStart] = useState()
    const { data, error } = useLoad(
        async () => (await api.get('/analytics/weekly-report', { params: { weekStart } })).data,
        weekStart,
    )

    return (
        <section>
            <div className="quiz-title-row">
                <h1>Rapport de la semaine</h1>
                {data && (
                    <>
                        <button type="button" className="quiz-button light" onClick={() => setWeekStart(shift(data.weekStart, -7))}>Précédente</button>
                        <button type="button" className="quiz-button light" onClick={() => setWeekStart(shift(data.weekStart, 7))}>Suivante</button>
                    </>
                )}
            </div>
            <Status error={error} data={data} />
            {data && (
                <>
                    <p className="quiz-muted" style={{ marginBottom: 16 }}>Du {show(data.weekStart)} au {show(data.weekEnd)}</p>
                    <Figures items={[
                        ['Séances terminées', data.sessionsCompleted, CalendarClock],
                        ['Quiz passés', data.quizSubmissions, Target],
                        ['Score moyen', data.quizSubmissions ? data.averageQuizScore : 'Aucun', TrendingUp, ' %'],
                        ['Questions au forum', data.forumPosts, MessagesSquare],
                    ]} />
                    <Bars title="Séances par jour" rows={Object.keys(DAYS).map((d) => [DAYS[d], data.sessionsByDay[d] ?? 0])} />
                </>
            )}
        </section>
    )
}
