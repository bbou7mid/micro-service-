import { useEffect, useState } from 'react'
import notificationService from '../services/notificationService'

const EVERY = 20_000

// Les notifications, relues toutes les 20 secondes quand la page est visible.
export default function useNotifications() {
    const [data, setData] = useState({ unread: 0, items: [] })
    const [failed, setFailed] = useState(false)
    const [open, setOpen] = useState(false)
    const [version, setVersion] = useState(0)

    useEffect(() => {
        let active = true
        const load = () => {
            if (document.hidden) return
            notificationService.last()
                .then((found) => { if (active) { setData(found); setFailed(false) } })
                .catch(() => active && setFailed(true)) // MS9 arrêté : le reste du site marche
        }
        load()
        const timer = setInterval(load, EVERY)
        document.addEventListener('visibilitychange', load)
        return () => { active = false; clearInterval(timer); document.removeEventListener('visibilitychange', load) }
    }, [version])

    const reload = () => setVersion((v) => v + 1)

    return {
        ...data, failed, open,
        toggle: () => { setOpen((o) => !o); reload() },
        close: () => setOpen(false),
        read: (id) => { notificationService.read(id).catch(() => {}).finally(reload) },
        readAll: () => { notificationService.readAll().catch(() => setFailed(true)).finally(reload) },
    }
}
