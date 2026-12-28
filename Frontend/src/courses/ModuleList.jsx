import { useState } from 'react'
import { Pencil } from 'lucide-react'
import api, { errorText } from '../services/api'
import Status from '../common/Status'
import toast from '../common/toast'
import Cover from './Cover'
import ConfirmButton from '../common/ConfirmButton'

const EMPTY = { name: '', level: '' }

export default function ModuleList({ modules, account }) {
    const [form, setForm] = useState(EMPTY)
    const [message, setMessage] = useState('')
    const change = (event) => setForm({ ...form, [event.target.name]: event.target.value })

    const run = async (action) => {
        setMessage('')
        try {
            await action()
            toast('Modification enregistrée')
            setForm(EMPTY)
            modules.reload()
        } catch (error) {
            setMessage(errorText(error, { 409: "Supprimez d'abord les cours de ce module." }))
        }
    }

    const submit = (event) => {
        event.preventDefault()
        const body = { name: form.name, level: form.level }
        run(() => (form.id ? api.put(`/modules/${form.id}`, body) : api.post('/modules', body)))
    }

    return (
        <section>
            <div className="quiz-title-row"><h1>Modules</h1></div>
            {message && <p className="quiz-message" role="alert">{message}</p>}
            <Status error={modules.error} data={modules.data} empty="Aucun module pour le moment." />
            <ul className="quiz-list">
                {modules.data?.map((m) => (
                    <li key={m.id} className="quiz-row">
                        <Cover module={m.name} small />
                        <div className="quiz-row-text">
                            <h2>{m.name}</h2>
                            <p className="quiz-meta"><span>Niveau {m.level}</span></p>
                        </div>
                        <div className="quiz-actions">
                            <button type="button" className="quiz-button light" onClick={() => setForm(m)}>
                                <Pencil size={16} /> Modifier
                            </button>
                            {account.role === 'ADMIN' && (
                                <ConfirmButton question="Supprimer ce module ?" onConfirm={() => run(() => api.delete(`/modules/${m.id}`))} />
                            )}
                        </div>
                    </li>
                ))}
            </ul>

            <form className="panel" onSubmit={submit}>
                <h2 className="space-title">{form.id ? 'Modifier le module' : 'Nouveau module'}</h2>
                <div className="quiz-fields">
                    <label>
                        Nom
                        <input name="name" required maxLength={255} value={form.name} onChange={change} />
                    </label>
                    <label>
                        Niveau
                        <input name="level" required maxLength={255} placeholder="4e année" value={form.level} onChange={change} />
                    </label>
                </div>
                <div className="quiz-form-end">
                    {form.id && (
                        <button type="button" className="quiz-button light" onClick={() => setForm(EMPTY)}>Annuler</button>
                    )}
                    <button type="submit" className="quiz-button" disabled={!form.name.trim() || !form.level.trim()}>Enregistrer</button>
                </div>
            </form>
        </section>
    )
}
