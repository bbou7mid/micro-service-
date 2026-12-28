import { CircleHelp, Clock } from 'lucide-react'
import Cover from '../courses/Cover'
import { DIFFICULTIES } from './difficulties'

// children : ce que la personne peut faire avec ce quiz.
export default function QuizCard({ quiz, course, index = 0, children }) {
    return (
        <li className="card quiz-card rise" style={{ '--i': index }}>
            <div className="quiz-card-head">
                <Cover module={course?.moduleName} small />
                <span className={`quiz-level ${quiz.difficulty.toLowerCase()}`}>{DIFFICULTIES[quiz.difficulty]}</span>
            </div>
            <h3 className="card-title">{quiz.title}</h3>
            <p className="card-text">{course?.title ?? 'Cours non disponible'}</p>
            <p className="quiz-meta">
                <span><Clock size={14} /> {quiz.durationMin} min</span>
                <span><CircleHelp size={14} /> {quiz.questionCount} question{quiz.questionCount > 1 && 's'}</span>
            </p>
            <div className="quiz-card-foot">{children}</div>
        </li>
    )
}
