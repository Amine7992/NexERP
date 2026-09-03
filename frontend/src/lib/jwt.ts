export interface AccessTokenClaims {
  sub: string
  email: string
  perms: string[]
  iat: number
  exp: number
}

/**
 * Decodes the JWT payload for client-side UI hints only (e.g. hiding a
 * button the user has no permission for). This never verifies the
 * signature - the backend is the only real authority on what a token
 * grants, and re-checks every request regardless of what the UI shows.
 */
export function decodeAccessToken(token: string): AccessTokenClaims | null {
  try {
    const payload = token.split('.')[1]
    if (!payload) return null
    const json = atob(payload.replace(/-/g, '+').replace(/_/g, '/'))
    return JSON.parse(json) as AccessTokenClaims
  } catch {
    return null
  }
}

export function isExpired(claims: AccessTokenClaims): boolean {
  return claims.exp * 1000 <= Date.now()
}
