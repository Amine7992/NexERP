export type TransactionType = 'INCOME' | 'EXPENSE'

export interface TransactionResponse {
  id: string
  type: TransactionType
  amount: number
  description: string
  referenceType: string
  referenceId: string
  occurredAt: string
}

export interface TransactionSummaryResponse {
  totalIncome: number
  totalExpense: number
  net: number
}
