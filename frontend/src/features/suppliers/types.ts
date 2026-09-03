import type { Address } from '@/features/customers/types'

export type SupplierStatus = 'ACTIVE' | 'INACTIVE'

export interface SupplierResponse {
  id: string
  name: string
  email: string | null
  phone: string | null
  status: SupplierStatus
  addresses: Address[]
  createdAt: string
}

export type { Address }
