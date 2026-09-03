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
  getProductionOrder,
  planProductionOrder,
  startProductionOrder,
  completeProductionOrder,
  cancelProductionOrder,
} from './api'
import type { ProductionOrderStatus } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const statusVariant: Record<ProductionOrderStatus, 'success' | 'secondary' | 'warning' | 'destructive' | 'outline'> = {
  DRAFT: 'outline',
  PLANNED: 'secondary',
  IN_PROGRESS: 'warning',
  COMPLETED: 'success',
  CANCELLED: 'destructive',
}

export default function ProductionOrderDetailPage() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const hasPermission = useAuthStore((state) => state.hasPermission)
  const canUpdate = hasPermission('production.update')

  const { data: order, isPending, isError, error } = useQuery({
    queryKey: ['production-orders', id],
    queryFn: () => getProductionOrder(id!),
    enabled: !!id,
  })

  const actionMutation = useMutation({
    mutationFn: (action: (orderId: string) => Promise<unknown>) => action(id!),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['production-orders'] }),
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
        {isAxiosError<ApiErrorResponse>(error) && error.response?.data?.message ? error.response.data.message : 'Production order not found.'}
      </p>
    )
  }

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center gap-3">
        <Button variant="ghost" size="icon" onClick={() => navigate('/production-orders')} aria-label="Back to production orders">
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
            <p className="text-muted-foreground">Product</p>
            <p className="font-medium">
              {order.productSku} — {order.productName}
            </p>
          </div>
          <div>
            <p className="text-muted-foreground">Warehouse</p>
            <p className="font-medium">{order.warehouseName}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Quantity</p>
            <p className="font-medium">{order.quantity}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Start date</p>
            <p className="font-medium">{new Date(order.startDate).toLocaleDateString()}</p>
          </div>
          {order.endDate && (
            <div>
              <p className="text-muted-foreground">End date</p>
              <p className="font-medium">{new Date(order.endDate).toLocaleDateString()}</p>
            </div>
          )}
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
          <CardTitle className="text-base font-medium">Components</CardTitle>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Component</TableHead>
                <TableHead>Quantity required</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {order.items.map((item) => (
                <TableRow key={item.id}>
                  <TableCell className="font-medium">
                    {item.componentSku} — {item.componentName}
                  </TableCell>
                  <TableCell>{item.quantityRequired}</TableCell>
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
          <Button onClick={() => actionMutation.mutate(planProductionOrder)} disabled={actionMutation.isPending}>
            Plan (reserve components)
          </Button>
        )}
        {canUpdate && order.status === 'PLANNED' && (
          <Button onClick={() => actionMutation.mutate(startProductionOrder)} disabled={actionMutation.isPending}>
            Start (consume components)
          </Button>
        )}
        {canUpdate && order.status === 'IN_PROGRESS' && (
          <Button onClick={() => actionMutation.mutate(completeProductionOrder)} disabled={actionMutation.isPending}>
            Complete (stock in product)
          </Button>
        )}
        {canUpdate && ['DRAFT', 'PLANNED'].includes(order.status) && (
          <Button
            variant="destructive"
            onClick={() => {
              if (confirm('Cancel this production order?')) actionMutation.mutate(cancelProductionOrder)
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
