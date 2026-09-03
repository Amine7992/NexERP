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
import { Textarea } from '@/components/ui/textarea'
import { createExpense, updateExpense } from './api'
import type { ExpenseCategory, ExpenseResponse } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const categories: ExpenseCategory[] = [
  'RENT',
  'UTILITIES',
  'SALARIES',
  'TRAVEL',
  'OFFICE_SUPPLIES',
  'MARKETING',
  'PROFESSIONAL_SERVICES',
  'OTHER',
]

const expenseSchema = z.object({
  category: z.enum(['RENT', 'UTILITIES', 'SALARIES', 'TRAVEL', 'OFFICE_SUPPLIES', 'MARKETING', 'PROFESSIONAL_SERVICES', 'OTHER']),
  description: z.string().min(1, 'Required').max(500),
  amount: z.coerce.number().positive('Must be greater than 0'),
  expenseDate: z.string().min(1, 'Required'),
  notes: z.string().max(500).optional().or(z.literal('')),
})
type ExpenseFormValues = z.infer<typeof expenseSchema>

interface ExpenseFormDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  expense?: ExpenseResponse
}

export function ExpenseFormDialog({ open, onOpenChange, expense }: ExpenseFormDialogProps) {
  const queryClient = useQueryClient()
  const isEdit = !!expense

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<ExpenseFormValues>({
    resolver: zodResolver(expenseSchema),
    defaultValues: {
      category: 'OTHER',
      description: '',
      amount: 0,
      expenseDate: new Date().toISOString().slice(0, 10),
      notes: '',
    },
  })

  useEffect(() => {
    if (open) {
      reset(
        expense
          ? {
              category: expense.category,
              description: expense.description,
              amount: expense.amount,
              expenseDate: expense.expenseDate,
              notes: expense.notes ?? '',
            }
          : {
              category: 'OTHER',
              description: '',
              amount: 0,
              expenseDate: new Date().toISOString().slice(0, 10),
              notes: '',
            },
      )
    }
  }, [open, expense, reset])

  const mutation = useMutation({
    mutationFn: (values: ExpenseFormValues) => {
      const payload = {
        category: values.category,
        description: values.description,
        amount: values.amount,
        expenseDate: values.expenseDate,
        notes: values.notes || null,
      }
      return isEdit ? updateExpense(expense.id, payload) : createExpense(payload)
    },
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['expenses'] })
      onOpenChange(false)
    },
  })

  const serverError =
    isAxiosError<ApiErrorResponse>(mutation.error) && mutation.error.response?.data?.message
      ? mutation.error.response.data.message
      : mutation.isError
        ? 'Failed to save expense.'
        : null

  return (
    <Dialog open={open} onOpenChange={onOpenChange} title={isEdit ? 'Edit expense' : 'New expense'}>
      <form onSubmit={handleSubmit((values) => mutation.mutate(values))} noValidate className="flex flex-col gap-4">
        <div className="grid grid-cols-2 gap-4">
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="category">Category</Label>
            <Select id="category" {...register('category')}>
              {categories.map((c) => (
                <option key={c} value={c}>
                  {c.replaceAll('_', ' ')}
                </option>
              ))}
            </Select>
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="amount">Amount</Label>
            <Input id="amount" type="number" step="0.01" min="0.01" aria-invalid={!!errors.amount} {...register('amount')} />
            {errors.amount && <p className="text-xs text-destructive">{errors.amount.message}</p>}
          </div>
          <div className="col-span-2 flex flex-col gap-1.5">
            <Label htmlFor="description">Description</Label>
            <Input id="description" aria-invalid={!!errors.description} {...register('description')} />
            {errors.description && <p className="text-xs text-destructive">{errors.description.message}</p>}
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="expenseDate">Date</Label>
            <Input id="expenseDate" type="date" aria-invalid={!!errors.expenseDate} {...register('expenseDate')} />
            {errors.expenseDate && <p className="text-xs text-destructive">{errors.expenseDate.message}</p>}
          </div>
        </div>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="notes">Notes</Label>
          <Textarea id="notes" {...register('notes')} />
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
            {mutation.isPending ? 'Saving…' : isEdit ? 'Save changes' : 'Create expense'}
          </Button>
        </div>
      </form>
    </Dialog>
  )
}
