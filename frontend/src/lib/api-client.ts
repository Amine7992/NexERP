import axios, { type AxiosError, type InternalAxiosRequestConfig } from 'axios'
import { useAuthStore } from '@/stores/auth-store'
import { refreshTokenStorage } from '@/lib/refresh-token-storage'

const API_BASE_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080/api/v1'

export interface ApiErrorResponse {
  timestamp: string
  status: number
  code: string
  message: string
  errors: string[]
}

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: false,
})

apiClient.interceptors.request.use((config) => {
  const token = useAuthStore.getState().accessToken
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

interface TokenResponse {
  accessToken: string
  refreshToken: string
}

// Concurrent 401s share one in-flight refresh instead of each firing their own.
let refreshPromise: Promise<string | null> | null = null

async function refreshAccessToken(): Promise<string | null> {
  const refreshToken = refreshTokenStorage.get()
  if (!refreshToken) return null

  try {
    // Plain axios, not `apiClient` - avoids this call re-entering the
    // response interceptor below on its own failure.
    const { data } = await axios.post<TokenResponse>(`${API_BASE_URL}/auth/refresh`, { refreshToken })
    useAuthStore.getState().setSession(data.accessToken, data.refreshToken)
    return data.accessToken
  } catch {
    useAuthStore.getState().clearSession()
    return null
  }
}

apiClient.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const original = error.config as (InternalAxiosRequestConfig & { _retry?: boolean }) | undefined
    const isAuthEndpoint = original?.url?.includes('/auth/login') || original?.url?.includes('/auth/refresh')

    if (error.response?.status === 401 && original && !original._retry && !isAuthEndpoint) {
      original._retry = true
      refreshPromise ??= refreshAccessToken().finally(() => {
        refreshPromise = null
      })
      const newAccessToken = await refreshPromise
      if (newAccessToken) {
        original.headers.set('Authorization', `Bearer ${newAccessToken}`)
        return apiClient(original)
      }
    }

    return Promise.reject(error)
  },
)

/** Called once on app start to restore a session from the persisted refresh token. */
export async function bootstrapSession(): Promise<void> {
  const token = await refreshAccessToken()
  if (!token) {
    useAuthStore.setState({ status: 'unauthenticated' })
  }
}
