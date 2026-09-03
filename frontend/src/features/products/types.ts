export type ProductStatus = 'ACTIVE' | 'DISCONTINUED'

export interface ProductResponse {
  id: string
  sku: string
  name: string
  description: string | null
  categoryId: string | null
  categoryName: string | null
  unitOfMeasure: string
  costPrice: number
  unitPrice: number
  reorderPoint: number
  status: ProductStatus
  createdAt: string
}
