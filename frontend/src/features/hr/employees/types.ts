export type EmployeeStatus = 'ACTIVE' | 'ON_LEAVE' | 'TERMINATED'

export interface EmployeeResponse {
  id: string
  employeeNumber: string
  firstName: string
  lastName: string
  email: string | null
  phone: string | null
  departmentId: string | null
  departmentName: string | null
  positionId: string | null
  positionTitle: string | null
  userId: string | null
  hireDate: string
  terminationDate: string | null
  status: EmployeeStatus
  createdAt: string
}
