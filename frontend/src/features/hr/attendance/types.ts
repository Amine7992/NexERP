export type AttendanceStatus = 'PRESENT' | 'ABSENT' | 'ON_LEAVE' | 'HALF_DAY'

export interface AttendanceRecordResponse {
  id: string
  employeeId: string
  employeeName: string
  workDate: string
  status: AttendanceStatus
  checkIn: string | null
  checkOut: string | null
  notes: string | null
}
