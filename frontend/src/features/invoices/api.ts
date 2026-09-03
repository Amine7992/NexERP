import { apiClient } from '@/lib/api-client'
import type { PageResponse } from '@/lib/types'
import type { InvoiceResponse, InvoiceStatus, PaymentMethod, PaymentResponse } from './types'

export interface ListInvoicesParams {
  page: number
  size: number
  search?: string
  status?: InvoiceStatus
  customerId?: string
}

export async function listInvoices(params: ListInvoicesParams): Promise<PageResponse<InvoiceResponse>> {
  const { data } = await apiClient.get<PageResponse<InvoiceResponse>>('/invoices', { params })
  return data
}

export async function getInvoice(id: string): Promise<InvoiceResponse> {
  const { data } = await apiClient.get<InvoiceResponse>(`/invoices/${id}`)
  return data
}

export async function listInvoicePayments(id: string): Promise<PaymentResponse[]> {
  const { data } = await apiClient.get<PaymentResponse[]>(`/invoices/${id}/payments`)
  return data
}

export interface InvoiceItemPayload {
  description: string
  quantity: number
  unitPrice: number
}

export interface CreateInvoicePayload {
  customerId: string
  salesOrderId: string | null
  dueDate: string | null
  tax: number
  items: InvoiceItemPayload[] | null
}

export async function createInvoice(payload: CreateInvoicePayload): Promise<InvoiceResponse> {
  const { data } = await apiClient.post<InvoiceResponse>('/invoices', payload)
  return data
}

export async function issueInvoice(id: string): Promise<InvoiceResponse> {
  const { data } = await apiClient.post<InvoiceResponse>(`/invoices/${id}/issue`)
  return data
}

export async function markInvoiceOverdue(id: string): Promise<InvoiceResponse> {
  const { data } = await apiClient.post<InvoiceResponse>(`/invoices/${id}/mark-overdue`)
  return data
}

export async function cancelInvoice(id: string): Promise<InvoiceResponse> {
  const { data } = await apiClient.post<InvoiceResponse>(`/invoices/${id}/cancel`)
  return data
}

export interface RecordPaymentPayload {
  amount: number
  method: PaymentMethod
  reference: string | null
}

export async function recordPayment(id: string, payload: RecordPaymentPayload): Promise<PaymentResponse> {
  const { data } = await apiClient.post<PaymentResponse>(`/invoices/${id}/payments`, payload)
  return data
}
