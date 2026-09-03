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
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { listCustomers } from '@/features/customers/api'
import { listSalesOrders } from '@/features/sales-orders/api'
import { createInvoice } from './api'
import type { ApiErrorResponse } from '@/lib/api-client'

const itemSchema = z.object({
  description: z.string().min(1, 'Required').max(500),
  quantity: z.coerce.number().positive('Must be greater than 0'),
  unitPrice: z.coerce.number().min(0, 'Must be 0 or more'),
})
const invoiceSchema = z
  .object({
    mode: z.enum(['FROM_ORDER', 'MANUAL']),
    customerId: z.string().optional().or(z.literal('')),
    salesOrderId: z.string().optional().or(z.literal('')),
    dueDate: z.string().optional().or(z.literal('')),
    tax: z.coerce.number().min(0, 'Must be 0 or more'),
    items: z.array(itemSchema),
  })
  .refine((v) => v.mode !== 'MANUAL' || !!v.customerId, { message: 'Required', path: ['customerId'] })
  .refine((v) => v.mode !== 'FROM_ORDER' || !!v.salesOrderId, { message: 'Required', path: ['salesOrderId'] })
  .refine((v) => v.mode !== 'MANUAL' || v.items.length > 0, { message: 'At least one item is required', path: ['items'] })
type InvoiceFormValues = z.infer<typeof invoiceSchema>

const currency = (value: number) => value.toLocaleString(undefined, { style: 'currency', currency: 'USD' })

export default function InvoiceFormPage() {
  const navigate = useNavigate()

  const { data: customers } = useQuery({ queryKey: ['customers', 'picker'], queryFn: () => listCustomers({ page: 0, size: 200 }) })
  const { data: salesOrders } = useQuery({ queryKey: ['sales-orders', 'picker'], queryFn: () => listSalesOrders({ page: 0, size: 200 }) })

  const {
    register,
    control,
    handleSubmit,
    watch,
    formState: { errors, isSubmitting },
  } = useForm<InvoiceFormValues>({
    resolver: zodResolver(invoiceSchema),
    defaultValues: {
      mode: 'MANUAL',
      customerId: '',
      salesOrderId: '',
      dueDate: '',
      tax: 0,
      items: [{ description: '', quantity: 1, unitPrice: 0 }],
    },
  })
  const { fields, append, remove } = useFieldArray({ control, name: 'items' })
  const mode = watch('mode')
  const items = watch('items')
  const tax = watch('tax')

  const subtotal = mode === 'MANUAL' ? items.reduce((sum, item) => sum + (Number(item.quantity) || 0) * (Number(item.unitPrice) || 0), 0) : null

  const mutation = useMutation({
    mutationFn: (values: InvoiceFormValues) => {
      if (values.mode === 'FROM_ORDER') {
        const order = salesOrders?.content.find((o) => o.id === values.salesOrderId)
        return createInvoice({
          customerId: order!.customerId,
          salesOrderId: values.salesOrderId!,
          dueDate: values.dueDate ? new Date(values.dueDate).toISOString() : null,
          tax: values.tax,
          items: null,
        })
      }
      return createInvoice({
        customerId: values.customerId!,
        salesOrderId: null,
        dueDate: values.dueDate ? new Date(values.dueDate).toISOString() : null,
        tax: values.tax,
        items: values.items,
      })
    },
    onSuccess: (invoice) => navigate(`/invoices/${invoice.id}`),
  })

  const serverError =
    isAxiosError<ApiErrorResponse>(mutation.error) && mutation.error.response?.data?.message
      ? mutation.error.response.data.message
      : mutation.isError
        ? 'Failed to create invoice.'
        : null

  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-2xl font-semibold">New invoice</h1>

      <form onSubmit={handleSubmit((values) => mutation.mutate(values))} noValidate className="flex flex-col gap-4">
        <Card>
          <CardHeader>
            <CardTitle className="text-base font-medium">Invoice details</CardTitle>
          </CardHeader>
          <CardContent className="grid grid-cols-2 gap-4">
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="mode">Source</Label>
              <Select id="mode" {...register('mode')}>
                <option value="MANUAL">Manual line items</option>
                <option value="FROM_ORDER">Generate from a sales order</option>
              </Select>
            </div>
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="dueDate">Due date</Label>
              <Input id="dueDate" type="date" {...register('dueDate')} />
            </div>

            {mode === 'FROM_ORDER' ? (
              <div className="col-span-2 flex flex-col gap-1.5">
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
            ) : (
              <div className="col-span-2 flex flex-col gap-1.5">
                <Label htmlFor="customerId">Customer</Label>
                <Select id="customerId" aria-invalid={!!errors.customerId} {...register('customerId')}>
                  <option value="">Select a customer…</option>
                  {customers?.content.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.name}
                    </option>
                  ))}
                </Select>
                {errors.customerId && <p className="text-xs text-destructive">{errors.customerId.message}</p>}
              </div>
            )}

            <div className="flex flex-col gap-1.5">
              <Label htmlFor="tax">Tax</Label>
              <Input id="tax" type="number" step="0.01" min="0" aria-invalid={!!errors.tax} {...register('tax')} />
              {errors.tax && <p className="text-xs text-destructive">{errors.tax.message}</p>}
            </div>
          </CardContent>
        </Card>

        {mode === 'MANUAL' && (
          <Card>
            <CardHeader className="flex-row items-center justify-between space-y-0">
              <CardTitle className="text-base font-medium">Line items</CardTitle>
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={() => append({ description: '', quantity: 1, unitPrice: 0 })}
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
                    <TableHead>Description</TableHead>
                    <TableHead className="w-28">Quantity</TableHead>
                    <TableHead className="w-32">Unit price</TableHead>
                    <TableHead className="w-32">Line total</TableHead>
                    <TableHead className="w-10" />
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {fields.map((field, index) => {
                    const lineTotal = (Number(items[index]?.quantity) || 0) * (Number(items[index]?.unitPrice) || 0)
                    return (
                      <TableRow key={field.id}>
                        <TableCell>
                          <Input {...register(`items.${index}.description`)} />
                        </TableCell>
                        <TableCell>
                          <Input type="number" step="0.01" min="0.01" {...register(`items.${index}.quantity`)} />
                        </TableCell>
                        <TableCell>
                          <Input type="number" step="0.01" min="0" {...register(`items.${index}.unitPrice`)} />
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
              {subtotal !== null && (
                <div className="flex flex-col items-end gap-1 text-sm">
                  <span className="text-muted-foreground">Subtotal: {currency(subtotal)}</span>
                  <span className="font-medium">Total: {currency(subtotal + (Number(tax) || 0))}</span>
                </div>
              )}
            </CardContent>
          </Card>
        )}

        {serverError && (
          <p role="alert" className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">
            {serverError}
          </p>
        )}

        <div className="flex justify-end gap-2">
          <Button type="button" variant="outline" onClick={() => navigate('/invoices')}>
            Cancel
          </Button>
          <Button type="submit" disabled={isSubmitting || mutation.isPending}>
            {mutation.isPending ? 'Creating…' : 'Create invoice'}
          </Button>
        </div>
      </form>
    </div>
  )
}
