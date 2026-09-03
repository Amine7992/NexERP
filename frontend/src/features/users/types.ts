export type UserStatus = 'ACTIVE' | 'INACTIVE' | 'LOCKED'

export interface UserResponse {
  id: string
  email: string
  firstName: string
  lastName: string
  status: UserStatus
  lastLoginAt: string | null
  createdAt: string
  roles: string[]
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}
