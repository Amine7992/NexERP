import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useNavigate, useParams } from 'react-router-dom'
import { isAxiosError } from 'axios'
import { ArrowLeft } from 'lucide-react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { useAuthStore } from '@/stores/auth-store'
import { getShipment, dispatchShipment, deliverShipment, cancelShipment } from './api'
import type { ShipmentStatus } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const statusVariant: Record<ShipmentStatus, 'success' | 'secondary' | 'warning' | 'destructive' | 'outline'> = {
  PENDING: 'outline',
  IN_TRANSIT: 'warning',
  DELIVERED: 'success',
  CANCELLED: 'destructive',
}

export default function ShipmentDetailPage() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const hasPermission = useAuthStore((state) => state.hasPermission)
  const canUpdate = hasPermission('logistics.update')

  const { data: shipment, isPending, isError, error } = useQuery({
    queryKey: ['shipments', id],
    queryFn: () => getShipment(id!),
    enabled: !!id,
  })

  const actionMutation = useMutation({
    mutationFn: (action: (shipmentId: string) => Promise<unknown>) => action(id!),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['shipments'] }),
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

  if (isError || !shipment) {
    return (
      <p className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">
        {isAxiosError<ApiErrorResponse>(error) && error.response?.data?.message ? error.response.data.message : 'Shipment not found.'}
      </p>
    )
  }

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center gap-3">
        <Button variant="ghost" size="icon" onClick={() => navigate('/shipments')} aria-label="Back to shipments">
          <ArrowLeft className="size-4" />
        </Button>
        <h1 className="text-2xl font-semibold">{shipment.shipmentNumber}</h1>
        <Badge variant={statusVariant[shipment.status]}>{shipment.status}</Badge>
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="text-base font-medium">Details</CardTitle>
        </CardHeader>
        <CardContent className="grid grid-cols-2 gap-4 text-sm sm:grid-cols-4">
          <div>
            <p className="text-muted-foreground">Sales order</p>
            <p className="font-medium">{shipment.salesOrderNumber}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Carrier</p>
            <p className="font-medium">{shipment.carrier}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Tracking number</p>
            <p className="font-medium">{shipment.trackingNumber ?? '—'}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Shipped at</p>
            <p className="font-medium">{shipment.shippedAt ? new Date(shipment.shippedAt).toLocaleString() : '—'}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Delivered at</p>
            <p className="font-medium">{shipment.deliveredAt ? new Date(shipment.deliveredAt).toLocaleString() : '—'}</p>
          </div>
          {shipment.notes && (
            <div className="col-span-full">
              <p className="text-muted-foreground">Notes</p>
              <p className="font-medium">{shipment.notes}</p>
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
              </TableRow>
            </TableHeader>
            <TableBody>
              {shipment.items.map((item) => (
                <TableRow key={item.id}>
                  <TableCell className="font-medium">
                    {item.productSku} — {item.productName}
                  </TableCell>
                  <TableCell>{item.quantity}</TableCell>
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
        {canUpdate && shipment.status === 'PENDING' && (
          <Button onClick={() => actionMutation.mutate(dispatchShipment)} disabled={actionMutation.isPending}>
            Dispatch
          </Button>
        )}
        {canUpdate && shipment.status === 'IN_TRANSIT' && (
          <Button onClick={() => actionMutation.mutate(deliverShipment)} disabled={actionMutation.isPending}>
            Mark delivered
          </Button>
        )}
        {canUpdate && ['PENDING', 'IN_TRANSIT'].includes(shipment.status) && (
          <Button
            variant="destructive"
            onClick={() => {
              if (confirm('Cancel this shipment?')) actionMutation.mutate(cancelShipment)
            }}
            disabled={actionMutation.isPending}
          >
            Cancel
          </Button>
        )}
      </div>
    </div>
  )
}
