import { apiClient } from '@/lib/api-client'
import type { PageResponse } from '@/lib/types'
import type { SalesOrderResponse, SalesOrderStatus } from './types'

export interface ListSalesOrdersParams {
  page: number
  size: number
  search?: string
  status?: SalesOrderStatus
  customerId?: string
}

export async function listSalesOrders(params: ListSalesOrdersParams): Promise<PageResponse<SalesOrderResponse>> {
  const { data } = await apiClient.get<PageResponse<SalesOrderResponse>>('/sales-orders', { params })
  return data
}

export async function getSalesOrder(id: string): Promise<SalesOrderResponse> {
  const { data } = await apiClient.get<SalesOrderResponse>(`/sales-orders/${id}`)
  return data
}

export interface SalesOrderItemPayload {
  productId: string
  quantity: number
  unitPrice: number
}

export interface CreateSalesOrderPayload {
  customerId: string
  warehouseId: string
  notes: string | null
  items: SalesOrderItemPayload[]
}

export interface UpdateSalesOrderPayload {
  warehouseId: string
  notes: string | null
  items: SalesOrderItemPayload[]
}

export async function createSalesOrder(payload: CreateSalesOrderPayload): Promise<SalesOrderResponse> {
  const { data } = await apiClient.post<SalesOrderResponse>('/sales-orders', payload)
  return data
}

export async function updateSalesOrder(id: string, payload: UpdateSalesOrderPayload): Promise<SalesOrderResponse> {
  const { data } = await apiClient.put<SalesOrderResponse>(`/sales-orders/${id}`, payload)
  return data
}

async function action(id: string, path: string): Promise<SalesOrderResponse> {
  const { data } = await apiClient.post<SalesOrderResponse>(`/sales-orders/${id}/${path}`)
  return data
}

export const confirmSalesOrder = (id: string) => action(id, 'confirm')
export const processSalesOrder = (id: string) => action(id, 'process')
export const shipSalesOrder = (id: string) => action(id, 'ship')
export const deliverSalesOrder = (id: string) => action(id, 'deliver')
export const completeSalesOrder = (id: string) => action(id, 'complete')
export const cancelSalesOrder = (id: string) => action(id, 'cancel')
