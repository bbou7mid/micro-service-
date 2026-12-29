import api, { errorText } from './api'

const LAST = 11 // messages envoyés : assez pour suivre la conversation

const assistantService = {
    // { answer, ai, reason, services }
    async ask(messages) {
        const recent = messages.slice(-LAST).map(({ role, content }) => ({ role, content: content.slice(0, 4000) }))
        return (await api.post('/ai/chat', { messages: recent })).data
    },
}

export const errorMessage = (error) => errorText(error, {
    429: 'Vous avez posé beaucoup de questions. Attendez une minute, puis réessayez.',
    503: "L'assistant est arrêté. Réessayez plus tard.",
})

export default assistantService
