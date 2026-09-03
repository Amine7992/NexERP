import { z } from 'zod'

export const addressSchema = z.object({
  line1: z.string().min(1, 'Required').max(255),
  line2: z.string().max(255).optional().or(z.literal('')),
  city: z.string().min(1, 'Required').max(100),
  state: z.string().max(100).optional().or(z.literal('')),
  postalCode: z.string().max(20).optional().or(z.literal('')),
  country: z.string().min(1, 'Required').max(100),
  isDefault: z.boolean(),
})

export const customerSchema = z.object({
  name: z.string().min(1, 'Required').max(200),
  email: z.string().email('Invalid email').max(255).optional().or(z.literal('')),
  phone: z.string().max(50).optional().or(z.literal('')),
  status: z.enum(['ACTIVE', 'INACTIVE']),
  addresses: z.array(addressSchema),
})

export type CustomerFormValues = z.infer<typeof customerSchema>
