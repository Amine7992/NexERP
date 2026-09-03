import { apiClient } from '@/lib/api-client'
import type { PageResponse } from '@/lib/types'
import type { PurchaseOrderResponse, PurchaseOrderStatus } from './types'

export interface ListPurchaseOrdersParams {
  page: number
  size: number
  search?: string
  status?: PurchaseOrderStatus
  supplierId?: string
}

export async function listPurchaseOrders(params: ListPurchaseOrdersParams): Promise<PageResponse<PurchaseOrderResponse>> {
  const { data } = await apiClient.get<PageResponse<PurchaseOrderResponse>>('/purchase-orders', { params })
  return data
}

export async function getPurchaseOrder(id: string): Promise<PurchaseOrderResponse> {
  const { data } = await apiClient.get<PurchaseOrderResponse>(`/purchase-orders/${id}`)
  return data
}

export interface PurchaseOrderItemPayload {
  productId: string
  quantity: number
  unitCost: number
}

export interface CreatePurchaseOrderPayload {
  supplierId: string
  warehouseId: string
  notes: string | null
  items: PurchaseOrderItemPayload[]
}

export interface UpdatePurchaseOrderPayload {
  warehouseId: string
  notes: string | null
  items: PurchaseOrderItemPayload[]
}

export async function createPurchaseOrder(payload: CreatePurchaseOrderPayload): Promise<PurchaseOrderResponse> {
  const { data } = await apiClient.post<PurchaseOrderResponse>('/purchase-orders', payload)
  return data
}

export async function updatePurchaseOrder(id: string, payload: UpdatePurchaseOrderPayload): Promise<PurchaseOrderResponse> {
  const { data } = await apiClient.put<PurchaseOrderResponse>(`/purchase-orders/${id}`, payload)
  return data
}

async function action(id: string, path: string): Promise<PurchaseOrderResponse> {
  const { data } = await apiClient.post<PurchaseOrderResponse>(`/purchase-orders/${id}/${path}`)
  return data
}

export const submitPurchaseOrder = (id: string) => action(id, 'submit')
export const approvePurchaseOrder = (id: string) => action(id, 'approve')
export const markOrderedPurchaseOrder = (id: string) => action(id, 'mark-ordered')
export const receivePurchaseOrder = (id: string) => action(id, 'receive')
export const completePurchaseOrder = (id: string) => action(id, 'complete')
export const cancelPurchaseOrder = (id: string) => action(id, 'cancel')
