import { apiClient } from '@/lib/api-client'
import type { PageResponse } from '@/lib/types'
import type { ExpenseCategory, ExpenseResponse, ExpenseStatus } from './types'

export interface ListExpensesParams {
  page: number
  size: number
  search?: string
  category?: ExpenseCategory
  status?: ExpenseStatus
}

export async function listExpenses(params: ListExpensesParams): Promise<PageResponse<ExpenseResponse>> {
  const { data } = await apiClient.get<PageResponse<ExpenseResponse>>('/expenses', { params })
  return data
}

export async function getExpense(id: string): Promise<ExpenseResponse> {
  const { data } = await apiClient.get<ExpenseResponse>(`/expenses/${id}`)
  return data
}

export interface ExpensePayload {
  category: ExpenseCategory
  description: string
  amount: number
  expenseDate: string
  notes: string | null
}

export async function createExpense(payload: ExpensePayload): Promise<ExpenseResponse> {
  const { data } = await apiClient.post<ExpenseResponse>('/expenses', payload)
  return data
}

export async function updateExpense(id: string, payload: ExpensePayload): Promise<ExpenseResponse> {
  const { data } = await apiClient.put<ExpenseResponse>(`/expenses/${id}`, payload)
  return data
}

async function action(id: string, path: string): Promise<ExpenseResponse> {
  const { data } = await apiClient.post<ExpenseResponse>(`/expenses/${id}/${path}`)
  return data
}

export const submitExpense = (id: string) => action(id, 'submit')
export const approveExpense = (id: string) => action(id, 'approve')
export const markExpensePaid = (id: string) => action(id, 'mark-paid')
export const cancelExpense = (id: string) => action(id, 'cancel')

export async function rejectExpense(id: string, reason: string | null): Promise<ExpenseResponse> {
  const { data } = await apiClient.post<ExpenseResponse>(`/expenses/${id}/reject`, { reason })
  return data
}
