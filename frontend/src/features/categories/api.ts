import { apiClient } from '@/lib/api-client'
import type { CategoryResponse } from './types'

export async function listCategories(): Promise<CategoryResponse[]> {
  const { data } = await apiClient.get<CategoryResponse[]>('/categories')
  return data
}

export interface CategoryPayload {
  name: string
  description: string | null
  parentId: string | null
}

export async function createCategory(payload: CategoryPayload): Promise<CategoryResponse> {
  const { data } = await apiClient.post<CategoryResponse>('/categories', payload)
  return data
}

export async function updateCategory(id: string, payload: CategoryPayload): Promise<CategoryResponse> {
  const { data } = await apiClient.put<CategoryResponse>(`/categories/${id}`, payload)
  return data
}

export async function deleteCategory(id: string): Promise<void> {
  await apiClient.delete(`/categories/${id}`)
}
