import { useState } from 'react'
import { ArrowRight, Lock, Pencil, Plus } from 'lucide-react'
import quizService, { errorMessage } from '../services/quizService'
import useLoad from '../common/useLoad'
import Chips from '../common/Chips'
import ConfirmButton from '../common/ConfirmButton'
import Ring from '../common/Ring'
import SearchBox from '../common/SearchBox'
import Status, { Empty } from '../common/Status'
import normalize from '../common/normalize'
import toast from '../common/toast'
import { link } from '../common/router'
import { DIFFICULTIES } from './difficulties'
import QuizCard from './QuizCard'

export default function QuizList({ account, canManage, onEdit }) {
    const [difficulty, setDifficulty] = useState('')
    const [text, setText] = useState('')
    const [message, setMessage] = useState('')
    const { data, error, reload } = useLoad(async () => {
        const [quizzes, courses, mine] = await Promise.all([
            quizService.list(difficulty),
            quizService.courses().catch(() => []), // MS3 arrêté : les quiz restent utilisables
            canManage ? null : quizService.results(account.id),
        ])
        return { quizzes, courses, scores: Object.fromEntries((mine?.results ?? []).map((r) => [r.quizId, r])) }
    }, difficulty)

    const courseOf = (quiz) => data.courses.find((c) => c.id === quiz.courseId)
    const shown = data?.quizzes
        .filter((q) => normalize(`${q.title} ${courseOf(q)?.title ?? ''}`).includes(normalize(text)))
        // les quiz à faire d'abord
        .sort((a, b) => Boolean(data.scores[a.id]) - Boolean(data.scores[b.id]))

    const remove = async (id) => {
        setMessage('')
        try {
            await quizService.remove(id)
            toast('Quiz supprimé')
            reload()
        } catch (e) {
            setMessage(errorMessage(e))
        }
    }

    return (
        <section>
            <div className="quiz-title-row">
                <h1>{canManage ? 'Gérer les quiz' : 'Quiz disponibles'}</h1>
                {canManage && <a className="quiz-button" href={link('quiz', 'new')}><Plus size={18} /> Nouveau quiz</a>}
            </div>

            <div className="toolbar">
                <SearchBox label="Rechercher un quiz ou un cours" value={text} onChange={setText} />
                <Chips label="Filtrer par difficulté" options={{ '': 'Tous', ...DIFFICULTIES }} value={difficulty} onChange={setDifficulty} />
            </div>

            {message && <p className="quiz-message" role="alert">{message}</p>}
            <Status error={error} data={data} cards />
            {shown?.length === 0 && <Empty>Aucun quiz trouvé.</Empty>}

            <ul className="card-grid">
                {shown?.map((quiz, i) => (
                    <QuizCard key={quiz.id} quiz={quiz} index={i} course={courseOf(quiz)}>
                        {canManage
                            ? <Manage quiz={quiz} onEdit={onEdit} onRemove={remove} />
                            : <Play quiz={quiz} result={data.scores[quiz.id]} />}
                    </QuizCard>
                ))}
            </ul>
        </section>
    )
}

function Manage({ quiz, onEdit, onRemove }) {
    if (quiz.answered) return <span className="lock-note"><Lock size={14} /> Déjà passé par un étudiant</span>
    if (!quiz.canEdit) return <span className="lock-note"><Lock size={14} /> Créé par une autre personne</span>
    return (
        <>
            <button type="button" className="quiz-button light" onClick={() => onEdit(quiz.id)}><Pencil size={16} /> Modifier</button>
            <ConfirmButton question={`Supprimer « ${quiz.title} » ?`} onConfirm={() => onRemove(quiz.id)} />
        </>
    )
}

function Play({ quiz, result }) {
    if (!result) {
        return <a className="quiz-button" href={link('quiz', quiz.id)}>Commencer <ArrowRight className="move" size={16} /></a>
    }
    return (
        <>
            <Ring score={result.score} passed={result.passed} size={52} />
            <span className={`quiz-score ${result.passed ? 'ok' : 'ko'}`}>{result.passed ? 'Réussi' : 'Échoué'}</span>
        </>
    )
}
