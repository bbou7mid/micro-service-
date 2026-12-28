import { useState } from 'react'
import api, { errorText } from '../services/api'
import Space from '../common/Space'
import useLoad from '../common/useLoad'
import toast from '../common/toast'
import Avatar from '../common/Avatar'
import Status from '../common/Status'
import Pager from '../common/Pager'
import { ROLES } from '../common/format'

export default function AccountSpace({ account }) {
    const [filter, setFilter] = useState({ role: '', page: 0 })
    const [busy, setBusy] = useState(false)
    const [message, setMessage] = useState('')
    const { data, error, reload } = useLoad(async () => (await api.get('/auth/accounts', {
        params: { role: filter.role || undefined, page: filter.page, size: 10 },
    })).data, JSON.stringify(filter))

    const run = async (action) => {
        setBusy(true)
        setMessage('')
        try {
            await action()
            toast('Compte mis à jour')
            reload()
        } catch (e) {
            setMessage(errorText(e))
        } finally {
            setBusy(false)
        }
    }

    return (
        <Space>
            <div className="quiz-title-row">
                <h1>Comptes</h1>
                <select aria-label="Filtrer par rôle" value={filter.role} onChange={(e) => setFilter({ role: e.target.value, page: 0 })}>
                    <option value="">Tous les rôles</option>
                    {Object.entries(ROLES).map(([key, label]) => <option key={key} value={key}>{label}</option>)}
                </select>
            </div>
            <p className="quiz-muted" style={{ marginBottom: 16 }}>
                Un changement de rôle s&apos;applique à la prochaine connexion de la personne.
            </p>
            {message && <p className="quiz-message" role="alert">{message}</p>}
            <Status error={error} data={data?.content} empty="Aucun compte." />
            <ul className="quiz-list">
                {data?.content.map((a) => {
                    const self = a.id === account.id
                    return (
                        <li key={a.id} className="quiz-row">
                            <Avatar name={a.fullName || a.email} size={44} />
                            <div className="quiz-row-text">
                                <h2>{a.fullName || a.email}{self && ' (vous)'}</h2>
                                <p className="quiz-meta">
                                    <span>{a.email}</span>
                                    <span className={`badge ${a.enabled ? 'done' : 'cancelled'}`}>{a.enabled ? 'Actif' : 'Désactivé'}</span>
                                </p>
                            </div>
                            <div className="quiz-actions">
                                <select
                                    aria-label={`Rôle de ${a.fullName || a.email}`}
                                    value={a.role}
                                    disabled={self || busy}
                                    onChange={(e) => run(() => api.put(`/auth/accounts/${a.id}/role`, { role: e.target.value }))}
                                >
                                    {Object.entries(ROLES).map(([key, label]) => <option key={key} value={key}>{label}</option>)}
                                </select>
                                <button
                                    type="button"
                                    className={`quiz-button light ${a.enabled ? 'danger' : ''}`}
                                    disabled={self || busy}
                                    onClick={() => run(() => api.patch(`/auth/accounts/${a.id}/status`, { enabled: !a.enabled }))}
                                >
                                    {a.enabled ? 'Désactiver' : 'Activer'}
                                </button>
                            </div>
                        </li>
                    )
                })}
            </ul>
            <Pager page={filter.page} totalPages={data?.totalPages} onPage={(page) => setFilter({ ...filter, page })} />
        </Space>
    )
}
