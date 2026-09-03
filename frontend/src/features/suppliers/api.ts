import { apiClient } from '@/lib/api-client'
import type { PageResponse } from '@/lib/types'
import type { Address } from '@/features/customers/types'
import type { SupplierResponse, SupplierStatus } from './types'

export interface ListSuppliersParams {
  page: number
  size: number
  search?: string
  status?: SupplierStatus
}

export async function listSuppliers(params: ListSuppliersParams): Promise<PageResponse<SupplierResponse>> {
  const { data } = await apiClient.get<PageResponse<SupplierResponse>>('/suppliers', { params })
  return data
}

export async function getSupplier(id: string): Promise<SupplierResponse> {
  const { data } = await apiClient.get<SupplierResponse>(`/suppliers/${id}`)
  return data
}

export interface CreateSupplierPayload {
  name: string
  email: string | null
  phone: string | null
  addresses: Address[]
}

export interface UpdateSupplierPayload extends CreateSupplierPayload {
  status: SupplierStatus
}

export async function createSupplier(payload: CreateSupplierPayload): Promise<SupplierResponse> {
  const { data } = await apiClient.post<SupplierResponse>('/suppliers', payload)
  return data
}

export async function updateSupplier(id: string, payload: UpdateSupplierPayload): Promise<SupplierResponse> {
  const { data } = await apiClient.put<SupplierResponse>(`/suppliers/${id}`, payload)
  return data
}

export async function deleteSupplier(id: string): Promise<void> {
  await apiClient.delete(`/suppliers/${id}`)
}
