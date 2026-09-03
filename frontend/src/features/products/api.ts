import { apiClient } from '@/lib/api-client'
import type { PageResponse } from '@/lib/types'
import type { ProductResponse, ProductStatus } from './types'

export interface ListProductsParams {
  page: number
  size: number
  search?: string
  categoryId?: string
  status?: ProductStatus
}

export async function listProducts(params: ListProductsParams): Promise<PageResponse<ProductResponse>> {
  const { data } = await apiClient.get<PageResponse<ProductResponse>>('/products', { params })
  return data
}

export interface CreateProductPayload {
  sku: string
  name: string
  description: string | null
  categoryId: string | null
  unitOfMeasure: string
  costPrice: number
  unitPrice: number
  reorderPoint: number
}

export interface UpdateProductPayload {
  name: string
  description: string | null
  categoryId: string | null
  unitOfMeasure: string
  costPrice: number
  unitPrice: number
  reorderPoint: number
  status: ProductStatus
}

export async function createProduct(payload: CreateProductPayload): Promise<ProductResponse> {
  const { data } = await apiClient.post<ProductResponse>('/products', payload)
  return data
}

export async function updateProduct(id: string, payload: UpdateProductPayload): Promise<ProductResponse> {
  const { data } = await apiClient.put<ProductResponse>(`/products/${id}`, payload)
  return data
}

export async function deleteProduct(id: string): Promise<void> {
  await apiClient.delete(`/products/${id}`)
}
