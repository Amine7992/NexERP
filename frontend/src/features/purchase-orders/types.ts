export type PurchaseOrderStatus = 'DRAFT' | 'SUBMITTED' | 'APPROVED' | 'ORDERED' | 'RECEIVED' | 'COMPLETED' | 'CANCELLED'

export interface PurchaseOrderItemResponse {
  id: string
  productId: string
  productSku: string
  productName: string
  quantity: number
  unitCost: number
  lineTotal: number
}

export interface PurchaseOrderResponse {
  id: string
  orderNumber: string
  supplierId: string
  supplierName: string
  warehouseId: string
  warehouseName: string
  status: PurchaseOrderStatus
  orderDate: string
  notes: string | null
  subtotal: number
  items: PurchaseOrderItemResponse[]
  createdAt: string
}
