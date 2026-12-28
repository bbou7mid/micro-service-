import { useState } from 'react'
import { Plus } from 'lucide-react'
import { allCourses } from '../services/api'
import Chips from '../common/Chips'
import SearchBox from '../common/SearchBox'
import Status, { Empty } from '../common/Status'
import normalize from '../common/normalize'
import useLoad from '../common/useLoad'
import { link } from '../common/router'
import CourseCard from './CourseCard'

export default function CourseList({ canManage }) {
    const [text, setText] = useState('')
    const [module, setModule] = useState('')
    const [popular, setPopular] = useState(false)
    const { data, error } = useLoad(allCourses)

    const modules = [...new Set(data?.map((c) => c.moduleName))].filter(Boolean).sort()
    const shown = data
        ?.filter((c) => (!module || c.moduleName === module) && normalize(`${c.title} ${c.description}`).includes(normalize(text)))
        .sort((a, b) => (popular ? b.viewsCount - a.viewsCount : a.title.localeCompare(b.title, 'fr')))

    return (
        <section>
            <div className="quiz-title-row">
                <h1>Cours</h1>
                <select
                    aria-label="Ordre des cours"
                    value={popular ? 'popular' : 'title'}
                    onChange={(e) => setPopular(e.target.value === 'popular')}
                >
                    <option value="title">Ordre alphabétique</option>
                    <option value="popular">Les plus consultés</option>
                </select>
                {canManage && <a className="quiz-button" href={link('courses', 'new')}><Plus size={18} /> Nouveau cours</a>}
            </div>

            <div className="toolbar">
                <SearchBox label="Rechercher un cours" value={text} onChange={setText} />
                {modules.length > 1 && (
                    <Chips
                        label="Filtrer par module"
                        options={{ '': 'Tous', ...Object.fromEntries(modules.map((m) => [m, m])) }}
                        value={module}
                        onChange={setModule}
                    />
                )}
            </div>

            <Status error={error} data={data} cards />
            {shown?.length === 0 && <Empty>Aucun cours trouvé.</Empty>}
            <ul className="card-grid">
                {shown?.map((course, i) => <CourseCard key={course.id} course={course} index={i} />)}
            </ul>
        </section>
    )
}
