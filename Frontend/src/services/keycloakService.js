// Connexion sur la page de Keycloak (OpenID Connect, code + PKCE).
const REALM = `${import.meta.env.VITE_KEYCLOAK_URL || 'http://localhost:8180'}/realms/peerlearn/protocol/openid-connect`
const CLIENT = 'peerlearn-app'
const redirectUri = () => `${window.location.origin}/`

const base64Url = (bytes) => btoa(String.fromCharCode(...bytes))
    .replaceAll('+', '-').replaceAll('/', '_').replaceAll('=', '')
const random = () => base64Url(crypto.getRandomValues(new Uint8Array(32)))

// Lu une seule fois : un code Keycloak ne sert qu'une fois.
let returned = null

const keycloakService = {

    async login() {
        const verifier = random()
        const state = random()
        sessionStorage.setItem('kcVerifier', verifier)
        sessionStorage.setItem('kcState', state)
        const hash = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(verifier))
        window.location.assign(`${REALM}/auth?${new URLSearchParams({
            client_id: CLIENT,
            redirect_uri: redirectUri(),
            response_type: 'code',
            scope: 'openid',
            state,
            code_challenge: base64Url(new Uint8Array(hash)),
            code_challenge_method: 'S256',
        })}`)
    },

    // Au retour de Keycloak, donne les jetons ; sinon null.
    finishLogin() {
        returned ??= this.exchangeCode()
        return returned
    },

    async exchangeCode() {
        const params = new URLSearchParams(window.location.search)
        const verifier = sessionStorage.getItem('kcVerifier')
        const state = sessionStorage.getItem('kcState')
        sessionStorage.removeItem('kcVerifier')
        sessionStorage.removeItem('kcState')
        if (!params.has('state')) return null

        window.history.replaceState({}, '', window.location.pathname)
        if (!params.has('code') || !verifier || params.get('state') !== state) {
            throw new Error('Connexion Keycloak refusée')
        }
        const response = await fetch(`${REALM}/token`, {
            method: 'POST',
            body: new URLSearchParams({
                grant_type: 'authorization_code',
                client_id: CLIENT,
                redirect_uri: redirectUri(),
                code: params.get('code'),
                code_verifier: verifier,
            }),
        })
        if (!response.ok) throw new Error('Connexion Keycloak refusée')
        const { access_token: accessToken, id_token: idToken } = await response.json()
        return { accessToken, idToken }
    },

    logout(idToken) {
        window.location.assign(`${REALM}/logout?${new URLSearchParams({
            client_id: CLIENT,
            id_token_hint: idToken,
            post_logout_redirect_uri: redirectUri(),
        })}`)
    },

}

export default keycloakService
