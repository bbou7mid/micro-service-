import { ArrowRight, Eye, FileText } from 'lucide-react'
import { plural } from '../common/format'
import { link } from '../common/router'
import Cover from './Cover'

export default function CourseCard({ course, index = 0 }) {
    return (
        <li className="card rise" style={{ '--i': index }}>
            <a className="card-link" href={link('courses', course.id)}>
                <Cover module={course.moduleName} />
                <span className="card-body">
                    <span className="card-tag">{course.moduleName}</span>
                    <strong className="card-title">{course.title}</strong>
                    <span className="card-text">{course.description.split('\n')[0]}</span>
                    <span className="card-foot">
                        <span><FileText size={14} /> {plural(course.resources.length, 'ressource')}</span>
                        <span><Eye size={14} /> {plural(course.viewsCount, 'vue')}</span>
                        <ArrowRight className="card-arrow" size={18} />
                    </span>
                </span>
            </a>
        </li>
    )
}
