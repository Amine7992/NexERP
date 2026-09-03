export type ExpenseCategory =
  | 'RENT'
  | 'UTILITIES'
  | 'SALARIES'
  | 'TRAVEL'
  | 'OFFICE_SUPPLIES'
  | 'MARKETING'
  | 'PROFESSIONAL_SERVICES'
  | 'OTHER'

export type ExpenseStatus = 'DRAFT' | 'SUBMITTED' | 'APPROVED' | 'REJECTED' | 'PAID' | 'CANCELLED'

export interface ExpenseResponse {
  id: string
  expenseNumber: string
  category: ExpenseCategory
  description: string
  amount: number
  expenseDate: string
  status: ExpenseStatus
  submittedBy: string | null
  approvedBy: string | null
  paidAt: string | null
  notes: string | null
  createdAt: string
}
