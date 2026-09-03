import { apiClient } from '@/lib/api-client'
import type { PageResponse } from '@/lib/types'
import type { ProductionOrderResponse, ProductionOrderStatus } from './types'

export interface ListProductionOrdersParams {
  page: number
  size: number
  search?: string
  status?: ProductionOrderStatus
  productId?: string
}

export async function listProductionOrders(params: ListProductionOrdersParams): Promise<PageResponse<ProductionOrderResponse>> {
  const { data } = await apiClient.get<PageResponse<ProductionOrderResponse>>('/production-orders', { params })
  return data
}

export async function getProductionOrder(id: string): Promise<ProductionOrderResponse> {
  const { data } = await apiClient.get<ProductionOrderResponse>(`/production-orders/${id}`)
  return data
}

export interface ProductionOrderItemPayload {
  componentId: string
  quantityRequired: number
}

export interface CreateProductionOrderPayload {
  productId: string
  warehouseId: string
  quantity: number
  startDate: string
  notes: string | null
  items: ProductionOrderItemPayload[]
}

export async function createProductionOrder(payload: CreateProductionOrderPayload): Promise<ProductionOrderResponse> {
  const { data } = await apiClient.post<ProductionOrderResponse>('/production-orders', payload)
  return data
}

async function action(id: string, path: string): Promise<ProductionOrderResponse> {
  const { data } = await apiClient.post<ProductionOrderResponse>(`/production-orders/${id}/${path}`)
  return data
}

export const planProductionOrder = (id: string) => action(id, 'plan')
export const startProductionOrder = (id: string) => action(id, 'start')
export const completeProductionOrder = (id: string) => action(id, 'complete')
export const cancelProductionOrder = (id: string) => action(id, 'cancel')
