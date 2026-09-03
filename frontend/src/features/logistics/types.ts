export type ShipmentStatus = 'PENDING' | 'IN_TRANSIT' | 'DELIVERED' | 'CANCELLED'

export interface ShipmentItemResponse {
  id: string
  productId: string
  productSku: string
  productName: string
  quantity: number
}

export interface ShipmentResponse {
  id: string
  shipmentNumber: string
  salesOrderId: string
  salesOrderNumber: string
  carrier: string
  trackingNumber: string | null
  status: ShipmentStatus
  shippedAt: string | null
  deliveredAt: string | null
  notes: string | null
  items: ShipmentItemResponse[]
  createdAt: string
}
