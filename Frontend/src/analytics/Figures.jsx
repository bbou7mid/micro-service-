import CountUp from '../common/CountUp'
import { number } from '../common/format'

// items : [['Libellé', valeur, Icône, unité], ...]. Une valeur inconnue n'est pas affichée.
export function Figures({ items }) {
    return (
        <dl className="stat-grid">
            {items.filter(([, value]) => value !== undefined && value !== null).map(([label, value, Icon, unit], i) => (
                <div key={label} className="rise" style={{ '--i': i }}>
                    {Icon && <span className={`stat-icon tone-${i % 6}`}><Icon size={20} /></span>}
                    <dt>{label}</dt>
                    <dd>{typeof value === 'number' ? <CountUp value={value} suffix={unit} /> : value}</dd>
                </div>
            ))}
        </dl>
    )
}

export function Bars({ title, rows, unit = '', top }) {
    const max = top ?? Math.max(1, ...rows.map(([, value]) => value))
    return (
        <section className="panel">
            <h2 className="panel-title">{title}</h2>
            <table className="stat-bars" aria-label={title}>
                <tbody>
                    {rows.map(([label, value]) => (
                        <tr key={label}>
                            <th scope="row">{label}</th>
                            <td>
                                <span className="stat-bar">
                                    <i style={{ width: `${(value / max) * 80}%` }} />
                                    {number(value)}{unit}
                                </span>
                            </td>
                        </tr>
                    ))}
                </tbody>
            </table>
        </section>
    )
}
