import { apiClient } from '@/lib/api-client'
import type { PageResponse, UserResponse } from './types'

export interface ListUsersParams {
  page: number
  size: number
  search?: string
}

export async function listUsers(params: ListUsersParams): Promise<PageResponse<UserResponse>> {
  const { data } = await apiClient.get<PageResponse<UserResponse>>('/users', { params })
  return data
}
