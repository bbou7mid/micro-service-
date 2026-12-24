import axios from 'axios'
import authService from './authService'

// Tous les appels passent par la passerelle (/api) avec le jeton de connexion.
const api = axios.create({ baseURL: '/api' })

api.interceptors.request.use((config) => {
    config.headers.Authorization = `Bearer ${authService.getToken()}`
    return config
})

export async function allCourses() {
    const { data } = await api.get('/courses', { params: { size: 100 } })
    return data.content
}

// Rend null au lieu d'une erreur quand l'élément n'existe pas (404).
export async function getOrNull(url) {
    try {
        return (await api.get(url)).data
    } catch (error) {
        if (error.response?.status === 404) return null
        throw error
    }
}

// messages : textes propres à la page, par code d'erreur.
export function errorText(error, messages = {}) {
    const status = error.response?.status
    if (messages[status]) return messages[status]
    switch (status) {
        case 400: return 'Vérifiez les informations saisies.'
        case 401: return 'Votre session a expiré. Reconnectez-vous.'
        case 403: return "Vous n'avez pas le droit de faire cette action."
        case 404: return "Cet élément n'existe plus."
        case 409: return 'Cette action est impossible dans l\'état actuel.'
        default: return 'Service indisponible. Vérifiez que le backend est démarré.'
    }
}

export default api
