import { number } from '../common/format'

// items : [['Libellé', valeur], ...]
export function Figures({ items }) {
    return (
        <dl className="stat-grid">
            {items.map(([label, value]) => <div key={label}><dt>{label}</dt><dd>{value}</dd></div>)}
        </dl>
    )
}

export function Bars({ title, rows }) {
    const max = Math.max(1, ...rows.map(([, value]) => value))
    return (
        <>
            <h2 className="space-title">{title}</h2>
            <table className="stat-bars" aria-label={title}>
                <tbody>
                    {rows.map(([label, value]) => (
                        <tr key={label}>
                            <th scope="row">{label}</th>
                            <td>
                                <span className="stat-bar">
                                    <i style={{ width: `${(value / max) * 80}%` }} />
                                    {number(value)}
                                </span>
                            </td>
                        </tr>
                    ))}
                </tbody>
            </table>
        </>
    )
}
