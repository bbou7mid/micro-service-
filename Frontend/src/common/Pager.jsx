import { ChevronLeft, ChevronRight } from 'lucide-react'

export default function Pager({ page, totalPages, onPage }) {
    if (!(totalPages > 1)) return null
    return (
        <nav className="pager" aria-label="Pages">
            <button type="button" className="quiz-button light" disabled={page === 0} onClick={() => onPage(page - 1)}>
                <ChevronLeft size={16} /> Précédent
            </button>
            <span className="quiz-muted">Page {page + 1} sur {totalPages}</span>
            <button type="button" className="quiz-button light" disabled={page + 1 >= totalPages} onClick={() => onPage(page + 1)}>
                Suivant <ChevronRight size={16} />
            </button>
        </nav>
    )
}
