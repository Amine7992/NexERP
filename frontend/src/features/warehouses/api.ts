import { apiClient } from '@/lib/api-client'
import type { WarehouseResponse } from './types'

export async function listWarehouses(): Promise<WarehouseResponse[]> {
  const { data } = await apiClient.get<WarehouseResponse[]>('/warehouses')
  return data
}

export interface CreateWarehousePayload {
  name: string
  code: string
  address: string | null
}

export interface UpdateWarehousePayload {
  name: string
  address: string | null
  active: boolean
}

export async function createWarehouse(payload: CreateWarehousePayload): Promise<WarehouseResponse> {
  const { data } = await apiClient.post<WarehouseResponse>('/warehouses', payload)
  return data
}

export async function updateWarehouse(id: string, payload: UpdateWarehousePayload): Promise<WarehouseResponse> {
  const { data } = await apiClient.put<WarehouseResponse>(`/warehouses/${id}`, payload)
  return data
}
