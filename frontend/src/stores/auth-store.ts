import { create } from 'zustand'
import { decodeAccessToken } from '@/lib/jwt'
import { refreshTokenStorage } from '@/lib/refresh-token-storage'

export interface AuthUser {
  id: string
  email: string
  permissions: string[]
}

interface AuthState {
  accessToken: string | null
  user: AuthUser | null
  /** 'idle' until the initial silent-refresh-on-load attempt resolves. */
  status: 'idle' | 'authenticated' | 'unauthenticated'
  setSession: (accessToken: string, refreshToken: string) => void
  clearSession: () => void
  hasPermission: (code: string) => boolean
}

export const useAuthStore = create<AuthState>((set, get) => ({
  accessToken: null,
  user: null,
  status: 'idle',

  setSession: (accessToken, refreshToken) => {
    const claims = decodeAccessToken(accessToken)
    refreshTokenStorage.set(refreshToken)
    set({
      accessToken,
      user: claims ? { id: claims.sub, email: claims.email, permissions: claims.perms } : null,
      status: 'authenticated',
    })
  },

  clearSession: () => {
    refreshTokenStorage.clear()
    set({ accessToken: null, user: null, status: 'unauthenticated' })
  },

  hasPermission: (code) => get().user?.permissions.includes(code) ?? false,
}))
