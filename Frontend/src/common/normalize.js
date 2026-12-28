// Pour chercher sans tenir compte des majuscules ni des accents.
export default function normalize(text) {
    return text.trim().toLowerCase().normalize('NFD').replace(/\p{Diacritic}/gu, '')
}
