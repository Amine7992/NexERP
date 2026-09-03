import { apiClient } from '@/lib/api-client'
import type { PageResponse } from '@/lib/types'
import type { ShipmentResponse, ShipmentStatus } from './types'

export interface ListShipmentsParams {
  page: number
  size: number
  search?: string
  status?: ShipmentStatus
  salesOrderId?: string
}

export async function listShipments(params: ListShipmentsParams): Promise<PageResponse<ShipmentResponse>> {
  const { data } = await apiClient.get<PageResponse<ShipmentResponse>>('/shipments', { params })
  return data
}

export async function getShipment(id: string): Promise<ShipmentResponse> {
  const { data } = await apiClient.get<ShipmentResponse>(`/shipments/${id}`)
  return data
}

export interface CreateShipmentPayload {
  salesOrderId: string
  carrier: string
  trackingNumber: string | null
  notes: string | null
}

export async function createShipment(payload: CreateShipmentPayload): Promise<ShipmentResponse> {
  const { data } = await apiClient.post<ShipmentResponse>('/shipments', payload)
  return data
}

async function action(id: string, path: string): Promise<ShipmentResponse> {
  const { data } = await apiClient.post<ShipmentResponse>(`/shipments/${id}/${path}`)
  return data
}

export const dispatchShipment = (id: string) => action(id, 'dispatch')
export const deliverShipment = (id: string) => action(id, 'deliver')
export const cancelShipment = (id: string) => action(id, 'cancel')
