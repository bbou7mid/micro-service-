
import axios from 'axios'

const API_URL = '/api/auth'

const authService = {

    async login(email, password) {
        const response = await axios.post(`${API_URL}/login`, {
            email,
            password,
        })

        return response.data
    },

    async register(fullName, email, password) {
        const response = await axios.post(`${API_URL}/register`, {
            fullName,
            email,
            password,
            role: 'STUDENT',
        })

        return response.data
    },

    // Répond toujours pareil, que l'adresse existe ou non.
    async forgotPassword(email) {
        await axios.post(`${API_URL}/password/forgot`, { email })
    },

    async resetPassword(email, code, password) {
        await axios.post(`${API_URL}/password/reset`, { email, code, password })
    },

    saveSession(data, rememberMe = false) {
        this.logout()

        const storage = rememberMe ? localStorage : sessionStorage

        storage.setItem('accessToken', data.accessToken)
        storage.setItem('account', JSON.stringify(data.account))
        if (data.idToken) storage.setItem('idToken', data.idToken)
    },

    getToken() {
        return localStorage.getItem('accessToken')
            || sessionStorage.getItem('accessToken')
    },

    getAccount() {
        const account = localStorage.getItem('account')
            || sessionStorage.getItem('account')

        return account ? JSON.parse(account) : null
    },

    async getCurrentUser() {
        const response = await axios.get(`${API_URL}/me`, {
            headers: {
                Authorization: `Bearer ${this.getToken()}`,
            },
        })

        return response.data
    },

    isAuthenticated() {
        return Boolean(this.getToken())
    },

    logout() {
        localStorage.removeItem('accessToken')
        localStorage.removeItem('account')

        sessionStorage.removeItem('accessToken')
        sessionStorage.removeItem('account')
        sessionStorage.removeItem('idToken')
    },

}

export default authService
