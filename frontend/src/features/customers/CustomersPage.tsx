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
import { listCustomers, deleteCustomer } from './api'
import { CustomerFormDialog } from './CustomerFormDialog'
import type { CustomerResponse, CustomerStatus } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const PAGE_SIZE = 10

const statusVariant: Record<CustomerStatus, 'success' | 'secondary'> = {
  ACTIVE: 'success',
  INACTIVE: 'secondary',
}

export default function CustomersPage() {
  const [page, setPage] = useState(0)
  const [search, setSearch] = useState('')
  const [dialogState, setDialogState] = useState<{ open: boolean; customer?: CustomerResponse }>({ open: false })

  const hasPermission = useAuthStore((state) => state.hasPermission)
  const canCreate = hasPermission('sales.create')
  const canUpdate = hasPermission('sales.update')
  const queryClient = useQueryClient()

  const { data, isPending, isError, error, isFetching } = useQuery({
    queryKey: ['customers', { page, search }],
    queryFn: () => listCustomers({ page, size: PAGE_SIZE, search: search || undefined }),
    placeholderData: keepPreviousData,
  })

  const deleteMutation = useMutation({
    mutationFn: deleteCustomer,
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['customers'] }),
  })

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-semibold">Customers</h1>
        {canCreate && (
          <Button onClick={() => setDialogState({ open: true })}>
            <Plus className="size-4" />
            New customer
          </Button>
        )}
      </div>

      <Card>
        <CardHeader className="flex-row items-center justify-between gap-4 space-y-0">
          <CardTitle className="text-base font-medium">All customers</CardTitle>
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
                : 'Failed to load customers.'}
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
                  : data!.content.map((customer) => (
                      <TableRow key={customer.id}>
                        <TableCell className="font-medium">{customer.name}</TableCell>
                        <TableCell className="text-muted-foreground">{customer.email ?? '—'}</TableCell>
                        <TableCell className="text-muted-foreground">{customer.phone ?? '—'}</TableCell>
                        <TableCell className="text-muted-foreground">{customer.addresses.length}</TableCell>
                        <TableCell>
                          <Badge variant={statusVariant[customer.status]}>{customer.status}</Badge>
                        </TableCell>
                        {canUpdate && (
                          <TableCell className="text-right">
                            <div className="flex justify-end gap-1">
                              <Button
                                variant="ghost"
                                size="icon"
                                onClick={() => setDialogState({ open: true, customer })}
                                aria-label={`Edit ${customer.name}`}
                              >
                                <Pencil className="size-4" />
                              </Button>
                              <Button
                                variant="ghost"
                                size="icon"
                                onClick={() => {
                                  if (confirm(`Delete customer "${customer.name}"?`)) {
                                    deleteMutation.mutate(customer.id)
                                  }
                                }}
                                aria-label={`Delete ${customer.name}`}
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
                      No customers found.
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

      <CustomerFormDialog
        open={dialogState.open}
        onOpenChange={(open) => setDialogState({ open, customer: open ? dialogState.customer : undefined })}
        customer={dialogState.customer}
      />
    </div>
  )
}
