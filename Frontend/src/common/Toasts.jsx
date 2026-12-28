import { useSyncExternalStore } from 'react'
import { CircleCheck } from 'lucide-react'
import { toastStore } from './toast'

export default function Toasts() {
    const toasts = useSyncExternalStore(toastStore.subscribe, toastStore.get)
    return (
        <div className="toasts" role="status">
            {toasts.map((t) => <p key={t.id} className="toast"><CircleCheck size={18} /> {t.text}</p>)}
        </div>
    )
}
