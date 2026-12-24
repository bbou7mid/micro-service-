import axios from 'axios'
import authService from './authService'

// Tous les appels passent par la passerelle (/api) avec le jeton de MS1.
const api = axios.create({ baseURL: '/api' })

api.interceptors.request.use((config) => {
    config.headers.Authorization = `Bearer ${authService.getToken()}`
    return config
})

const quizService = {

    async list(difficulty) {
        const { data } = await api.get('/quizzes', {
            params: difficulty ? { difficulty } : {},
        })
        return data
    },

    async get(id) {
        return (await api.get(`/quizzes/${id}`)).data
    },

    async create(quiz) {
        return (await api.post('/quizzes', quiz)).data
    },

    async update(id, quiz) {
        return (await api.put(`/quizzes/${id}`, quiz)).data
    },

    async remove(id) {
        await api.delete(`/quizzes/${id}`)
    },

    async submit(id, answers) {
        return (await api.post(`/quizzes/${id}/attempts`, { answers })).data
    },

    // MS5 répond 404 quand l'étudiant n'a encore aucun résultat.
    async results(studentId) {
        try {
            return (await api.get(`/students/${studentId}/results`)).data
        } catch (error) {
            if (error.response?.status === 404) {
                return { averageScore: 0, results: [] }
            }
            throw error
        }
    },

    async courses() {
        const { data } = await api.get('/courses', { params: { size: 100 } })
        return data.content
    },

}

const MESSAGES = {
    'Course not found': "Ce cours n'existe pas.",
    'Time limit exceeded': 'Le temps est écoulé : votre réponse est refusée.',
    'Student has already attempted this quiz': 'Vous avez déjà répondu à ce quiz.',
    'This quiz already has attempts and cannot be changed':
        'Un étudiant a déjà répondu : ce quiz ne peut plus être changé.',
    'Only the author or an ADMIN can change this quiz':
        "Seul l'auteur du quiz ou un administrateur peut le changer.",
}

export function errorMessage(error) {
    const data = error.response?.data
    if (MESSAGES[data?.message]) {
        return MESSAGES[data.message]
    }
    switch (error.response?.status) {
        case 400: return data?.fieldErrors?.[0]?.message || data?.message || 'Vérifiez les informations saisies.'
        case 401: return 'Votre session a expiré. Reconnectez-vous.'
        case 403: return "Vous n'avez pas le droit de faire cette action."
        case 404: return "Ce quiz n'existe plus."
        default: return 'Service indisponible. Vérifiez que le backend est démarré.'
    }
}

export default quizService
