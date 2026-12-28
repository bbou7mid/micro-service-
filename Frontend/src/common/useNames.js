import { useEffect, useState } from 'react'
import { getOrNull } from '../services/api'

// Les services ne donnent que des numéros de compte : les noms viennent des profils (MS2).
const cache = new Map()

function load(id) {
    if (!cache.has(id)) {
        cache.set(id, getOrNull(`/profiles/by-account/${id}`)
            .then((profile) => profile?.fullName ?? null)
            .catch(() => { cache.delete(id); return null }))
    }
    return cache.get(id)
}

export default function useNames(ids, account) {
    const [names, setNames] = useState({})
    const key = [...new Set(ids)].filter((id) => id !== account.id).sort().join()

    useEffect(() => {
        if (!key) return undefined
        let active = true
        Promise.all(key.split(',').map(async (id) => [id, await load(id)]))
            .then((entries) => active && setNames((old) => ({ ...old, ...Object.fromEntries(entries) })))
        return () => { active = false }
    }, [key])

    return (id) => {
        if (id === account.id) return account.fullName || 'Vous'
        if (names[id] === undefined) return '…'
        return names[id] ?? `Membre n° ${id}`
    }
}
