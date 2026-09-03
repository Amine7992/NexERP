export type ProductionOrderStatus = 'DRAFT' | 'PLANNED' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED'

export interface ProductionOrderItemResponse {
  id: string
  componentId: string
  componentSku: string
  componentName: string
  quantityRequired: number
}

export interface ProductionOrderResponse {
  id: string
  orderNumber: string
  productId: string
  productSku: string
  productName: string
  warehouseId: string
  warehouseName: string
  quantity: number
  status: ProductionOrderStatus
  startDate: string
  endDate: string | null
  notes: string | null
  items: ProductionOrderItemResponse[]
  createdAt: string
}
