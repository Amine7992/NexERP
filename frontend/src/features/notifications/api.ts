import { apiClient } from '@/lib/api-client'
import type { PageResponse } from '@/lib/types'
import type { NotificationResponse } from './types'

export interface ListNotificationsParams {
  page: number
  size: number
  unreadOnly?: boolean
}

export async function listNotifications(params: ListNotificationsParams): Promise<PageResponse<NotificationResponse>> {
  const { data } = await apiClient.get<PageResponse<NotificationResponse>>('/notifications', { params })
  return data
}

export async function getUnreadCount(): Promise<number> {
  const { data } = await apiClient.get<number>('/notifications/unread-count')
  return data
}

export async function markNotificationRead(id: string): Promise<NotificationResponse> {
  const { data } = await apiClient.post<NotificationResponse>(`/notifications/${id}/read`)
  return data
}

export async function markAllNotificationsRead(): Promise<void> {
  await apiClient.post('/notifications/read-all')
}
