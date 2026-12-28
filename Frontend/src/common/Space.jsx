// Contenu d'une page, avec ses onglets. tabs : { cle: 'Libellé' }
export default function Space({ tabs, tab, onTab, children }) {
    return (
        <>
            {tabs && Object.keys(tabs).length > 1 && (
                <nav className="quiz-tabs" aria-label="Onglets">
                    {Object.entries(tabs).map(([key, label]) => (
                        <button
                            key={key}
                            type="button"
                            className={tab === key ? 'active' : ''}
                            aria-current={tab === key ? 'page' : undefined}
                            onClick={() => onTab(key)}
                        >
                            {label}
                        </button>
                    ))}
                </nav>
            )}
            {children}
        </>
    )
}
