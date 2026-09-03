import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { z } from 'zod'
import { Dialog } from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import { recordPayment } from './api'
import type { ApiErrorResponse } from '@/lib/api-client'

const paymentSchema = z.object({
  amount: z.coerce.number().positive('Must be greater than 0'),
  method: z.enum(['CASH', 'CARD', 'BANK_TRANSFER', 'OTHER']),
  reference: z.string().max(255).optional().or(z.literal('')),
})
type PaymentFormValues = z.infer<typeof paymentSchema>

interface RecordPaymentDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  invoiceId: string
  balanceDue: number
}

const currency = (value: number) => value.toLocaleString(undefined, { style: 'currency', currency: 'USD' })

export function RecordPaymentDialog({ open, onOpenChange, invoiceId, balanceDue }: RecordPaymentDialogProps) {
  const queryClient = useQueryClient()

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<PaymentFormValues>({
    resolver: zodResolver(paymentSchema),
    defaultValues: { amount: balanceDue, method: 'CASH', reference: '' },
  })

  useEffect(() => {
    if (open) reset({ amount: balanceDue, method: 'CASH', reference: '' })
  }, [open, balanceDue, reset])

  const mutation = useMutation({
    mutationFn: (values: PaymentFormValues) =>
      recordPayment(invoiceId, { amount: values.amount, method: values.method, reference: values.reference || null }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['invoices'] })
      onOpenChange(false)
    },
  })

  const serverError =
    isAxiosError<ApiErrorResponse>(mutation.error) && mutation.error.response?.data?.message
      ? mutation.error.response.data.message
      : mutation.isError
        ? 'Failed to record payment.'
        : null

  return (
    <Dialog open={open} onOpenChange={onOpenChange} title="Record payment" description={`Balance due: ${currency(balanceDue)}`}>
      <form onSubmit={handleSubmit((values) => mutation.mutate(values))} noValidate className="flex flex-col gap-4">
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="amount">Amount</Label>
          <Input id="amount" type="number" step="0.01" min="0.01" aria-invalid={!!errors.amount} {...register('amount')} />
          {errors.amount && <p className="text-xs text-destructive">{errors.amount.message}</p>}
        </div>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="method">Method</Label>
          <Select id="method" {...register('method')}>
            <option value="CASH">Cash</option>
            <option value="CARD">Card</option>
            <option value="BANK_TRANSFER">Bank transfer</option>
            <option value="OTHER">Other</option>
          </Select>
        </div>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="reference">Reference</Label>
          <Input id="reference" {...register('reference')} />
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
            {mutation.isPending ? 'Saving…' : 'Record payment'}
          </Button>
        </div>
      </form>
    </Dialog>
  )
}
