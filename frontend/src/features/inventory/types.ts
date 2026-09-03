export interface InventoryResponse {
  id: string
  productId: string
  productSku: string
  productName: string
  warehouseId: string
  warehouseName: string
  quantityOnHand: number
  quantityReserved: number
  quantityAvailable: number
}

export type MovementType =
  | 'STOCK_IN'
  | 'STOCK_OUT'
  | 'TRANSFER_OUT'
  | 'TRANSFER_IN'
  | 'ADJUSTMENT_INCREASE'
  | 'ADJUSTMENT_DECREASE'
  | 'RESERVATION'
  | 'RESERVATION_RELEASE'

export interface InventoryMovementResponse {
  id: string
  productId: string
  warehouseId: string
  movementType: MovementType
  quantity: number
  transferGroupId: string | null
  reason: string | null
  performedBy: string | null
  createdAt: string
}
