import { useEffect, useState } from 'react'
import { Clock, HelpCircle, Pencil, Plus, Trash2 } from 'lucide-react'
import quizService, { errorMessage } from '../services/quizService'
import { DIFFICULTIES } from './difficulties'

export default function QuizList({ account, canManage, onTake, onCreate, onEdit }) {
    const [quizzes, setQuizzes] = useState(null)
    const [scores, setScores] = useState({})
    const [difficulty, setDifficulty] = useState('')
    const [toDelete, setToDelete] = useState(null)
    const [message, setMessage] = useState('')

    useEffect(() => {
        let active = true

        Promise.all([
            quizService.list(difficulty),
            canManage ? null : quizService.results(account.id),
        ]).then(([list, mine]) => {
            if (!active) return
            setQuizzes(list)
            setScores(Object.fromEntries(
                (mine?.results ?? []).map((r) => [r.quizId, r])
            ))
        }).catch((error) => {
            if (!active) return
            setQuizzes([])
            setMessage(errorMessage(error))
        })

        return () => { active = false }
    }, [difficulty, canManage, account.id])

    const remove = async (id) => {
        setMessage('')
        try {
            await quizService.remove(id)
            setQuizzes((list) => list.filter((quiz) => quiz.id !== id))
        } catch (error) {
            setMessage(errorMessage(error))
        } finally {
            setToDelete(null)
        }
    }

    return (
        <section>
            <div className="quiz-title-row">
                <h1>{canManage ? 'Gérer les quiz' : 'Quiz disponibles'}</h1>

                <select
                    aria-label="Filtrer par difficulté"
                    value={difficulty}
                    onChange={(e) => setDifficulty(e.target.value)}
                >
                    <option value="">Toutes les difficultés</option>
                    {Object.entries(DIFFICULTIES).map(([key, label]) => (
                        <option key={key} value={key}>{label}</option>
                    ))}
                </select>

                {canManage && (
                    <button type="button" className="quiz-button" onClick={onCreate}>
                        <Plus size={18} /> Nouveau quiz
                    </button>
                )}
            </div>

            {message && <p className="quiz-message" role="alert">{message}</p>}
            {!quizzes && <p className="quiz-muted">Chargement...</p>}
            {quizzes?.length === 0 && !message && (
                <p className="quiz-muted">Aucun quiz pour le moment.</p>
            )}

            <ul className="quiz-list">
                {quizzes?.map((quiz) => (
                    <li key={quiz.id} className="quiz-row">
                        <div className="quiz-row-text">
                            <h2>{quiz.title}</h2>
                            <p className="quiz-meta">
                                <span className={`quiz-level ${quiz.difficulty.toLowerCase()}`}>
                                    {DIFFICULTIES[quiz.difficulty]}
                                </span>
                                <span><Clock size={14} /> {quiz.durationMin} min</span>
                                <span><HelpCircle size={14} /> {quiz.questionCount} question{quiz.questionCount > 1 && 's'}</span>
                            </p>
                        </div>

                        {quiz.canEdit && quiz.answered && (
                            <span className="quiz-muted">Déjà passé par un étudiant</span>
                        )}

                        {quiz.canEdit && !quiz.answered && toDelete !== quiz.id && (
                            <div className="quiz-actions">
                                <button type="button" className="quiz-button light" onClick={() => onEdit(quiz.id)}>
                                    <Pencil size={16} /> Modifier
                                </button>
                                <button type="button" className="quiz-button light danger" onClick={() => setToDelete(quiz.id)}>
                                    <Trash2 size={16} /> Supprimer
                                </button>
                            </div>
                        )}

                        {quiz.canEdit && !quiz.answered && toDelete === quiz.id && (
                            <div className="quiz-actions">
                                <span>Supprimer ce quiz ?</span>
                                <button type="button" className="quiz-button danger-full" onClick={() => remove(quiz.id)}>
                                    Oui, supprimer
                                </button>
                                <button type="button" className="quiz-button light" onClick={() => setToDelete(null)}>
                                    Annuler
                                </button>
                            </div>
                        )}

                        {!canManage && (scores[quiz.id] ? (
                            <span className={`quiz-score ${scores[quiz.id].passed ? 'ok' : 'ko'}`}>
                                {scores[quiz.id].score} % · {scores[quiz.id].passed ? 'Réussi' : 'Échoué'}
                            </span>
                        ) : (
                            <button type="button" className="quiz-button" onClick={() => onTake(quiz.id)}>
                                Commencer
                            </button>
                        ))}
                    </li>
                ))}
            </ul>
        </section>
    )
}
