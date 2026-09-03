import { useEffect } from 'react'
import { useForm, useFieldArray } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { Plus, Trash2 } from 'lucide-react'
import { Dialog } from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import { createSupplier, updateSupplier } from './api'
import { supplierSchema, type SupplierFormValues } from './supplier-schema'
import type { SupplierResponse } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const emptyAddress = { line1: '', line2: '', city: '', state: '', postalCode: '', country: '', isDefault: false }

interface SupplierFormDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  supplier?: SupplierResponse
}

export function SupplierFormDialog({ open, onOpenChange, supplier }: SupplierFormDialogProps) {
  const queryClient = useQueryClient()
  const isEdit = !!supplier

  const {
    register,
    control,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<SupplierFormValues>({
    resolver: zodResolver(supplierSchema),
    defaultValues: { name: '', email: '', phone: '', status: 'ACTIVE', addresses: [] },
  })

  const { fields, append, remove } = useFieldArray({ control, name: 'addresses' })

  useEffect(() => {
    if (open) {
      reset(
        supplier
          ? {
              name: supplier.name,
              email: supplier.email ?? '',
              phone: supplier.phone ?? '',
              status: supplier.status,
              addresses: supplier.addresses.map((a) => ({
                line1: a.line1,
                line2: a.line2 ?? '',
                city: a.city,
                state: a.state ?? '',
                postalCode: a.postalCode ?? '',
                country: a.country,
                isDefault: a.isDefault,
              })),
            }
          : { name: '', email: '', phone: '', status: 'ACTIVE', addresses: [] },
      )
    }
  }, [open, supplier, reset])

  const mutation = useMutation({
    mutationFn: (values: SupplierFormValues) => {
      const payload = {
        name: values.name,
        email: values.email || null,
        phone: values.phone || null,
        addresses: values.addresses.map((a) => ({
          ...a,
          line2: a.line2 || null,
          state: a.state || null,
          postalCode: a.postalCode || null,
        })),
      }
      return isEdit ? updateSupplier(supplier.id, { ...payload, status: values.status }) : createSupplier(payload)
    },
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['suppliers'] })
      onOpenChange(false)
    },
  })

  const serverError =
    isAxiosError<ApiErrorResponse>(mutation.error) && mutation.error.response?.data?.message
      ? mutation.error.response.data.message
      : mutation.isError
        ? 'Failed to save supplier.'
        : null

  return (
    <Dialog
      open={open}
      onOpenChange={onOpenChange}
      title={isEdit ? 'Edit supplier' : 'New supplier'}
      className="max-w-2xl"
    >
      <form onSubmit={handleSubmit((values) => mutation.mutate(values))} noValidate className="flex flex-col gap-4">
        <div className="grid grid-cols-2 gap-4">
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="name">Name</Label>
            <Input id="name" aria-invalid={!!errors.name} {...register('name')} />
            {errors.name && <p className="text-xs text-destructive">{errors.name.message}</p>}
          </div>
          {isEdit && (
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="status">Status</Label>
              <Select id="status" {...register('status')}>
                <option value="ACTIVE">Active</option>
                <option value="INACTIVE">Inactive</option>
              </Select>
            </div>
          )}
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="email">Email</Label>
            <Input id="email" type="email" aria-invalid={!!errors.email} {...register('email')} />
            {errors.email && <p className="text-xs text-destructive">{errors.email.message}</p>}
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="phone">Phone</Label>
            <Input id="phone" {...register('phone')} />
          </div>
        </div>

        <div className="flex flex-col gap-3">
          <div className="flex items-center justify-between">
            <Label>Addresses</Label>
            <Button type="button" variant="outline" size="sm" onClick={() => append(emptyAddress)}>
              <Plus className="size-4" />
              Add address
            </Button>
          </div>
          {fields.length === 0 && <p className="text-sm text-muted-foreground">No addresses added.</p>}
          {fields.map((field, index) => (
            <div key={field.id} className="flex flex-col gap-2 rounded-md border border-border p-3">
              <div className="grid grid-cols-2 gap-2">
                <Input placeholder="Address line 1" {...register(`addresses.${index}.line1`)} />
                <Input placeholder="Address line 2" {...register(`addresses.${index}.line2`)} />
                <Input placeholder="City" {...register(`addresses.${index}.city`)} />
                <Input placeholder="State / region" {...register(`addresses.${index}.state`)} />
                <Input placeholder="Postal code" {...register(`addresses.${index}.postalCode`)} />
                <Input placeholder="Country" {...register(`addresses.${index}.country`)} />
              </div>
              {(errors.addresses?.[index]?.line1 || errors.addresses?.[index]?.city || errors.addresses?.[index]?.country) && (
                <p className="text-xs text-destructive">Line 1, city and country are required.</p>
              )}
              <div className="flex items-center justify-between">
                <label className="flex items-center gap-2 text-sm text-muted-foreground">
                  <input type="checkbox" {...register(`addresses.${index}.isDefault`)} />
                  Default address
                </label>
                <Button type="button" variant="ghost" size="sm" onClick={() => remove(index)}>
                  <Trash2 className="size-4" />
                  Remove
                </Button>
              </div>
            </div>
          ))}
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
            {mutation.isPending ? 'Saving…' : isEdit ? 'Save changes' : 'Create supplier'}
          </Button>
        </div>
      </form>
    </Dialog>
  )
}
