import { apiClient } from '@/lib/api-client'
import type { PageResponse } from '@/lib/types'
import type { TransactionResponse, TransactionSummaryResponse, TransactionType } from './types'

export interface ListTransactionsParams {
  page: number
  size: number
  type?: TransactionType
  from?: string
  to?: string
}

export async function listTransactions(params: ListTransactionsParams): Promise<PageResponse<TransactionResponse>> {
  const { data } = await apiClient.get<PageResponse<TransactionResponse>>('/finance/transactions', { params })
  return data
}

export interface TransactionSummaryParams {
  from: string
  to: string
}

export async function getTransactionSummary(params: TransactionSummaryParams): Promise<TransactionSummaryResponse> {
  const { data } = await apiClient.get<TransactionSummaryResponse>('/finance/transactions/summary', { params })
  return data
}
