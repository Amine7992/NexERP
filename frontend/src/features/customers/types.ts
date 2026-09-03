export type CustomerStatus = 'ACTIVE' | 'INACTIVE'

export interface Address {
  id?: string
  line1: string
  line2: string | null
  city: string
  state: string | null
  postalCode: string | null
  country: string
  isDefault: boolean
}

export interface CustomerResponse {
  id: string
  name: string
  email: string | null
  phone: string | null
  status: CustomerStatus
  addresses: Address[]
  createdAt: string
}

export interface CustomerFormValues {
  name: string
  email: string
  phone: string
  status: CustomerStatus
  addresses: Address[]
}
