const initials = (name) => name.replace(/^(Prof|Dr|M|Mme)\.?\s+/i, '')
    .split(/\s+/).slice(0, 2).map((word) => word[0]?.toUpperCase() ?? '').join('')

export default function Avatar({ name = '', size = 40 }) {
    const tone = [...name].reduce((sum, letter) => sum + letter.codePointAt(0), 0) % 6
    return (
        <span className={`avatar tone-${tone}`} style={{ '--size': `${size}px` }} aria-hidden="true">
            {initials(name) || '?'}
        </span>
    )
}
