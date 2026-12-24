export const courseName = (courses, id) =>
    courses?.find((c) => c.id === id)?.title ?? `Cours n° ${id}`

export const plural = (n, word) => `${n} ${word}${n > 1 ? 's' : ''}`

export const number = (n) => n.toLocaleString('fr-FR', { maximumFractionDigits: 1 })

export const rating = (value, count) =>
    (count ? `${number(value)} / 5 (${count} avis)` : 'Pas encore noté')

export const DAYS = {
    MONDAY: 'Lundi',
    TUESDAY: 'Mardi',
    WEDNESDAY: 'Mercredi',
    THURSDAY: 'Jeudi',
    FRIDAY: 'Vendredi',
    SATURDAY: 'Samedi',
    SUNDAY: 'Dimanche',
}

export const ROLES = { STUDENT: 'Étudiant', TEACHER: 'Enseignant', ADMIN: 'Administrateur' }
