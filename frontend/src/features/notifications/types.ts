export type NotificationType = 'EXPENSE_APPROVED' | 'EXPENSE_REJECTED' | 'EMPLOYEE_ACCOUNT_LINKED'

export interface NotificationResponse {
  id: string
  type: NotificationType
  title: string
  message: string
  link: string | null
  read: boolean
  createdAt: string
}
