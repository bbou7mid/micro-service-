import { useEffect, useState } from 'react'
import { Plus, Trash2 } from 'lucide-react'
import quizService, { errorMessage } from '../services/quizService'
import { Loading } from '../common/Status'
import { DIFFICULTIES } from './difficulties'

const emptyQuestion = () => ({ text: '', options: ['', ''], correct: null })

export default function QuizForm({ quizId, onCancel, onSaved }) {
    const [quiz, setQuiz] = useState(quizId ? null : {
        courseId: '', title: '', difficulty: 'EASY', durationMin: 10,
        questions: [emptyQuestion()],
    })
    const [courses, setCourses] = useState([])
    const [message, setMessage] = useState('')
    const [saving, setSaving] = useState(false)

    useEffect(() => {
        let active = true
        const fail = (error) => active && setMessage(errorMessage(error))

        quizService.courses().then((list) => active && setCourses(list)).catch(fail)

        if (quizId) {
            quizService.get(quizId).then((data) => active && setQuiz({
                ...data,
                // l'API ne renvoie jamais la bonne réponse : il faut la cocher de nouveau
                questions: data.questions.map((q) => ({ text: q.text, options: q.options, correct: null })),
            })).catch(fail)
        }
        return () => { active = false }
    }, [quizId])

    const setQuestion = (index, change) => setQuiz({
        ...quiz,
        questions: quiz.questions.map((q, i) => (i === index ? { ...q, ...change } : q)),
    })

    const removeOption = (index, option) => {
        const question = quiz.questions[index]
        let correct = question.correct
        if (correct === option) correct = null
        else if (correct > option) correct -= 1
        setQuestion(index, {
            options: question.options.filter((_, i) => i !== option),
            correct,
        })
    }

    const save = async (event) => {
        event.preventDefault()
        const missing = quiz.questions.findIndex((q) => q.correct === null)
        if (missing >= 0) {
            setMessage(`Cochez la bonne réponse de la question ${missing + 1}.`)
            return
        }

        const body = {
            courseId: Number(quiz.courseId),
            title: quiz.title.trim(),
            difficulty: quiz.difficulty,
            durationMin: Number(quiz.durationMin),
            questions: quiz.questions.map((q) => ({
                text: q.text, options: q.options, correctAnswer: q.options[q.correct],
            })),
        }
        setSaving(true)
        setMessage('')
        try {
            await (quizId ? quizService.update(quizId, body) : quizService.create(body))
            onSaved()
        } catch (error) {
            setMessage(errorMessage(error))
            setSaving(false)
        }
    }

    if (!quiz) {
        return message
            ? <p className="quiz-message" role="alert">{message}</p>
            : <Loading />
    }

    const knownCourse = courses.some((course) => course.id === Number(quiz.courseId))

    return (
        <form className="narrow" onSubmit={save}>
            <div className="quiz-title-row">
                <h1>{quizId ? 'Modifier le quiz' : 'Nouveau quiz'}</h1>
            </div>
            {quizId && (
                <p className="quiz-muted">Pour des raisons de sécurité, cochez de nouveau chaque bonne réponse.</p>
            )}

            <div className="quiz-fields">
                <label className="wide">
                    Titre
                    <input
                        value={quiz.title} maxLength={255} required
                        onChange={(e) => setQuiz({ ...quiz, title: e.target.value })}
                    />
                </label>
                <label>
                    Cours
                    <select
                        value={quiz.courseId} required
                        onChange={(e) => setQuiz({ ...quiz, courseId: e.target.value })}
                    >
                        <option value="">Choisir un cours</option>
                        {quiz.courseId && !knownCourse && (
                            <option value={quiz.courseId}>Cours n° {quiz.courseId}</option>
                        )}
                        {courses.map((course) => (
                            <option key={course.id} value={course.id}>{course.title}</option>
                        ))}
                    </select>
                </label>
                <label>
                    Difficulté
                    <select
                        value={quiz.difficulty}
                        onChange={(e) => setQuiz({ ...quiz, difficulty: e.target.value })}
                    >
                        {Object.entries(DIFFICULTIES).map(([key, label]) => (
                            <option key={key} value={key}>{label}</option>
                        ))}
                    </select>
                </label>
                <label>
                    Durée (minutes)
                    <input
                        type="number" min="1" value={quiz.durationMin} required
                        onChange={(e) => setQuiz({ ...quiz, durationMin: e.target.value })}
                    />
                </label>
            </div>

            {quiz.questions.map((question, index) => (
                <fieldset key={index} className="quiz-question">
                    <legend>Question {index + 1}</legend>
                    <input
                        aria-label={`Texte de la question ${index + 1}`}
                        placeholder="Écrivez la question"
                        value={question.text} required
                        onChange={(e) => setQuestion(index, { text: e.target.value })}
                    />
                    <p className="quiz-muted">Cochez la bonne réponse.</p>

                    {question.options.map((option, i) => (
                        <div key={i} className="quiz-edit-option">
                            <input
                                type="radio" name={`correct${index}`}
                                aria-label={`Le choix ${i + 1} est la bonne réponse`}
                                checked={question.correct === i}
                                onChange={() => setQuestion(index, { correct: i })}
                            />
                            <input
                                aria-label={`Choix ${i + 1} de la question ${index + 1}`}
                                placeholder={`Choix ${i + 1}`}
                                value={option} maxLength={255} required
                                onChange={(e) => setQuestion(index, {
                                    options: question.options.map((o, j) => (j === i ? e.target.value : o)),
                                })}
                            />
                            {question.options.length > 2 && (
                                <button
                                    type="button" className="quiz-icon"
                                    aria-label={`Retirer le choix ${i + 1}`}
                                    onClick={() => removeOption(index, i)}
                                >
                                    <Trash2 size={16} />
                                </button>
                            )}
                        </div>
                    ))}

                    <div className="quiz-actions">
                        <button
                            type="button" className="quiz-button light"
                            onClick={() => setQuestion(index, { options: [...question.options, ''] })}
                        >
                            <Plus size={16} /> Ajouter un choix
                        </button>
                        {quiz.questions.length > 1 && (
                            <button
                                type="button" className="quiz-button light danger"
                                onClick={() => setQuiz({
                                    ...quiz, questions: quiz.questions.filter((_, i) => i !== index),
                                })}
                            >
                                <Trash2 size={16} /> Retirer la question
                            </button>
                        )}
                    </div>
                </fieldset>
            ))}

            <button
                type="button" className="quiz-button light"
                onClick={() => setQuiz({ ...quiz, questions: [...quiz.questions, emptyQuestion()] })}
            >
                <Plus size={16} /> Ajouter une question
            </button>

            {message && <p className="quiz-message" role="alert">{message}</p>}

            <div className="quiz-form-end">
                <button type="button" className="quiz-button light" onClick={onCancel}>Annuler</button>
                <button type="submit" className="quiz-button" disabled={saving}>
                    {saving ? 'Enregistrement...' : 'Enregistrer le quiz'}
                </button>
            </div>
        </form>
    )
}
