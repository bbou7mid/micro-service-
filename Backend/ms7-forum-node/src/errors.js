/** Erreur prevue : le client recoit ce code et ce message. */
export class HttpError extends Error {
  constructor(status, message, fieldErrors) {
    super(message)
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

export const badRequest = (message, fieldErrors) => new HttpError(400, message, fieldErrors)
export const unauthorized = (message) => new HttpError(401, message)
export const forbidden = (message) => new HttpError(403, message)
export const notFound = (message) => new HttpError(404, message)
export const conflict = (message) => new HttpError(409, message)
export const unavailable = (message) => new HttpError(503, message)
