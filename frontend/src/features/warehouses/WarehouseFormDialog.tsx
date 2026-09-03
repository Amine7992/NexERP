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
import { createWarehouse, updateWarehouse } from './api'
import type { WarehouseResponse } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const warehouseSchema = z.object({
  name: z.string().min(1, 'Required').max(150),
  code: z.string().min(1, 'Required').max(20),
  address: z.string().max(500).optional().or(z.literal('')),
  active: z.boolean(),
})
type WarehouseFormValues = z.infer<typeof warehouseSchema>

interface WarehouseFormDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  warehouse?: WarehouseResponse
}

export function WarehouseFormDialog({ open, onOpenChange, warehouse }: WarehouseFormDialogProps) {
  const queryClient = useQueryClient()
  const isEdit = !!warehouse

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<WarehouseFormValues>({
    resolver: zodResolver(warehouseSchema),
    defaultValues: { name: '', code: '', address: '', active: true },
  })

  useEffect(() => {
    if (open) {
      reset(
        warehouse
          ? { name: warehouse.name, code: warehouse.code, address: warehouse.address ?? '', active: warehouse.active }
          : { name: '', code: '', address: '', active: true },
      )
    }
  }, [open, warehouse, reset])

  const mutation = useMutation({
    mutationFn: (values: WarehouseFormValues) =>
      isEdit
        ? updateWarehouse(warehouse.id, { name: values.name, address: values.address || null, active: values.active })
        : createWarehouse({ name: values.name, code: values.code, address: values.address || null }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['warehouses'] })
      onOpenChange(false)
    },
  })

  const serverError =
    isAxiosError<ApiErrorResponse>(mutation.error) && mutation.error.response?.data?.message
      ? mutation.error.response.data.message
      : mutation.isError
        ? 'Failed to save warehouse.'
        : null

  return (
    <Dialog open={open} onOpenChange={onOpenChange} title={isEdit ? 'Edit warehouse' : 'New warehouse'}>
      <form onSubmit={handleSubmit((values) => mutation.mutate(values))} noValidate className="flex flex-col gap-4">
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="name">Name</Label>
          <Input id="name" aria-invalid={!!errors.name} {...register('name')} />
          {errors.name && <p className="text-xs text-destructive">{errors.name.message}</p>}
        </div>
        {!isEdit && (
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="code">Code</Label>
            <Input id="code" aria-invalid={!!errors.code} {...register('code')} />
            {errors.code && <p className="text-xs text-destructive">{errors.code.message}</p>}
          </div>
        )}
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="address">Address</Label>
          <Input id="address" {...register('address')} />
        </div>
        {isEdit && (
          <label className="flex items-center gap-2 text-sm">
            <input type="checkbox" {...register('active')} />
            Active
          </label>
        )}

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
            {mutation.isPending ? 'Saving…' : isEdit ? 'Save changes' : 'Create warehouse'}
          </Button>
        </div>
      </form>
    </Dialog>
  )
}
