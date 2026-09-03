import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useNavigate, useParams } from 'react-router-dom'
import { isAxiosError } from 'axios'
import { ArrowLeft } from 'lucide-react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { useAuthStore } from '@/stores/auth-store'
import {
  getSalesOrder,
  confirmSalesOrder,
  processSalesOrder,
  shipSalesOrder,
  deliverSalesOrder,
  completeSalesOrder,
  cancelSalesOrder,
} from './api'
import type { SalesOrderStatus } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const statusVariant: Record<SalesOrderStatus, 'success' | 'secondary' | 'warning' | 'destructive' | 'outline'> = {
  DRAFT: 'outline',
  CONFIRMED: 'secondary',
  PROCESSING: 'warning',
  SHIPPED: 'warning',
  DELIVERED: 'success',
  COMPLETED: 'success',
  CANCELLED: 'destructive',
}

const currency = (value: number) => value.toLocaleString(undefined, { style: 'currency', currency: 'USD' })

export default function SalesOrderDetailPage() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const hasPermission = useAuthStore((state) => state.hasPermission)
  const canUpdate = hasPermission('sales.update')
  const canCancel = hasPermission('sales.cancel')

  const { data: order, isPending, isError, error } = useQuery({
    queryKey: ['sales-orders', id],
    queryFn: () => getSalesOrder(id!),
    enabled: !!id,
  })

  const actionMutation = useMutation({
    mutationFn: (action: (orderId: string) => Promise<unknown>) => action(id!),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['sales-orders'] })
    },
  })

  const serverError =
    isAxiosError<ApiErrorResponse>(actionMutation.error) && actionMutation.error.response?.data?.message
      ? actionMutation.error.response.data.message
      : actionMutation.isError
        ? 'Action failed.'
        : null

  if (isPending) {
    return <p className="text-sm text-muted-foreground">Loading…</p>
  }

  if (isError || !order) {
    return (
      <p className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">
        {isAxiosError<ApiErrorResponse>(error) && error.response?.data?.message ? error.response.data.message : 'Sales order not found.'}
      </p>
    )
  }

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center gap-3">
        <Button variant="ghost" size="icon" onClick={() => navigate('/sales-orders')} aria-label="Back to sales orders">
          <ArrowLeft className="size-4" />
        </Button>
        <h1 className="text-2xl font-semibold">{order.orderNumber}</h1>
        <Badge variant={statusVariant[order.status]}>{order.status}</Badge>
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="text-base font-medium">Order details</CardTitle>
        </CardHeader>
        <CardContent className="grid grid-cols-2 gap-4 text-sm sm:grid-cols-4">
          <div>
            <p className="text-muted-foreground">Customer</p>
            <p className="font-medium">{order.customerName}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Warehouse</p>
            <p className="font-medium">{order.warehouseName}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Order date</p>
            <p className="font-medium">{new Date(order.orderDate).toLocaleDateString()}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Subtotal</p>
            <p className="font-medium">{currency(order.subtotal)}</p>
          </div>
          {order.notes && (
            <div className="col-span-full">
              <p className="text-muted-foreground">Notes</p>
              <p className="font-medium">{order.notes}</p>
            </div>
          )}
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="text-base font-medium">Items</CardTitle>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Product</TableHead>
                <TableHead>Quantity</TableHead>
                <TableHead>Unit price</TableHead>
                <TableHead>Line total</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {order.items.map((item) => (
                <TableRow key={item.id}>
                  <TableCell className="font-medium">
                    {item.productSku} — {item.productName}
                  </TableCell>
                  <TableCell>{item.quantity}</TableCell>
                  <TableCell>{currency(item.unitPrice)}</TableCell>
                  <TableCell>{currency(item.lineTotal)}</TableCell>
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
        {canUpdate && order.status === 'DRAFT' && (
          <Button onClick={() => actionMutation.mutate(confirmSalesOrder)} disabled={actionMutation.isPending}>
            Confirm
          </Button>
        )}
        {canUpdate && order.status === 'CONFIRMED' && (
          <Button variant="secondary" onClick={() => actionMutation.mutate(processSalesOrder)} disabled={actionMutation.isPending}>
            Mark processing
          </Button>
        )}
        {canUpdate && (order.status === 'CONFIRMED' || order.status === 'PROCESSING') && (
          <Button onClick={() => actionMutation.mutate(shipSalesOrder)} disabled={actionMutation.isPending}>
            Ship
          </Button>
        )}
        {canUpdate && order.status === 'SHIPPED' && (
          <Button onClick={() => actionMutation.mutate(deliverSalesOrder)} disabled={actionMutation.isPending}>
            Mark delivered
          </Button>
        )}
        {canUpdate && order.status === 'DELIVERED' && (
          <Button onClick={() => actionMutation.mutate(completeSalesOrder)} disabled={actionMutation.isPending}>
            Complete
          </Button>
        )}
        {canCancel && ['DRAFT', 'CONFIRMED', 'PROCESSING'].includes(order.status) && (
          <Button
            variant="destructive"
            onClick={() => {
              if (confirm('Cancel this sales order?')) actionMutation.mutate(cancelSalesOrder)
            }}
            disabled={actionMutation.isPending}
          >
            Cancel order
          </Button>
        )}
      </div>
    </div>
  )
}
