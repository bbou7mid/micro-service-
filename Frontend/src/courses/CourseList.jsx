import { useState } from 'react'
import { Eye, FileText, Plus } from 'lucide-react'
import api from '../services/api'
import useLoad from '../common/useLoad'
import Status from '../common/Status'
import Pager from '../common/Pager'
import { plural } from '../common/format'

export default function CourseList({ modules, canManage, onOpen, onCreate }) {
    const [text, setText] = useState('')
    const [search, setSearch] = useState({ keyword: '', page: 0 })
    const [popular, setPopular] = useState(false)
    const { data, error } = useLoad(async () => {
        if (popular) {
            return { content: (await api.get('/courses/popular', { params: { limit: 10 } })).data }
        }
        return (await api.get('/courses', { params: search })).data
    }, JSON.stringify([popular, search]))

    const submit = (event) => {
        event.preventDefault()
        setPopular(false)
        setSearch({ keyword: text.trim(), page: 0 })
    }

    return (
        <section>
            <div className="quiz-title-row">
                <h1>Cours</h1>
                <select
                    aria-label="Ordre des cours"
                    value={popular ? 'popular' : 'all'}
                    onChange={(e) => setPopular(e.target.value === 'popular')}
                >
                    <option value="all">Tous les cours</option>
                    <option value="popular">Les plus consultés</option>
                </select>
                {canManage && (
                    <button type="button" className="quiz-button" onClick={onCreate}>
                        <Plus size={18} /> Nouveau cours
                    </button>
                )}
            </div>

            <form className="space-search" role="search" onSubmit={submit}>
                <input
                    type="search"
                    aria-label="Rechercher un cours"
                    placeholder="Rechercher un cours"
                    value={text}
                    onChange={(e) => setText(e.target.value)}
                />
                <button type="submit" className="quiz-button light">Rechercher</button>
            </form>

            <Status error={error} data={data?.content} empty="Aucun cours trouvé." />
            <ul className="quiz-list">
                {data?.content.map((course) => (
                    <li key={course.id} className="quiz-row">
                        <div className="quiz-row-text">
                            <button type="button" className="space-open" onClick={() => onOpen(course.id)}>
                                {course.title}
                            </button>
                            <p className="quiz-meta">
                                <span>{modules?.find((m) => m.id === course.moduleId)?.name}</span>
                                <span><FileText size={14} /> {plural(course.resources.length, 'ressource')}</span>
                                <span><Eye size={14} /> {plural(course.viewsCount, 'vue')}</span>
                            </p>
                        </div>
                    </li>
                ))}
            </ul>
            {!popular && (
                <Pager page={search.page} totalPages={data?.totalPages} onPage={(page) => setSearch({ ...search, page })} />
            )}
        </section>
    )
}
