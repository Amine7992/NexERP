import { useState } from 'react'
import { useQuery, keepPreviousData } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { Plus } from 'lucide-react'
import { Link } from 'react-router-dom'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { Badge } from '@/components/ui/badge'
import { Skeleton } from '@/components/ui/skeleton'
import { Button, buttonVariants } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { useAuthStore } from '@/stores/auth-store'
import { listSalesOrders } from './api'
import type { SalesOrderStatus } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const PAGE_SIZE = 10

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

export default function SalesOrdersPage() {
  const [page, setPage] = useState(0)
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState<SalesOrderStatus | ''>('')

  const hasPermission = useAuthStore((state) => state.hasPermission)
  const canCreate = hasPermission('sales.create')

  const { data, isPending, isError, error, isFetching } = useQuery({
    queryKey: ['sales-orders', { page, search, status }],
    queryFn: () => listSalesOrders({ page, size: PAGE_SIZE, search: search || undefined, status: status || undefined }),
    placeholderData: keepPreviousData,
  })

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-semibold">Sales orders</h1>
        {canCreate && (
          <Link to="/sales-orders/new" className={buttonVariants()}>
            <Plus className="size-4" />
            New sales order
          </Link>
        )}
      </div>

      <Card>
        <CardHeader className="flex-row flex-wrap items-center justify-between gap-3 space-y-0">
          <CardTitle className="text-base font-medium">All sales orders</CardTitle>
          <div className="flex flex-wrap gap-2">
            <Input
              placeholder="Search by order number…"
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
                setStatus(event.target.value as SalesOrderStatus | '')
                setPage(0)
              }}
              className="w-40"
            >
              <option value="">All statuses</option>
              {(['DRAFT', 'CONFIRMED', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'COMPLETED', 'CANCELLED'] as SalesOrderStatus[]).map(
                (s) => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ),
              )}
            </Select>
          </div>
        </CardHeader>
        <CardContent>
          {isError ? (
            <p className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">
              {isAxiosError<ApiErrorResponse>(error) && error.response?.data?.message
                ? error.response.data.message
                : 'Failed to load sales orders.'}
            </p>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Order #</TableHead>
                  <TableHead>Customer</TableHead>
                  <TableHead>Warehouse</TableHead>
                  <TableHead>Subtotal</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Date</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {isPending
                  ? Array.from({ length: 5 }).map((_, i) => (
                      <TableRow key={i}>
                        <TableCell colSpan={6}>
                          <Skeleton className="h-5 w-full" />
                        </TableCell>
                      </TableRow>
                    ))
                  : data!.content.map((order) => (
                      <TableRow key={order.id} className="cursor-pointer">
                        <TableCell className="font-medium">
                          <Link to={`/sales-orders/${order.id}`} className="hover:underline">
                            {order.orderNumber}
                          </Link>
                        </TableCell>
                        <TableCell className="text-muted-foreground">{order.customerName}</TableCell>
                        <TableCell className="text-muted-foreground">{order.warehouseName}</TableCell>
                        <TableCell>{currency(order.subtotal)}</TableCell>
                        <TableCell>
                          <Badge variant={statusVariant[order.status]}>{order.status}</Badge>
                        </TableCell>
                        <TableCell className="text-muted-foreground">{new Date(order.orderDate).toLocaleDateString()}</TableCell>
                      </TableRow>
                    ))}
                {!isPending && data!.content.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={6} className="py-8 text-center text-muted-foreground">
                      No sales orders found.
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
    </div>
  )
}
