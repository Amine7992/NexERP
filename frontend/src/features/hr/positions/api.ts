import { apiClient } from '@/lib/api-client'
import type { PositionResponse } from './types'

export async function listPositions(): Promise<PositionResponse[]> {
  const { data } = await apiClient.get<PositionResponse[]>('/positions')
  return data
}

export interface PositionPayload {
  title: string
  departmentId: string | null
  description: string | null
}

export async function createPosition(payload: PositionPayload): Promise<PositionResponse> {
  const { data } = await apiClient.post<PositionResponse>('/positions', payload)
  return data
}

export async function updatePosition(id: string, payload: PositionPayload): Promise<PositionResponse> {
  const { data } = await apiClient.put<PositionResponse>(`/positions/${id}`, payload)
  return data
}
