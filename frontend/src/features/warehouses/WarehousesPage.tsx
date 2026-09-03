import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { Plus, Pencil } from 'lucide-react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { Badge } from '@/components/ui/badge'
import { Skeleton } from '@/components/ui/skeleton'
import { Button } from '@/components/ui/button'
import { useAuthStore } from '@/stores/auth-store'
import { listWarehouses } from './api'
import { WarehouseFormDialog } from './WarehouseFormDialog'
import type { WarehouseResponse } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

export default function WarehousesPage() {
  const [dialogState, setDialogState] = useState<{ open: boolean; warehouse?: WarehouseResponse }>({ open: false })
  const hasPermission = useAuthStore((state) => state.hasPermission)
  const canCreate = hasPermission('inventory.create')
  const canUpdate = hasPermission('inventory.update')

  const { data, isPending, isError, error } = useQuery({ queryKey: ['warehouses'], queryFn: listWarehouses })

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-semibold">Warehouses</h1>
        {canCreate && (
          <Button onClick={() => setDialogState({ open: true })}>
            <Plus className="size-4" />
            New warehouse
          </Button>
        )}
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="text-base font-medium">All warehouses</CardTitle>
        </CardHeader>
        <CardContent>
          {isError ? (
            <p className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">
              {isAxiosError<ApiErrorResponse>(error) && error.response?.data?.message
                ? error.response.data.message
                : 'Failed to load warehouses.'}
            </p>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Name</TableHead>
                  <TableHead>Code</TableHead>
                  <TableHead>Address</TableHead>
                  <TableHead>Status</TableHead>
                  {canUpdate && <TableHead className="text-right">Actions</TableHead>}
                </TableRow>
              </TableHeader>
              <TableBody>
                {isPending
                  ? Array.from({ length: 4 }).map((_, i) => (
                      <TableRow key={i}>
                        <TableCell colSpan={5}>
                          <Skeleton className="h-5 w-full" />
                        </TableCell>
                      </TableRow>
                    ))
                  : data!.map((warehouse) => (
                      <TableRow key={warehouse.id}>
                        <TableCell className="font-medium">{warehouse.name}</TableCell>
                        <TableCell className="text-muted-foreground">{warehouse.code}</TableCell>
                        <TableCell className="text-muted-foreground">{warehouse.address ?? '—'}</TableCell>
                        <TableCell>
                          <Badge variant={warehouse.active ? 'success' : 'secondary'}>
                            {warehouse.active ? 'Active' : 'Inactive'}
                          </Badge>
                        </TableCell>
                        {canUpdate && (
                          <TableCell className="text-right">
                            <Button
                              variant="ghost"
                              size="icon"
                              onClick={() => setDialogState({ open: true, warehouse })}
                              aria-label={`Edit ${warehouse.name}`}
                            >
                              <Pencil className="size-4" />
                            </Button>
                          </TableCell>
                        )}
                      </TableRow>
                    ))}
                {!isPending && data!.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={5} className="py-8 text-center text-muted-foreground">
                      No warehouses found.
                    </TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
          )}
        </CardContent>
      </Card>

      <WarehouseFormDialog
        open={dialogState.open}
        onOpenChange={(open) => setDialogState({ open, warehouse: open ? dialogState.warehouse : undefined })}
        warehouse={dialogState.warehouse}
      />
    </div>
  )
}
