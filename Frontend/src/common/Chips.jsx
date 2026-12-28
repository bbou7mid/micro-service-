// Filtres en un clic. options : { valeur: 'Libellé' }
export default function Chips({ label, options, value, onChange }) {
    return (
        <div className="chips" role="group" aria-label={label}>
            {Object.entries(options).map(([key, text]) => (
                <button key={key} type="button" aria-pressed={value === key} onClick={() => onChange(key)}>{text}</button>
            ))}
        </div>
    )
}
