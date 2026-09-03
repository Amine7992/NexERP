import { apiClient } from '@/lib/api-client'
import type { PageResponse } from '@/lib/types'
import type { EmployeeResponse, EmployeeStatus } from './types'

export interface ListEmployeesParams {
  page: number
  size: number
  search?: string
  departmentId?: string
  positionId?: string
  status?: EmployeeStatus
}

export async function listEmployees(params: ListEmployeesParams): Promise<PageResponse<EmployeeResponse>> {
  const { data } = await apiClient.get<PageResponse<EmployeeResponse>>('/employees', { params })
  return data
}

export async function getMyEmployeeProfile(): Promise<EmployeeResponse> {
  const { data } = await apiClient.get<EmployeeResponse>('/employees/me')
  return data
}

export interface CreateEmployeePayload {
  firstName: string
  lastName: string
  email: string | null
  phone: string | null
  departmentId: string | null
  positionId: string | null
  hireDate: string
}

export interface UpdateEmployeePayload {
  firstName: string
  lastName: string
  email: string | null
  phone: string | null
  departmentId: string | null
  positionId: string | null
  status: EmployeeStatus
  terminationDate: string | null
}

export async function createEmployee(payload: CreateEmployeePayload): Promise<EmployeeResponse> {
  const { data } = await apiClient.post<EmployeeResponse>('/employees', payload)
  return data
}

export async function updateEmployee(id: string, payload: UpdateEmployeePayload): Promise<EmployeeResponse> {
  const { data } = await apiClient.put<EmployeeResponse>(`/employees/${id}`, payload)
  return data
}

export async function assignEmployeeUser(id: string, userId: string | null): Promise<EmployeeResponse> {
  const { data } = await apiClient.post<EmployeeResponse>(`/employees/${id}/assign-user`, { userId })
  return data
}

export async function deleteEmployee(id: string): Promise<void> {
  await apiClient.delete(`/employees/${id}`)
}
