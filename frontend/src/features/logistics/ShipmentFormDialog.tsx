import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { isAxiosError } from 'axios'
import { z } from 'zod'
import { Dialog } from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import { listSalesOrders } from '@/features/sales-orders/api'
import { createShipment } from './api'
import type { ApiErrorResponse } from '@/lib/api-client'

const shipmentSchema = z.object({
  salesOrderId: z.string().min(1, 'Required'),
  carrier: z.string().min(1, 'Required').max(150),
  trackingNumber: z.string().max(100).optional().or(z.literal('')),
  notes: z.string().max(500).optional().or(z.literal('')),
})
type ShipmentFormValues = z.infer<typeof shipmentSchema>

interface ShipmentFormDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
}

export function ShipmentFormDialog({ open, onOpenChange }: ShipmentFormDialogProps) {
  const navigate = useNavigate()
  const queryClient = useQueryClient()

  const { data: salesOrders } = useQuery({
    queryKey: ['sales-orders', 'picker'],
    queryFn: () => listSalesOrders({ page: 0, size: 200 }),
    enabled: open,
  })

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<ShipmentFormValues>({
    resolver: zodResolver(shipmentSchema),
    defaultValues: { salesOrderId: '', carrier: '', trackingNumber: '', notes: '' },
  })

  const mutation = useMutation({
    mutationFn: (values: ShipmentFormValues) =>
      createShipment({
        salesOrderId: values.salesOrderId,
        carrier: values.carrier,
        trackingNumber: values.trackingNumber || null,
        notes: values.notes || null,
      }),
    onSuccess: (shipment) => {
      void queryClient.invalidateQueries({ queryKey: ['shipments'] })
      reset()
      onOpenChange(false)
      navigate(`/shipments/${shipment.id}`)
    },
  })

  const serverError =
    isAxiosError<ApiErrorResponse>(mutation.error) && mutation.error.response?.data?.message
      ? mutation.error.response.data.message
      : mutation.isError
        ? 'Failed to create shipment.'
        : null

  return (
    <Dialog open={open} onOpenChange={onOpenChange} title="New shipment">
      <form onSubmit={handleSubmit((values) => mutation.mutate(values))} noValidate className="flex flex-col gap-4">
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="salesOrderId">Sales order</Label>
          <Select id="salesOrderId" aria-invalid={!!errors.salesOrderId} {...register('salesOrderId')}>
            <option value="">Select a sales order…</option>
            {salesOrders?.content.map((o) => (
              <option key={o.id} value={o.id}>
                {o.orderNumber} — {o.customerName}
              </option>
            ))}
          </Select>
          {errors.salesOrderId && <p className="text-xs text-destructive">{errors.salesOrderId.message}</p>}
        </div>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="carrier">Carrier</Label>
          <Input id="carrier" aria-invalid={!!errors.carrier} {...register('carrier')} />
          {errors.carrier && <p className="text-xs text-destructive">{errors.carrier.message}</p>}
        </div>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="trackingNumber">Tracking number</Label>
          <Input id="trackingNumber" {...register('trackingNumber')} />
        </div>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="notes">Notes</Label>
          <Input id="notes" {...register('notes')} />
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
            {mutation.isPending ? 'Creating…' : 'Create shipment'}
          </Button>
        </div>
      </form>
    </Dialog>
  )
}
