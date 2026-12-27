import { createRemoteJWKSet, errors, jwtVerify } from 'jose'
import { forbidden, unauthorized, unavailable } from './errors.js'

const ROLES = ['ADMIN', 'TEACHER', 'STUDENT']

function roleOf(claims) {
  if (typeof claims.role === 'string') return claims.role.toUpperCase()
  const roles = claims.realm_access?.roles
  if (!Array.isArray(roles)) return null
  return ROLES.find((role) => roles.some((r) => String(r).toUpperCase() === role)) ?? null
}

/** Verifie la signature du jeton (Keycloak RS256, ou cle partagee HS256) et en lit l'utilisateur. */
export function createAuthenticator({ keycloak, issuer, jwksUri, secret }) {
  const key = keycloak
    ? createRemoteJWKSet(new URL(jwksUri), { timeoutDuration: 3000 })
    : new TextEncoder().encode(secret)
  const options = {
    algorithms: [keycloak ? 'RS256' : 'HS256'],
    requiredClaims: ['exp'],
    clockTolerance: 60,
    ...(keycloak ? { issuer } : {}),
  }

  return async function authenticate(authorization) {
    const token = /^Bearer +(\S+)$/i.exec(authorization ?? '')?.[1]
    if (!token) throw unauthorized('Authentication required')
    try {
      const { payload } = await jwtVerify(token, key, options)
      return { userId: Number.isInteger(payload.accountId) ? payload.accountId : null, role: roleOf(payload) }
    } catch (e) {
      // Keycloak injoignable : ce n'est pas la faute du jeton
      if (e instanceof errors.JWKSTimeout || !(e instanceof errors.JOSEError)) {
        throw unavailable('Authentication service is unavailable')
      }
      throw unauthorized('Invalid token')
    }
  }
}

export function requireAccount(user) {
  if (user.userId === null || user.role === null) throw forbidden('The token carries no PeerLearn account')
}
