import { apiClient } from '@/lib/api-client'
import type { PageResponse } from '@/lib/types'
import type { AttendanceRecordResponse, AttendanceStatus } from './types'

export interface ListAttendanceParams {
  page: number
  size: number
  employeeId?: string
  from?: string
  to?: string
}

export async function listAttendance(params: ListAttendanceParams): Promise<PageResponse<AttendanceRecordResponse>> {
  const { data } = await apiClient.get<PageResponse<AttendanceRecordResponse>>('/hr/attendance', { params })
  return data
}

export async function listMyAttendance(
  params: Omit<ListAttendanceParams, 'employeeId'>,
): Promise<PageResponse<AttendanceRecordResponse>> {
  const { data } = await apiClient.get<PageResponse<AttendanceRecordResponse>>('/hr/attendance/me', { params })
  return data
}

export interface ManualAttendancePayload {
  employeeId: string
  workDate: string
  status: AttendanceStatus
  checkIn: string | null
  checkOut: string | null
  notes: string | null
}

export async function recordAttendance(payload: ManualAttendancePayload): Promise<AttendanceRecordResponse> {
  const { data } = await apiClient.post<AttendanceRecordResponse>('/hr/attendance', payload)
  return data
}

export async function checkIn(): Promise<AttendanceRecordResponse> {
  const { data } = await apiClient.post<AttendanceRecordResponse>('/hr/attendance/me/check-in')
  return data
}

export async function checkOut(): Promise<AttendanceRecordResponse> {
  const { data } = await apiClient.post<AttendanceRecordResponse>('/hr/attendance/me/check-out')
  return data
}
