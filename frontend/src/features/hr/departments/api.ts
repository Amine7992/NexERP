import { apiClient } from '@/lib/api-client'
import type { DepartmentResponse } from './types'

export async function listDepartments(): Promise<DepartmentResponse[]> {
  const { data } = await apiClient.get<DepartmentResponse[]>('/departments')
  return data
}

export interface DepartmentPayload {
  name: string
  description: string | null
}

export async function createDepartment(payload: DepartmentPayload): Promise<DepartmentResponse> {
  const { data } = await apiClient.post<DepartmentResponse>('/departments', payload)
  return data
}

export async function updateDepartment(id: string, payload: DepartmentPayload): Promise<DepartmentResponse> {
  const { data } = await apiClient.put<DepartmentResponse>(`/departments/${id}`, payload)
  return data
}
