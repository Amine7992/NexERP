import { apiClient } from '@/lib/api-client'
import type { PageResponse } from '@/lib/types'
import type { Address, CustomerResponse, CustomerStatus } from './types'

export interface ListCustomersParams {
  page: number
  size: number
  search?: string
  status?: CustomerStatus
}

export async function listCustomers(params: ListCustomersParams): Promise<PageResponse<CustomerResponse>> {
  const { data } = await apiClient.get<PageResponse<CustomerResponse>>('/customers', { params })
  return data
}

export async function getCustomer(id: string): Promise<CustomerResponse> {
  const { data } = await apiClient.get<CustomerResponse>(`/customers/${id}`)
  return data
}

export interface CreateCustomerPayload {
  name: string
  email: string | null
  phone: string | null
  addresses: Address[]
}

export interface UpdateCustomerPayload extends CreateCustomerPayload {
  status: CustomerStatus
}

export async function createCustomer(payload: CreateCustomerPayload): Promise<CustomerResponse> {
  const { data } = await apiClient.post<CustomerResponse>('/customers', payload)
  return data
}

export async function updateCustomer(id: string, payload: UpdateCustomerPayload): Promise<CustomerResponse> {
  const { data } = await apiClient.put<CustomerResponse>(`/customers/${id}`, payload)
  return data
}

export async function deleteCustomer(id: string): Promise<void> {
  await apiClient.delete(`/customers/${id}`)
}
