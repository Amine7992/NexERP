import { useState } from 'react'
import { useQuery, keepPreviousData } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { Plus } from 'lucide-react'
import { Link } from 'react-router-dom'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { Badge } from '@/components/ui/badge'
import { Skeleton } from '@/components/ui/skeleton'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { useAuthStore } from '@/stores/auth-store'
import { listShipments } from './api'
import { ShipmentFormDialog } from './ShipmentFormDialog'
import type { ShipmentStatus } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const PAGE_SIZE = 10

const statusVariant: Record<ShipmentStatus, 'success' | 'secondary' | 'warning' | 'destructive' | 'outline'> = {
  PENDING: 'outline',
  IN_TRANSIT: 'warning',
  DELIVERED: 'success',
  CANCELLED: 'destructive',
}

export default function ShipmentsPage() {
  const [page, setPage] = useState(0)
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState<ShipmentStatus | ''>('')
  const [dialogOpen, setDialogOpen] = useState(false)

  const hasPermission = useAuthStore((state) => state.hasPermission)
  const canCreate = hasPermission('logistics.create')

  const { data, isPending, isError, error, isFetching } = useQuery({
    queryKey: ['shipments', { page, search, status }],
    queryFn: () => listShipments({ page, size: PAGE_SIZE, search: search || undefined, status: status || undefined }),
    placeholderData: keepPreviousData,
  })

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-semibold">Shipments</h1>
        {canCreate && (
          <Button onClick={() => setDialogOpen(true)}>
            <Plus className="size-4" />
            New shipment
          </Button>
        )}
      </div>

      <Card>
        <CardHeader className="flex-row flex-wrap items-center justify-between gap-3 space-y-0">
          <CardTitle className="text-base font-medium">All shipments</CardTitle>
          <div className="flex flex-wrap gap-2">
            <Input
              placeholder="Search by shipment # or tracking #…"
              value={search}
              onChange={(event) => {
                setSearch(event.target.value)
                setPage(0)
              }}
              className="max-w-xs"
            />
            <Select
              value={status}
              onChange={(event) => {
                setStatus(event.target.value as ShipmentStatus | '')
                setPage(0)
              }}
              className="w-40"
            >
              <option value="">All statuses</option>
              {(['PENDING', 'IN_TRANSIT', 'DELIVERED', 'CANCELLED'] as ShipmentStatus[]).map((s) => (
                <option key={s} value={s}>
                  {s}
                </option>
              ))}
            </Select>
          </div>
        </CardHeader>
        <CardContent>
          {isError ? (
            <p className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">
              {isAxiosError<ApiErrorResponse>(error) && error.response?.data?.message
                ? error.response.data.message
                : 'Failed to load shipments.'}
            </p>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Shipment #</TableHead>
                  <TableHead>Sales order</TableHead>
                  <TableHead>Carrier</TableHead>
                  <TableHead>Tracking #</TableHead>
                  <TableHead>Status</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {isPending
                  ? Array.from({ length: 5 }).map((_, i) => (
                      <TableRow key={i}>
                        <TableCell colSpan={5}>
                          <Skeleton className="h-5 w-full" />
                        </TableCell>
                      </TableRow>
                    ))
                  : data!.content.map((shipment) => (
                      <TableRow key={shipment.id}>
                        <TableCell className="font-medium">
                          <Link to={`/shipments/${shipment.id}`} className="hover:underline">
                            {shipment.shipmentNumber}
                          </Link>
                        </TableCell>
                        <TableCell className="text-muted-foreground">{shipment.salesOrderNumber}</TableCell>
                        <TableCell className="text-muted-foreground">{shipment.carrier}</TableCell>
                        <TableCell className="text-muted-foreground">{shipment.trackingNumber ?? '—'}</TableCell>
                        <TableCell>
                          <Badge variant={statusVariant[shipment.status]}>{shipment.status}</Badge>
                        </TableCell>
                      </TableRow>
                    ))}
                {!isPending && data!.content.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={5} className="py-8 text-center text-muted-foreground">
                      No shipments found.
                    </TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
          )}

          {data && data.totalPages > 1 && (
            <div className="mt-4 flex items-center justify-between text-sm text-muted-foreground">
              <span>
                Page {data.page + 1} of {data.totalPages} · {data.totalElements} total
              </span>
              <div className="flex gap-2">
                <Button variant="outline" size="sm" disabled={page === 0 || isFetching} onClick={() => setPage((p) => Math.max(0, p - 1))}>
                  Previous
                </Button>
                <Button
                  variant="outline"
                  size="sm"
                  disabled={data.page + 1 >= data.totalPages || isFetching}
                  onClick={() => setPage((p) => p + 1)}
                >
                  Next
                </Button>
              </div>
            </div>
          )}
        </CardContent>
      </Card>

      <ShipmentFormDialog open={dialogOpen} onOpenChange={setDialogOpen} />
    </div>
  )
}
