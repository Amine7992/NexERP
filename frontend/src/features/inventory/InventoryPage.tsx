import { useState } from 'react'
import { useQuery, keepPreviousData } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { Plus } from 'lucide-react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { Badge } from '@/components/ui/badge'
import { Skeleton } from '@/components/ui/skeleton'
import { Button } from '@/components/ui/button'
import { Select } from '@/components/ui/select'
import { cn } from '@/lib/utils'
import { useAuthStore } from '@/stores/auth-store'
import { listStock, listLowStock, listMovements } from './api'
import { listProducts } from '@/features/products/api'
import { listWarehouses } from '@/features/warehouses/api'
import { StockActionDialog } from './StockActionDialog'
import type { ApiErrorResponse } from '@/lib/api-client'

const PAGE_SIZE = 10

type Tab = 'stock' | 'low-stock' | 'movements'

const movementLabels: Record<string, string> = {
  STOCK_IN: 'Stock in',
  STOCK_OUT: 'Stock out',
  TRANSFER_OUT: 'Transfer out',
  TRANSFER_IN: 'Transfer in',
  ADJUSTMENT_INCREASE: 'Adjustment +',
  ADJUSTMENT_DECREASE: 'Adjustment -',
  RESERVATION: 'Reservation',
  RESERVATION_RELEASE: 'Reservation release',
}

export default function InventoryPage() {
  const [tab, setTab] = useState<Tab>('stock')
  const [productId, setProductId] = useState('')
  const [warehouseId, setWarehouseId] = useState('')
  const [page, setPage] = useState(0)
  const [dialogOpen, setDialogOpen] = useState(false)

  const hasPermission = useAuthStore((state) => state.hasPermission)
  const canUpdate = hasPermission('inventory.update')

  const { data: products } = useQuery({ queryKey: ['products', 'picker'], queryFn: () => listProducts({ page: 0, size: 200 }) })
  const { data: warehouses } = useQuery({ queryKey: ['warehouses'], queryFn: listWarehouses })
  const productName = new Map((products?.content ?? []).map((p) => [p.id, `${p.sku} — ${p.name}`]))
  const warehouseName = new Map((warehouses ?? []).map((w) => [w.id, w.name]))

  const stockQuery = useQuery({
    queryKey: ['inventory', 'stock', { page, productId, warehouseId }],
    queryFn: () => listStock({ page, size: PAGE_SIZE, productId: productId || undefined, warehouseId: warehouseId || undefined }),
    placeholderData: keepPreviousData,
    enabled: tab === 'stock',
  })

  const lowStockQuery = useQuery({
    queryKey: ['inventory', 'low-stock'],
    queryFn: listLowStock,
    enabled: tab === 'low-stock',
  })

  const movementsQuery = useQuery({
    queryKey: ['inventory', 'movements', { page, productId, warehouseId }],
    queryFn: () => listMovements({ page, size: PAGE_SIZE, productId: productId || undefined, warehouseId: warehouseId || undefined }),
    placeholderData: keepPreviousData,
    enabled: tab === 'movements',
  })

  const activeQuery = tab === 'stock' ? stockQuery : tab === 'movements' ? movementsQuery : lowStockQuery
  const errorMessage =
    isAxiosError<ApiErrorResponse>(activeQuery.error) && activeQuery.error.response?.data?.message
      ? activeQuery.error.response.data.message
      : 'Failed to load inventory data.'

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-semibold">Inventory</h1>
        {canUpdate && (
          <Button onClick={() => setDialogOpen(true)}>
            <Plus className="size-4" />
            Record movement
          </Button>
        )}
      </div>

      <div className="flex gap-1 border-b border-border">
        {(['stock', 'low-stock', 'movements'] as Tab[]).map((t) => (
          <button
            key={t}
            onClick={() => {
              setTab(t)
              setPage(0)
            }}
            className={cn(
              'px-3 py-2 text-sm font-medium transition-colors border-b-2 -mb-px',
              tab === t ? 'border-primary text-foreground' : 'border-transparent text-muted-foreground hover:text-foreground',
            )}
          >
            {t === 'stock' ? 'Stock levels' : t === 'low-stock' ? 'Low stock' : 'Movement history'}
          </button>
        ))}
      </div>

      <Card>
        <CardHeader className="flex-row flex-wrap items-center justify-between gap-3 space-y-0">
          <CardTitle className="text-base font-medium">
            {tab === 'stock' ? 'Stock levels' : tab === 'low-stock' ? 'Products at or below reorder point' : 'Movement history'}
          </CardTitle>
          {tab !== 'low-stock' && (
            <div className="flex flex-wrap gap-2">
              <Select
                value={productId}
                onChange={(e) => {
                  setProductId(e.target.value)
                  setPage(0)
                }}
                className="w-48"
              >
                <option value="">All products</option>
                {products?.content.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.sku} — {p.name}
                  </option>
                ))}
              </Select>
              <Select
                value={warehouseId}
                onChange={(e) => {
                  setWarehouseId(e.target.value)
                  setPage(0)
                }}
                className="w-40"
              >
                <option value="">All warehouses</option>
                {warehouses?.map((w) => (
                  <option key={w.id} value={w.id}>
                    {w.name}
                  </option>
                ))}
              </Select>
            </div>
          )}
        </CardHeader>
        <CardContent>
          {activeQuery.isError ? (
            <p className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">{errorMessage}</p>
          ) : tab === 'low-stock' ? (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Product</TableHead>
                  <TableHead>Warehouse</TableHead>
                  <TableHead>On hand</TableHead>
                  <TableHead>Reserved</TableHead>
                  <TableHead>Available</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {lowStockQuery.isPending
                  ? Array.from({ length: 4 }).map((_, i) => (
                      <TableRow key={i}>
                        <TableCell colSpan={5}>
                          <Skeleton className="h-5 w-full" />
                        </TableCell>
                      </TableRow>
                    ))
                  : lowStockQuery.data!.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell className="font-medium">
                          {row.productSku} — {row.productName}
                        </TableCell>
                        <TableCell className="text-muted-foreground">{row.warehouseName}</TableCell>
                        <TableCell>{row.quantityOnHand}</TableCell>
                        <TableCell className="text-muted-foreground">{row.quantityReserved}</TableCell>
                        <TableCell>
                          <Badge variant="warning">{row.quantityAvailable}</Badge>
                        </TableCell>
                      </TableRow>
                    ))}
                {!lowStockQuery.isPending && lowStockQuery.data!.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={5} className="py-8 text-center text-muted-foreground">
                      Nothing is at or below its reorder point.
                    </TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
          ) : tab === 'stock' ? (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Product</TableHead>
                  <TableHead>Warehouse</TableHead>
                  <TableHead>On hand</TableHead>
                  <TableHead>Reserved</TableHead>
                  <TableHead>Available</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {stockQuery.isPending
                  ? Array.from({ length: 5 }).map((_, i) => (
                      <TableRow key={i}>
                        <TableCell colSpan={5}>
                          <Skeleton className="h-5 w-full" />
                        </TableCell>
                      </TableRow>
                    ))
                  : stockQuery.data!.content.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell className="font-medium">
                          {row.productSku} — {row.productName}
                        </TableCell>
                        <TableCell className="text-muted-foreground">{row.warehouseName}</TableCell>
                        <TableCell>{row.quantityOnHand}</TableCell>
                        <TableCell className="text-muted-foreground">{row.quantityReserved}</TableCell>
                        <TableCell>{row.quantityAvailable}</TableCell>
                      </TableRow>
                    ))}
                {!stockQuery.isPending && stockQuery.data!.content.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={5} className="py-8 text-center text-muted-foreground">
                      No stock records found.
                    </TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Type</TableHead>
                  <TableHead>Product</TableHead>
                  <TableHead>Warehouse</TableHead>
                  <TableHead>Quantity</TableHead>
                  <TableHead>Reason</TableHead>
                  <TableHead>Date</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {movementsQuery.isPending
                  ? Array.from({ length: 5 }).map((_, i) => (
                      <TableRow key={i}>
                        <TableCell colSpan={6}>
                          <Skeleton className="h-5 w-full" />
                        </TableCell>
                      </TableRow>
                    ))
                  : movementsQuery.data!.content.map((row) => (
                      <TableRow key={row.id}>
                        <TableCell>
                          <Badge variant="outline">{movementLabels[row.movementType] ?? row.movementType}</Badge>
                        </TableCell>
                        <TableCell className="font-medium">{productName.get(row.productId) ?? row.productId}</TableCell>
                        <TableCell className="text-muted-foreground">{warehouseName.get(row.warehouseId) ?? row.warehouseId}</TableCell>
                        <TableCell>{row.quantity}</TableCell>
                        <TableCell className="text-muted-foreground">{row.reason ?? '—'}</TableCell>
                        <TableCell className="text-muted-foreground">{new Date(row.createdAt).toLocaleString()}</TableCell>
                      </TableRow>
                    ))}
                {!movementsQuery.isPending && movementsQuery.data!.content.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={6} className="py-8 text-center text-muted-foreground">
                      No movements found.
                    </TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
          )}

          {(tab === 'stock' ? stockQuery.data : tab === 'movements' ? movementsQuery.data : undefined) &&
            (tab === 'stock' ? stockQuery.data!.totalPages : movementsQuery.data!.totalPages) > 1 && (
              <div className="mt-4 flex items-center justify-between text-sm text-muted-foreground">
                <span>Page {page + 1}</span>
                <div className="flex gap-2">
                  <Button variant="outline" size="sm" disabled={page === 0} onClick={() => setPage((p) => Math.max(0, p - 1))}>
                    Previous
                  </Button>
                  <Button
                    variant="outline"
                    size="sm"
                    disabled={
                      page + 1 >= (tab === 'stock' ? stockQuery.data!.totalPages : movementsQuery.data!.totalPages)
                    }
                    onClick={() => setPage((p) => p + 1)}
                  >
                    Next
                  </Button>
                </div>
              </div>
            )}
        </CardContent>
      </Card>

      <StockActionDialog open={dialogOpen} onOpenChange={setDialogOpen} />
    </div>
  )
}
