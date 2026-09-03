import { useState } from 'react'
import { useQuery, useMutation, useQueryClient, keepPreviousData } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { Plus, Pencil, Trash2 } from 'lucide-react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { Badge } from '@/components/ui/badge'
import { Skeleton } from '@/components/ui/skeleton'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { useAuthStore } from '@/stores/auth-store'
import { listSuppliers, deleteSupplier } from './api'
import { SupplierFormDialog } from './SupplierFormDialog'
import type { SupplierResponse, SupplierStatus } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const PAGE_SIZE = 10

const statusVariant: Record<SupplierStatus, 'success' | 'secondary'> = {
  ACTIVE: 'success',
  INACTIVE: 'secondary',
}

export default function SuppliersPage() {
  const [page, setPage] = useState(0)
  const [search, setSearch] = useState('')
  const [dialogState, setDialogState] = useState<{ open: boolean; supplier?: SupplierResponse }>({ open: false })

  const hasPermission = useAuthStore((state) => state.hasPermission)
  const canCreate = hasPermission('purchases.create')
  const canUpdate = hasPermission('purchases.update')
  const queryClient = useQueryClient()

  const { data, isPending, isError, error, isFetching } = useQuery({
    queryKey: ['suppliers', { page, search }],
    queryFn: () => listSuppliers({ page, size: PAGE_SIZE, search: search || undefined }),
    placeholderData: keepPreviousData,
  })

  const deleteMutation = useMutation({
    mutationFn: deleteSupplier,
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['suppliers'] }),
  })

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-semibold">Suppliers</h1>
        {canCreate && (
          <Button onClick={() => setDialogState({ open: true })}>
            <Plus className="size-4" />
            New supplier
          </Button>
        )}
      </div>

      <Card>
        <CardHeader className="flex-row items-center justify-between gap-4 space-y-0">
          <CardTitle className="text-base font-medium">All suppliers</CardTitle>
          <Input
            placeholder="Search by name…"
            value={search}
            onChange={(event) => {
              setSearch(event.target.value)
              setPage(0)
            }}
            className="max-w-xs"
          />
        </CardHeader>
        <CardContent>
          {isError ? (
            <p className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">
              {isAxiosError<ApiErrorResponse>(error) && error.response?.data?.message
                ? error.response.data.message
                : 'Failed to load suppliers.'}
            </p>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Name</TableHead>
                  <TableHead>Email</TableHead>
                  <TableHead>Phone</TableHead>
                  <TableHead>Addresses</TableHead>
                  <TableHead>Status</TableHead>
                  {canUpdate && <TableHead className="text-right">Actions</TableHead>}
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
                  : data!.content.map((supplier) => (
                      <TableRow key={supplier.id}>
                        <TableCell className="font-medium">{supplier.name}</TableCell>
                        <TableCell className="text-muted-foreground">{supplier.email ?? '—'}</TableCell>
                        <TableCell className="text-muted-foreground">{supplier.phone ?? '—'}</TableCell>
                        <TableCell className="text-muted-foreground">{supplier.addresses.length}</TableCell>
                        <TableCell>
                          <Badge variant={statusVariant[supplier.status]}>{supplier.status}</Badge>
                        </TableCell>
                        {canUpdate && (
                          <TableCell className="text-right">
                            <div className="flex justify-end gap-1">
                              <Button
                                variant="ghost"
                                size="icon"
                                onClick={() => setDialogState({ open: true, supplier })}
                                aria-label={`Edit ${supplier.name}`}
                              >
                                <Pencil className="size-4" />
                              </Button>
                              <Button
                                variant="ghost"
                                size="icon"
                                onClick={() => {
                                  if (confirm(`Delete supplier "${supplier.name}"?`)) {
                                    deleteMutation.mutate(supplier.id)
                                  }
                                }}
                                aria-label={`Delete ${supplier.name}`}
                              >
                                <Trash2 className="size-4" />
                              </Button>
                            </div>
                          </TableCell>
                        )}
                      </TableRow>
                    ))}
                {!isPending && data!.content.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={6} className="py-8 text-center text-muted-foreground">
                      No suppliers found.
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
                <Button
                  variant="outline"
                  size="sm"
                  disabled={page === 0 || isFetching}
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                >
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

      <SupplierFormDialog
        open={dialogState.open}
        onOpenChange={(open) => setDialogState({ open, supplier: open ? dialogState.supplier : undefined })}
        supplier={dialogState.supplier}
      />
    </div>
  )
}
