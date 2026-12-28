// Cercle de score. Le pourcentage est aussi écrit au centre.
export default function Ring({ score, passed, size = 64 }) {
    return (
        <span className={`ring ${passed ? 'ok' : 'ko'}`} style={{ '--size': `${size}px`, '--score': score }}>
            <svg viewBox="0 0 36 36" aria-hidden="true">
                <circle cx="18" cy="18" r="15.9" />
                <circle className="ring-value" cx="18" cy="18" r="15.9" pathLength="100" />
            </svg>
            <strong>{score} %</strong>
        </span>
    )
}
