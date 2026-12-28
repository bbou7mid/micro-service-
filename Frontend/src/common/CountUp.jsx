import { useEffect, useState } from 'react'
import { number } from './format'

const DURATION = 700

// Un nombre qui monte jusqu'à sa valeur à l'ouverture de la page.
export default function CountUp({ value, suffix = '' }) {
    const [shown, setShown] = useState(0)

    useEffect(() => {
        let frame
        const start = performance.now()
        const step = (now) => {
            const progress = Math.min(1, Math.max(0, (now - start) / DURATION))
            setShown(value * (1 - (1 - progress) ** 3))
            if (progress < 1) frame = requestAnimationFrame(step)
        }
        const calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches
        if (!calm) frame = requestAnimationFrame(step)
        // la vraie valeur s'affiche toujours, même si le navigateur a mis l'animation en pause
        const end = setTimeout(() => setShown(value), calm ? 0 : DURATION + 100)
        return () => { cancelAnimationFrame(frame); clearTimeout(end) }
    }, [value])

    return <>{number(Number.isInteger(value) ? Math.round(shown) : shown)}{suffix}</>
}
