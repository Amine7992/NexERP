const STORAGE_KEY = 'nexerp.refreshToken'

/**
 * The backend issues the refresh token as a plain JSON field, not an
 * httpOnly cookie, so it has to live somewhere client-side to survive a
 * page reload. localStorage is the pragmatic choice for now (accepted
 * XSS trade-off of any token kept reachable from JS); moving refresh
 * issuance to an httpOnly cookie is a backend change, not a frontend one,
 * and can replace this without touching the rest of the auth flow.
 */
export const refreshTokenStorage = {
  get(): string | null {
    return localStorage.getItem(STORAGE_KEY)
  },
  set(token: string): void {
    localStorage.setItem(STORAGE_KEY, token)
  },
  clear(): void {
    localStorage.removeItem(STORAGE_KEY)
  },
}
