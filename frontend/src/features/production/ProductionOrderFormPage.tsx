import { useForm, useFieldArray } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { isAxiosError } from 'axios'
import { z } from 'zod'
import { Plus, Trash2 } from 'lucide-react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import { Textarea } from '@/components/ui/textarea'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { listWarehouses } from '@/features/warehouses/api'
import { listProducts } from '@/features/products/api'
import { createProductionOrder } from './api'
import type { ApiErrorResponse } from '@/lib/api-client'

const itemSchema = z.object({
  componentId: z.string().min(1, 'Required'),
  quantityRequired: z.coerce.number().positive('Must be greater than 0'),
})
const orderSchema = z.object({
  productId: z.string().min(1, 'Required'),
  warehouseId: z.string().min(1, 'Required'),
  quantity: z.coerce.number().positive('Must be greater than 0'),
  startDate: z.string().min(1, 'Required'),
  notes: z.string().max(1000).optional().or(z.literal('')),
  items: z.array(itemSchema).min(1, 'At least one component is required'),
})
type OrderFormValues = z.infer<typeof orderSchema>

export default function ProductionOrderFormPage() {
  const navigate = useNavigate()

  const { data: warehouses } = useQuery({ queryKey: ['warehouses'], queryFn: listWarehouses })
  const { data: products } = useQuery({ queryKey: ['products', 'picker'], queryFn: () => listProducts({ page: 0, size: 200 }) })

  const {
    register,
    control,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<OrderFormValues>({
    resolver: zodResolver(orderSchema),
    defaultValues: {
      productId: '',
      warehouseId: '',
      quantity: 1,
      startDate: new Date().toISOString().slice(0, 10),
      notes: '',
      items: [{ componentId: '', quantityRequired: 1 }],
    },
  })
  const { fields, append, remove } = useFieldArray({ control, name: 'items' })

  const mutation = useMutation({
    mutationFn: (values: OrderFormValues) =>
      createProductionOrder({
        productId: values.productId,
        warehouseId: values.warehouseId,
        quantity: values.quantity,
        startDate: values.startDate,
        notes: values.notes || null,
        items: values.items,
      }),
    onSuccess: (order) => navigate(`/production-orders/${order.id}`),
  })

  const serverError =
    isAxiosError<ApiErrorResponse>(mutation.error) && mutation.error.response?.data?.message
      ? mutation.error.response.data.message
      : mutation.isError
        ? 'Failed to create production order.'
        : null

  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-2xl font-semibold">New production order</h1>

      <form onSubmit={handleSubmit((values) => mutation.mutate(values))} noValidate className="flex flex-col gap-4">
        <Card>
          <CardHeader>
            <CardTitle className="text-base font-medium">Order details</CardTitle>
          </CardHeader>
          <CardContent className="grid grid-cols-2 gap-4">
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="productId">Product to manufacture</Label>
              <Select id="productId" aria-invalid={!!errors.productId} {...register('productId')}>
                <option value="">Select a product…</option>
                {products?.content.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.sku} — {p.name}
                  </option>
                ))}
              </Select>
              {errors.productId && <p className="text-xs text-destructive">{errors.productId.message}</p>}
            </div>
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="quantity">Quantity to produce</Label>
              <Input id="quantity" type="number" step="0.01" min="0.01" aria-invalid={!!errors.quantity} {...register('quantity')} />
              {errors.quantity && <p className="text-xs text-destructive">{errors.quantity.message}</p>}
            </div>
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="warehouseId">Warehouse</Label>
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
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="startDate">Start date</Label>
              <Input id="startDate" type="date" aria-invalid={!!errors.startDate} {...register('startDate')} />
              {errors.startDate && <p className="text-xs text-destructive">{errors.startDate.message}</p>}
            </div>
            <div className="col-span-2 flex flex-col gap-1.5">
              <Label htmlFor="notes">Notes</Label>
              <Textarea id="notes" {...register('notes')} />
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex-row items-center justify-between space-y-0">
            <CardTitle className="text-base font-medium">Components</CardTitle>
            <Button type="button" variant="outline" size="sm" onClick={() => append({ componentId: '', quantityRequired: 1 })}>
              <Plus className="size-4" />
              Add component
            </Button>
          </CardHeader>
          <CardContent className="flex flex-col gap-3">
            {errors.items?.message && <p className="text-sm text-destructive">{errors.items.message}</p>}
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Component</TableHead>
                  <TableHead className="w-32">Quantity required</TableHead>
                  <TableHead className="w-10" />
                </TableRow>
              </TableHeader>
              <TableBody>
                {fields.map((field, index) => (
                  <TableRow key={field.id}>
                    <TableCell>
                      <Select aria-invalid={!!errors.items?.[index]?.componentId} {...register(`items.${index}.componentId`)}>
                        <option value="">Select a component…</option>
                        {products?.content.map((p) => (
                          <option key={p.id} value={p.id}>
                            {p.sku} — {p.name}
                          </option>
                        ))}
                      </Select>
                    </TableCell>
                    <TableCell>
                      <Input type="number" step="0.01" min="0.01" {...register(`items.${index}.quantityRequired`)} />
                    </TableCell>
                    <TableCell>
                      <Button
                        type="button"
                        variant="ghost"
                        size="icon"
                        onClick={() => remove(index)}
                        disabled={fields.length === 1}
                        aria-label="Remove component"
                      >
                        <Trash2 className="size-4" />
                      </Button>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </CardContent>
        </Card>

        {serverError && (
          <p role="alert" className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">
            {serverError}
          </p>
        )}

        <div className="flex justify-end gap-2">
          <Button type="button" variant="outline" onClick={() => navigate('/production-orders')}>
            Cancel
          </Button>
          <Button type="submit" disabled={isSubmitting || mutation.isPending}>
            {mutation.isPending ? 'Creating…' : 'Create production order'}
          </Button>
        </div>
      </form>
    </div>
  )
}
