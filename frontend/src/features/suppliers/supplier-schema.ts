import { z } from 'zod'
import { addressSchema } from '@/features/customers/customer-schema'

export const supplierSchema = z.object({
  name: z.string().min(1, 'Required').max(200),
  email: z.string().email('Invalid email').max(255).optional().or(z.literal('')),
  phone: z.string().max(50).optional().or(z.literal('')),
  status: z.enum(['ACTIVE', 'INACTIVE']),
  addresses: z.array(addressSchema),
})

export type SupplierFormValues = z.infer<typeof supplierSchema>
