export default function Pager({ page, totalPages, onPage }) {
    if (!(totalPages > 1)) return null
    return (
        <div className="quiz-form-end">
            <span className="quiz-muted">Page {page + 1} sur {totalPages}</span>
            <button type="button" className="quiz-button light" disabled={page === 0} onClick={() => onPage(page - 1)}>
                Précédent
            </button>
            <button type="button" className="quiz-button light" disabled={page + 1 >= totalPages} onClick={() => onPage(page + 1)}>
                Suivant
            </button>
        </div>
    )
}
