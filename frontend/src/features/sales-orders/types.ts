export type SalesOrderStatus = 'DRAFT' | 'CONFIRMED' | 'PROCESSING' | 'SHIPPED' | 'DELIVERED' | 'COMPLETED' | 'CANCELLED'

export interface SalesOrderItemResponse {
  id: string
  productId: string
  productSku: string
  productName: string
  quantity: number
  unitPrice: number
  lineTotal: number
}

export interface SalesOrderResponse {
  id: string
  orderNumber: string
  customerId: string
  customerName: string
  warehouseId: string
  warehouseName: string
  status: SalesOrderStatus
  orderDate: string
  notes: string | null
  subtotal: number
  items: SalesOrderItemResponse[]
  createdAt: string
}
