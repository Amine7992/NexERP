import axios from 'axios'

export const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_URL ?? 'http://localhost:8080/api/v1',
  withCredentials: false,
})

export interface ApiErrorResponse {
  timestamp: string
  status: number
  code: string
  message: string
  errors: string[]
}
