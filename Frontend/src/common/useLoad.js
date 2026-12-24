import { useEffect, useState } from 'react'

// Charge des données et les recharge quand key change ou quand on appelle reload().
export default function useLoad(load, key = '') {
    const [state, setState] = useState({})
    const [version, setVersion] = useState(0)

    useEffect(() => {
        let active = true
        load()
            .then((data) => active && setState({ data }))
            .catch((error) => active && setState({ error }))
        return () => { active = false }
        // key résume les paramètres utilisés par load
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [key, version])

    return { ...state, reload: () => setVersion((v) => v + 1) }
}
