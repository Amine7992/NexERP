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
  getPurchaseOrder,
  submitPurchaseOrder,
  approvePurchaseOrder,
  markOrderedPurchaseOrder,
  receivePurchaseOrder,
  completePurchaseOrder,
  cancelPurchaseOrder,
} from './api'
import type { PurchaseOrderStatus } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const statusVariant: Record<PurchaseOrderStatus, 'success' | 'secondary' | 'warning' | 'destructive' | 'outline'> = {
  DRAFT: 'outline',
  SUBMITTED: 'secondary',
  APPROVED: 'secondary',
  ORDERED: 'warning',
  RECEIVED: 'success',
  COMPLETED: 'success',
  CANCELLED: 'destructive',
}

const currency = (value: number) => value.toLocaleString(undefined, { style: 'currency', currency: 'USD' })

export default function PurchaseOrderDetailPage() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const hasPermission = useAuthStore((state) => state.hasPermission)
  const canUpdate = hasPermission('purchases.update')
  const canApprove = hasPermission('purchases.approve')

  const { data: order, isPending, isError, error } = useQuery({
    queryKey: ['purchase-orders', id],
    queryFn: () => getPurchaseOrder(id!),
    enabled: !!id,
  })

  const actionMutation = useMutation({
    mutationFn: (action: (orderId: string) => Promise<unknown>) => action(id!),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['purchase-orders'] })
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
        {isAxiosError<ApiErrorResponse>(error) && error.response?.data?.message ? error.response.data.message : 'Purchase order not found.'}
      </p>
    )
  }

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center gap-3">
        <Button variant="ghost" size="icon" onClick={() => navigate('/purchase-orders')} aria-label="Back to purchase orders">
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
            <p className="text-muted-foreground">Supplier</p>
            <p className="font-medium">{order.supplierName}</p>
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
                <TableHead>Unit cost</TableHead>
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
                  <TableCell>{currency(item.unitCost)}</TableCell>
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
          <Button onClick={() => actionMutation.mutate(submitPurchaseOrder)} disabled={actionMutation.isPending}>
            Submit
          </Button>
        )}
        {canApprove && order.status === 'SUBMITTED' && (
          <Button onClick={() => actionMutation.mutate(approvePurchaseOrder)} disabled={actionMutation.isPending}>
            Approve
          </Button>
        )}
        {canUpdate && order.status === 'APPROVED' && (
          <Button onClick={() => actionMutation.mutate(markOrderedPurchaseOrder)} disabled={actionMutation.isPending}>
            Mark ordered
          </Button>
        )}
        {canUpdate && order.status === 'ORDERED' && (
          <Button onClick={() => actionMutation.mutate(receivePurchaseOrder)} disabled={actionMutation.isPending}>
            Receive
          </Button>
        )}
        {canUpdate && order.status === 'RECEIVED' && (
          <Button onClick={() => actionMutation.mutate(completePurchaseOrder)} disabled={actionMutation.isPending}>
            Complete
          </Button>
        )}
        {canUpdate && ['DRAFT', 'SUBMITTED', 'APPROVED', 'ORDERED'].includes(order.status) && (
          <Button
            variant="destructive"
            onClick={() => {
              if (confirm('Cancel this purchase order?')) actionMutation.mutate(cancelPurchaseOrder)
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
