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
import { listSuppliers } from '@/features/suppliers/api'
import { listWarehouses } from '@/features/warehouses/api'
import { listProducts } from '@/features/products/api'
import { createPurchaseOrder } from './api'
import type { ApiErrorResponse } from '@/lib/api-client'

const itemSchema = z.object({
  productId: z.string().min(1, 'Required'),
  quantity: z.coerce.number().positive('Must be greater than 0'),
  unitCost: z.coerce.number().min(0, 'Must be 0 or more'),
})
const orderSchema = z.object({
  supplierId: z.string().min(1, 'Required'),
  warehouseId: z.string().min(1, 'Required'),
  notes: z.string().max(1000).optional().or(z.literal('')),
  items: z.array(itemSchema).min(1, 'At least one item is required'),
})
type OrderFormValues = z.infer<typeof orderSchema>

const currency = (value: number) => value.toLocaleString(undefined, { style: 'currency', currency: 'USD' })

export default function PurchaseOrderFormPage() {
  const navigate = useNavigate()

  const { data: suppliers } = useQuery({ queryKey: ['suppliers', 'picker'], queryFn: () => listSuppliers({ page: 0, size: 200 }) })
  const { data: warehouses } = useQuery({ queryKey: ['warehouses'], queryFn: listWarehouses })
  const { data: products } = useQuery({ queryKey: ['products', 'picker'], queryFn: () => listProducts({ page: 0, size: 200 }) })

  const {
    register,
    control,
    handleSubmit,
    watch,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm<OrderFormValues>({
    resolver: zodResolver(orderSchema),
    defaultValues: { supplierId: '', warehouseId: '', notes: '', items: [{ productId: '', quantity: 1, unitCost: 0 }] },
  })
  const { fields, append, remove } = useFieldArray({ control, name: 'items' })
  const items = watch('items')

  const productById = new Map((products?.content ?? []).map((p) => [p.id, p]))
  const subtotal = items.reduce((sum, item) => sum + (Number(item.quantity) || 0) * (Number(item.unitCost) || 0), 0)

  const mutation = useMutation({
    mutationFn: (values: OrderFormValues) =>
      createPurchaseOrder({
        supplierId: values.supplierId,
        warehouseId: values.warehouseId,
        notes: values.notes || null,
        items: values.items,
      }),
    onSuccess: (order) => navigate(`/purchase-orders/${order.id}`),
  })

  const serverError =
    isAxiosError<ApiErrorResponse>(mutation.error) && mutation.error.response?.data?.message
      ? mutation.error.response.data.message
      : mutation.isError
        ? 'Failed to create purchase order.'
        : null

  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-2xl font-semibold">New purchase order</h1>

      <form onSubmit={handleSubmit((values) => mutation.mutate(values))} noValidate className="flex flex-col gap-4">
        <Card>
          <CardHeader>
            <CardTitle className="text-base font-medium">Order details</CardTitle>
          </CardHeader>
          <CardContent className="grid grid-cols-2 gap-4">
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="supplierId">Supplier</Label>
              <Select id="supplierId" aria-invalid={!!errors.supplierId} {...register('supplierId')}>
                <option value="">Select a supplier…</option>
                {suppliers?.content.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.name}
                  </option>
                ))}
              </Select>
              {errors.supplierId && <p className="text-xs text-destructive">{errors.supplierId.message}</p>}
            </div>
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="warehouseId">Receiving warehouse</Label>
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
            <div className="col-span-2 flex flex-col gap-1.5">
              <Label htmlFor="notes">Notes</Label>
              <Textarea id="notes" {...register('notes')} />
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex-row items-center justify-between space-y-0">
            <CardTitle className="text-base font-medium">Line items</CardTitle>
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={() => append({ productId: '', quantity: 1, unitCost: 0 })}
            >
              <Plus className="size-4" />
              Add item
            </Button>
          </CardHeader>
          <CardContent className="flex flex-col gap-3">
            {errors.items?.message && <p className="text-sm text-destructive">{errors.items.message}</p>}
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Product</TableHead>
                  <TableHead className="w-28">Quantity</TableHead>
                  <TableHead className="w-32">Unit cost</TableHead>
                  <TableHead className="w-32">Line total</TableHead>
                  <TableHead className="w-10" />
                </TableRow>
              </TableHeader>
              <TableBody>
                {fields.map((field, index) => {
                  const lineTotal = (Number(items[index]?.quantity) || 0) * (Number(items[index]?.unitCost) || 0)
                  return (
                    <TableRow key={field.id}>
                      <TableCell>
                        <Select
                          aria-invalid={!!errors.items?.[index]?.productId}
                          {...register(`items.${index}.productId`, {
                            onChange: (e) => {
                              const product = productById.get(e.target.value)
                              if (product) setValue(`items.${index}.unitCost`, product.costPrice)
                            },
                          })}
                        >
                          <option value="">Select a product…</option>
                          {products?.content.map((p) => (
                            <option key={p.id} value={p.id}>
                              {p.sku} — {p.name}
                            </option>
                          ))}
                        </Select>
                      </TableCell>
                      <TableCell>
                        <Input type="number" step="0.01" min="0.01" {...register(`items.${index}.quantity`)} />
                      </TableCell>
                      <TableCell>
                        <Input type="number" step="0.01" min="0" {...register(`items.${index}.unitCost`)} />
                      </TableCell>
                      <TableCell className="text-muted-foreground">{currency(lineTotal)}</TableCell>
                      <TableCell>
                        <Button
                          type="button"
                          variant="ghost"
                          size="icon"
                          onClick={() => remove(index)}
                          disabled={fields.length === 1}
                          aria-label="Remove line item"
                        >
                          <Trash2 className="size-4" />
                        </Button>
                      </TableCell>
                    </TableRow>
                  )
                })}
              </TableBody>
            </Table>
            <div className="flex justify-end text-sm font-medium">Subtotal: {currency(subtotal)}</div>
          </CardContent>
        </Card>

        {serverError && (
          <p role="alert" className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">
            {serverError}
          </p>
        )}

        <div className="flex justify-end gap-2">
          <Button type="button" variant="outline" onClick={() => navigate('/purchase-orders')}>
            Cancel
          </Button>
          <Button type="submit" disabled={isSubmitting || mutation.isPending}>
            {mutation.isPending ? 'Creating…' : 'Create purchase order'}
          </Button>
        </div>
      </form>
    </div>
  )
}
