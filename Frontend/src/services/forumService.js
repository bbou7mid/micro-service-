import axios from 'axios'
import { Client } from '@stomp/stompjs'
import authService from './authService'

// Tous les appels passent par la passerelle avec le jeton de connexion.
const api = axios.create({ baseURL: '/api' })

api.interceptors.request.use((config) => {
    config.headers.Authorization = `Bearer ${authService.getToken()}`
    return config
})

const forumService = {

    async courses() {
        const { data } = await api.get('/courses', { params: { size: 100 } })
        return data.content
    },

    async list(courseId, page = 0) {
        const { data } = await api.get('/forum/questions', {
            params: { page, ...(courseId ? { courseId } : {}) },
        })
        return data
    },

    async get(id) {
        return (await api.get(`/forum/questions/${id}`)).data
    },

    async ask(question) {
        return (await api.post('/forum/questions', question)).data
    },

    async answer(questionId, content) {
        return (await api.post(`/forum/questions/${questionId}/answers`, { content })).data
    },

    async vote(answerId) {
        return (await api.post(`/forum/answers/${answerId}/vote`)).data
    },

    async accept(answerId) {
        return (await api.patch(`/forum/answers/${answerId}/accept`)).data
    },

    async remove(questionId) {
        await api.delete(`/forum/questions/${questionId}`)
    },

    async messages(courseId) {
        return (await api.get(`/forum/chat/${courseId}/messages`)).data
    },

    // Ouvre le chat d'un cours. onStatus reçoit true (connecté) ou false (coupé).
    openChat(courseId, onMessage, onStatus) {
        const protocol = window.location.protocol === 'https:' ? 'wss' : 'ws'
        const client = new Client({
            brokerURL: `${protocol}://${window.location.host}/ws`,
            connectHeaders: { Authorization: `Bearer ${authService.getToken()}` },
            reconnectDelay: 3000,
            onConnect: () => {
                client.subscribe(`/topic/chat/${courseId}`, (frame) => onMessage(JSON.parse(frame.body)))
                onStatus(true)
            },
            onWebSocketClose: () => onStatus(false),
        })
        client.activate()

        return {
            send: (content) => client.publish({
                destination: `/app/chat/${courseId}`,
                headers: { 'content-type': 'application/json' },
                body: JSON.stringify({ content }),
            }),
            close: () => client.deactivate(),
        }
    },

}

export function errorMessage(error) {
    const data = error.response?.data
    switch (error.response?.status) {
        case 400: return data?.message?.startsWith('Course not found')
            ? "Ce cours n'existe pas."
            : 'Vérifiez les informations saisies.'
        case 401: return 'Votre session a expiré. Reconnectez-vous.'
        case 403: return "Vous n'avez pas le droit de faire cette action."
        case 404: return "Cette question ou cette réponse n'existe plus."
        case 409: return 'Vous avez déjà voté pour cette réponse.'
        default: return 'Service indisponible. Vérifiez que le backend est démarré.'
    }
}

export default forumService
