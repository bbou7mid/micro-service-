import api from './api'

const notificationService = {
    // { unread, items: [{ id, type, title, text, link, createdAt, read }] }
    async last() {
        return (await api.get('/notifications')).data
    },
    async read(id) {
        await api.post(`/notifications/${encodeURIComponent(id)}/read`)
    },
    async readAll() {
        await api.post('/notifications/read-all')
    },
}

export default notificationService
