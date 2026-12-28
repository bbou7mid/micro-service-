// MS7 envoie des dates UTC sans indiquer le fuseau.
export const date = (value) => new Date(`${value}Z`).toLocaleString('fr-FR', {
    day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit',
})
