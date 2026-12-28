// Petits messages de réussite affichés en bas de l'écran pendant quelques secondes.
let toasts = []
let next = 0
const listeners = new Set()

const update = (list) => {
    toasts = list
    listeners.forEach((listener) => listener())
}

export default function toast(text) {
    const id = ++next
    update([...toasts, { id, text }])
    setTimeout(() => update(toasts.filter((t) => t.id !== id)), 3500)
}

export const toastStore = {
    subscribe: (listener) => { listeners.add(listener); return () => listeners.delete(listener) },
    get: () => toasts,
}
