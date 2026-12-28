import { useSyncExternalStore } from 'react'

// Adresse de la page dans l'URL : #/cours, #/courses/4... Le bouton Retour du navigateur fonctionne.
const subscribe = (listener) => {
    window.addEventListener('hashchange', listener)
    return () => window.removeEventListener('hashchange', listener)
}

export const link = (space, target) => `#/${space}${target ? `/${target}` : ''}`

export const go = (space, target) => { window.location.hash = link(space, target) }

export function useRoute() {
    const hash = useSyncExternalStore(subscribe, () => window.location.hash)
    const [space = '', target = ''] = hash.replace(/^#\/?/, '').split('/')
    return { space, target }
}
