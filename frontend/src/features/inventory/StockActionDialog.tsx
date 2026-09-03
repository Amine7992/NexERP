import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { z } from 'zod'
import { Dialog } from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import { listProducts } from '@/features/products/api'
import { listWarehouses } from '@/features/warehouses/api'
import { stockIn, stockOut, transferStock, adjustStock, reserveStock, releaseReservation } from './api'
import type { ApiErrorResponse } from '@/lib/api-client'

const actionSchema = z
  .object({
    action: z.enum(['STOCK_IN', 'STOCK_OUT', 'TRANSFER', 'ADJUST', 'RESERVE', 'RELEASE']),
    productId: z.string().min(1, 'Required'),
    warehouseId: z.string().min(1, 'Required'),
    destinationWarehouseId: z.string().optional().or(z.literal('')),
    quantity: z.coerce.number(),
    reason: z.string().max(255).optional().or(z.literal('')),
  })
  .refine((v) => v.action !== 'TRANSFER' || !!v.destinationWarehouseId, {
    message: 'Destination warehouse is required',
    path: ['destinationWarehouseId'],
  })
  .refine((v) => v.action === 'ADJUST' || v.quantity > 0, {
    message: 'Quantity must be greater than zero',
    path: ['quantity'],
  })
  .refine((v) => v.action !== 'ADJUST' || v.quantity !== 0, {
    message: 'Adjustment cannot be zero',
    path: ['quantity'],
  })
type ActionFormValues = z.infer<typeof actionSchema>

const actionLabels: Record<ActionFormValues['action'], string> = {
  STOCK_IN: 'Stock in (receive)',
  STOCK_OUT: 'Stock out (issue)',
  TRANSFER: 'Transfer between warehouses',
  ADJUST: 'Adjust (signed correction)',
  RESERVE: 'Reserve',
  RELEASE: 'Release reservation',
}

interface StockActionDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
}

export function StockActionDialog({ open, onOpenChange }: StockActionDialogProps) {
  const queryClient = useQueryClient()

  const { data: productsPage } = useQuery({
    queryKey: ['products', 'picker'],
    queryFn: () => listProducts({ page: 0, size: 200 }),
    enabled: open,
  })
  const { data: warehouses } = useQuery({ queryKey: ['warehouses'], queryFn: listWarehouses, enabled: open })

  const {
    register,
    watch,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<ActionFormValues>({
    resolver: zodResolver(actionSchema),
    defaultValues: { action: 'STOCK_IN', productId: '', warehouseId: '', destinationWarehouseId: '', quantity: 0, reason: '' },
  })
  const action = watch('action')

  useEffect(() => {
    if (open) {
      reset({ action: 'STOCK_IN', productId: '', warehouseId: '', destinationWarehouseId: '', quantity: 0, reason: '' })
    }
  }, [open, reset])

  const mutation = useMutation({
    mutationFn: async (values: ActionFormValues): Promise<void> => {
      const base = { productId: values.productId, warehouseId: values.warehouseId, reason: values.reason || null }
      switch (values.action) {
        case 'STOCK_IN':
          await stockIn({ ...base, quantity: values.quantity })
          return
        case 'STOCK_OUT':
          await stockOut({ ...base, quantity: values.quantity })
          return
        case 'RESERVE':
          await reserveStock({ ...base, quantity: values.quantity })
          return
        case 'RELEASE':
          await releaseReservation({ ...base, quantity: values.quantity })
          return
        case 'ADJUST':
          await adjustStock({ productId: values.productId, warehouseId: values.warehouseId, delta: values.quantity, reason: values.reason || null })
          return
        case 'TRANSFER':
          await transferStock({
            productId: values.productId,
            sourceWarehouseId: values.warehouseId,
            destinationWarehouseId: values.destinationWarehouseId!,
            quantity: values.quantity,
            reason: values.reason || null,
          })
          return
      }
    },
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['inventory'] })
      onOpenChange(false)
    },
  })

  const serverError =
    isAxiosError<ApiErrorResponse>(mutation.error) && mutation.error.response?.data?.message
      ? mutation.error.response.data.message
      : mutation.isError
        ? 'Failed to record stock movement.'
        : null

  return (
    <Dialog open={open} onOpenChange={onOpenChange} title="Record stock movement">
      <form onSubmit={handleSubmit((values) => mutation.mutate(values))} noValidate className="flex flex-col gap-4">
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="action">Action</Label>
          <Select id="action" {...register('action')}>
            {Object.entries(actionLabels).map(([value, label]) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </Select>
        </div>

        <div className="flex flex-col gap-1.5">
          <Label htmlFor="productId">Product</Label>
          <Select id="productId" aria-invalid={!!errors.productId} {...register('productId')}>
            <option value="">Select a product…</option>
            {productsPage?.content.map((p) => (
              <option key={p.id} value={p.id}>
                {p.sku} — {p.name}
              </option>
            ))}
          </Select>
          {errors.productId && <p className="text-xs text-destructive">{errors.productId.message}</p>}
        </div>

        <div className="flex flex-col gap-1.5">
          <Label htmlFor="warehouseId">{action === 'TRANSFER' ? 'Source warehouse' : 'Warehouse'}</Label>
          <Select id="warehouseId" aria-invalid={!!errors.warehouseId} {...register('warehouseId')}>
            <option value="">Select a warehouse…</option>
            {warehouses?.map((w) => (
              <option key={w.id} value={w.id}>
                {w.name}
              </option>
            ))}
          </Select>
          {errors.warehouseId && <p className="text-xs text-destructive">{errors.warehouseId.message}</p>}
        </div>

        {action === 'TRANSFER' && (
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="destinationWarehouseId">Destination warehouse</Label>
            <Select id="destinationWarehouseId" aria-invalid={!!errors.destinationWarehouseId} {...register('destinationWarehouseId')}>
              <option value="">Select a warehouse…</option>
              {warehouses?.map((w) => (
                <option key={w.id} value={w.id}>
                  {w.name}
                </option>
              ))}
            </Select>
            {errors.destinationWarehouseId && (
              <p className="text-xs text-destructive">{errors.destinationWarehouseId.message}</p>
            )}
          </div>
        )}

        <div className="flex flex-col gap-1.5">
          <Label htmlFor="quantity">{action === 'ADJUST' ? 'Delta (signed)' : 'Quantity'}</Label>
          <Input id="quantity" type="number" step="0.01" aria-invalid={!!errors.quantity} {...register('quantity')} />
          {errors.quantity && <p className="text-xs text-destructive">{errors.quantity.message}</p>}
        </div>

        <div className="flex flex-col gap-1.5">
          <Label htmlFor="reason">Reason</Label>
          <Input id="reason" {...register('reason')} />
        </div>

        {serverError && (
          <p role="alert" className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">
            {serverError}
          </p>
        )}

        <div className="flex justify-end gap-2">
          <Button type="button" variant="outline" onClick={() => onOpenChange(false)}>
            Cancel
          </Button>
          <Button type="submit" disabled={isSubmitting || mutation.isPending}>
            {mutation.isPending ? 'Saving…' : 'Record movement'}
          </Button>
        </div>
      </form>
    </Dialog>
  )
}
