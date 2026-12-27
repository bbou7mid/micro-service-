import { badRequest } from './errors.js'

/** Verifie des textes obligatoires : { title: 200 } = 200 caracteres au maximum. */
export function checkBody(body, limits, { courseId = false } = {}) {
  if (body === null || typeof body !== 'object' || Array.isArray(body)) throw badRequest('Invalid request body')
  const problems = []
  const clean = {}
  for (const [field, max] of Object.entries(limits)) {
    const value = body[field]
    if (value !== undefined && value !== null && typeof value !== 'string') throw badRequest('Invalid request body')
    if (!value?.trim()) problems.push({ field, message: 'must not be blank' })
    else if (value.length > max) problems.push({ field, message: `size must be between 0 and ${max}` })
    else clean[field] = value.trim()
  }
  if (courseId) {
    const value = body.courseId
    if (value === undefined || value === null || value === '') {
      problems.push({ field: 'courseId', message: 'must not be null' })
    } else {
      const number = typeof value === 'string' || typeof value === 'number' ? Number(value) : NaN
      if (!Number.isSafeInteger(number)) throw badRequest('Invalid request body')
      if (number <= 0) problems.push({ field: 'courseId', message: 'must be greater than 0' })
      clean.courseId = number
    }
  }
  if (problems.length) throw badRequest('Validation failed', problems)
  return clean
}

/** Lit un nombre entier de l'URL. */
export function integer(value, name, { fallback, min = Number.MIN_SAFE_INTEGER, max = Number.MAX_SAFE_INTEGER } = {}) {
  if (value === undefined || value === '') return fallback
  const number = typeof value === 'string' && /^-?\d+$/.test(value) ? Number(value) : NaN
  if (!(number >= min && number <= max)) throw badRequest(`Invalid value for parameter '${name}'`)
  return number
}
