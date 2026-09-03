export type InvoiceStatus = 'DRAFT' | 'ISSUED' | 'PAID' | 'OVERDUE' | 'CANCELLED'
export type PaymentMethod = 'CASH' | 'CARD' | 'BANK_TRANSFER' | 'OTHER'

export interface InvoiceItemResponse {
  id: string
  description: string
  quantity: number
  unitPrice: number
  lineTotal: number
}

export interface InvoiceResponse {
  id: string
  invoiceNumber: string
  salesOrderId: string | null
  customerId: string
  customerName: string
  status: InvoiceStatus
  issueDate: string | null
  dueDate: string | null
  subtotal: number
  tax: number
  total: number
  items: InvoiceItemResponse[]
  createdAt: string
}

export interface PaymentResponse {
  id: string
  invoiceId: string
  amount: number
  method: PaymentMethod
  reference: string | null
  paidAt: string
}
