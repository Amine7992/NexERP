import { apiClient } from '@/lib/api-client'
import type { PageResponse } from '@/lib/types'
import type { InventoryMovementResponse, InventoryResponse } from './types'

export interface ListStockParams {
  page: number
  size: number
  productId?: string
  warehouseId?: string
}

export async function listStock(params: ListStockParams): Promise<PageResponse<InventoryResponse>> {
  const { data } = await apiClient.get<PageResponse<InventoryResponse>>('/inventory', { params })
  return data
}

export async function listLowStock(): Promise<InventoryResponse[]> {
  const { data } = await apiClient.get<InventoryResponse[]>('/inventory/low-stock')
  return data
}

export interface ListMovementsParams {
  page: number
  size: number
  productId?: string
  warehouseId?: string
}

export async function listMovements(params: ListMovementsParams): Promise<PageResponse<InventoryMovementResponse>> {
  const { data } = await apiClient.get<PageResponse<InventoryMovementResponse>>('/inventory/movements', { params })
  return data
}

export interface StockQuantityPayload {
  productId: string
  warehouseId: string
  quantity: number
  reason: string | null
}

export interface TransferPayload {
  productId: string
  sourceWarehouseId: string
  destinationWarehouseId: string
  quantity: number
  reason: string | null
}

export interface AdjustmentPayload {
  productId: string
  warehouseId: string
  delta: number
  reason: string | null
}

export async function stockIn(payload: StockQuantityPayload): Promise<InventoryResponse> {
  const { data } = await apiClient.post<InventoryResponse>('/inventory/stock-in', payload)
  return data
}

export async function stockOut(payload: StockQuantityPayload): Promise<InventoryResponse> {
  const { data } = await apiClient.post<InventoryResponse>('/inventory/stock-out', payload)
  return data
}

export async function transferStock(payload: TransferPayload): Promise<void> {
  await apiClient.post('/inventory/transfer', payload)
}

export async function adjustStock(payload: AdjustmentPayload): Promise<InventoryResponse> {
  const { data } = await apiClient.post<InventoryResponse>('/inventory/adjust', payload)
  return data
}

export async function reserveStock(payload: StockQuantityPayload): Promise<InventoryResponse> {
  const { data } = await apiClient.post<InventoryResponse>('/inventory/reserve', payload)
  return data
}

export async function releaseReservation(payload: StockQuantityPayload): Promise<InventoryResponse> {
  const { data } = await apiClient.post<InventoryResponse>('/inventory/release-reservation', payload)
  return data
}
