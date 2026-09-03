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
import { Textarea } from '@/components/ui/textarea'
import { createProduct, updateProduct } from './api'
import { listCategories } from '@/features/categories/api'
import type { ProductResponse } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const productSchema = z.object({
  sku: z.string().min(1, 'Required').max(50),
  name: z.string().min(1, 'Required').max(200),
  description: z.string().max(1000).optional().or(z.literal('')),
  categoryId: z.string().optional().or(z.literal('')),
  unitOfMeasure: z.string().min(1, 'Required').max(20),
  costPrice: z.coerce.number().min(0, 'Must be 0 or more'),
  unitPrice: z.coerce.number().min(0, 'Must be 0 or more'),
  reorderPoint: z.coerce.number().int().min(0, 'Must be 0 or more'),
  status: z.enum(['ACTIVE', 'DISCONTINUED']),
})
type ProductFormValues = z.infer<typeof productSchema>

interface ProductFormDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  product?: ProductResponse
}

export function ProductFormDialog({ open, onOpenChange, product }: ProductFormDialogProps) {
  const queryClient = useQueryClient()
  const isEdit = !!product

  const { data: categories } = useQuery({ queryKey: ['categories'], queryFn: listCategories, enabled: open })

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<ProductFormValues>({
    resolver: zodResolver(productSchema),
    defaultValues: {
      sku: '',
      name: '',
      description: '',
      categoryId: '',
      unitOfMeasure: 'unit',
      costPrice: 0,
      unitPrice: 0,
      reorderPoint: 0,
      status: 'ACTIVE',
    },
  })

  useEffect(() => {
    if (open) {
      reset(
        product
          ? {
              sku: product.sku,
              name: product.name,
              description: product.description ?? '',
              categoryId: product.categoryId ?? '',
              unitOfMeasure: product.unitOfMeasure,
              costPrice: product.costPrice,
              unitPrice: product.unitPrice,
              reorderPoint: product.reorderPoint,
              status: product.status,
            }
          : {
              sku: '',
              name: '',
              description: '',
              categoryId: '',
              unitOfMeasure: 'unit',
              costPrice: 0,
              unitPrice: 0,
              reorderPoint: 0,
              status: 'ACTIVE',
            },
      )
    }
  }, [open, product, reset])

  const mutation = useMutation({
    mutationFn: (values: ProductFormValues) => {
      const shared = {
        name: values.name,
        description: values.description || null,
        categoryId: values.categoryId || null,
        unitOfMeasure: values.unitOfMeasure,
        costPrice: values.costPrice,
        unitPrice: values.unitPrice,
        reorderPoint: values.reorderPoint,
      }
      return isEdit
        ? updateProduct(product.id, { ...shared, status: values.status })
        : createProduct({ ...shared, sku: values.sku })
    },
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['products'] })
      onOpenChange(false)
    },
  })

  const serverError =
    isAxiosError<ApiErrorResponse>(mutation.error) && mutation.error.response?.data?.message
      ? mutation.error.response.data.message
      : mutation.isError
        ? 'Failed to save product.'
        : null

  return (
    <Dialog open={open} onOpenChange={onOpenChange} title={isEdit ? 'Edit product' : 'New product'} className="max-w-2xl">
      <form onSubmit={handleSubmit((values) => mutation.mutate(values))} noValidate className="flex flex-col gap-4">
        <div className="grid grid-cols-2 gap-4">
          {!isEdit && (
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="sku">SKU</Label>
              <Input id="sku" aria-invalid={!!errors.sku} {...register('sku')} />
              {errors.sku && <p className="text-xs text-destructive">{errors.sku.message}</p>}
            </div>
          )}
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="name">Name</Label>
            <Input id="name" aria-invalid={!!errors.name} {...register('name')} />
            {errors.name && <p className="text-xs text-destructive">{errors.name.message}</p>}
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="categoryId">Category</Label>
            <Select id="categoryId" {...register('categoryId')}>
              <option value="">None</option>
              {categories?.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </Select>
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="unitOfMeasure">Unit of measure</Label>
            <Input id="unitOfMeasure" aria-invalid={!!errors.unitOfMeasure} {...register('unitOfMeasure')} />
            {errors.unitOfMeasure && <p className="text-xs text-destructive">{errors.unitOfMeasure.message}</p>}
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="costPrice">Cost price</Label>
            <Input id="costPrice" type="number" step="0.01" min="0" aria-invalid={!!errors.costPrice} {...register('costPrice')} />
            {errors.costPrice && <p className="text-xs text-destructive">{errors.costPrice.message}</p>}
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="unitPrice">Unit price</Label>
            <Input id="unitPrice" type="number" step="0.01" min="0" aria-invalid={!!errors.unitPrice} {...register('unitPrice')} />
            {errors.unitPrice && <p className="text-xs text-destructive">{errors.unitPrice.message}</p>}
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="reorderPoint">Reorder point</Label>
            <Input id="reorderPoint" type="number" step="1" min="0" aria-invalid={!!errors.reorderPoint} {...register('reorderPoint')} />
            {errors.reorderPoint && <p className="text-xs text-destructive">{errors.reorderPoint.message}</p>}
          </div>
          {isEdit && (
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="status">Status</Label>
              <Select id="status" {...register('status')}>
                <option value="ACTIVE">Active</option>
                <option value="DISCONTINUED">Discontinued</option>
              </Select>
            </div>
          )}
        </div>

        <div className="flex flex-col gap-1.5">
          <Label htmlFor="description">Description</Label>
          <Textarea id="description" {...register('description')} />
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
            {mutation.isPending ? 'Saving…' : isEdit ? 'Save changes' : 'Create product'}
          </Button>
        </div>
      </form>
    </Dialog>
  )
}
