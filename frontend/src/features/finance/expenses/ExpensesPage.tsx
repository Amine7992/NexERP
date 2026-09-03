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
import { listExpenses } from './api'
import { ExpenseFormDialog } from './ExpenseFormDialog'
import type { ExpenseStatus } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const PAGE_SIZE = 10

const statusVariant: Record<ExpenseStatus, 'success' | 'secondary' | 'warning' | 'destructive' | 'outline'> = {
  DRAFT: 'outline',
  SUBMITTED: 'secondary',
  APPROVED: 'warning',
  REJECTED: 'destructive',
  PAID: 'success',
  CANCELLED: 'destructive',
}

const currency = (value: number) => value.toLocaleString(undefined, { style: 'currency', currency: 'USD' })

export default function ExpensesPage() {
  const [page, setPage] = useState(0)
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState<ExpenseStatus | ''>('')
  const [dialogOpen, setDialogOpen] = useState(false)

  const hasPermission = useAuthStore((state) => state.hasPermission)
  const canCreate = hasPermission('finance.create')

  const { data, isPending, isError, error, isFetching } = useQuery({
    queryKey: ['expenses', { page, search, status }],
    queryFn: () => listExpenses({ page, size: PAGE_SIZE, search: search || undefined, status: status || undefined }),
    placeholderData: keepPreviousData,
  })

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-semibold">Expenses</h1>
        {canCreate && (
          <Button onClick={() => setDialogOpen(true)}>
            <Plus className="size-4" />
            New expense
          </Button>
        )}
      </div>

      <Card>
        <CardHeader className="flex-row flex-wrap items-center justify-between gap-3 space-y-0">
          <CardTitle className="text-base font-medium">All expenses</CardTitle>
          <div className="flex flex-wrap gap-2">
            <Input
              placeholder="Search by expense # or description…"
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
                setStatus(event.target.value as ExpenseStatus | '')
                setPage(0)
              }}
              className="w-40"
            >
              <option value="">All statuses</option>
              {(['DRAFT', 'SUBMITTED', 'APPROVED', 'REJECTED', 'PAID', 'CANCELLED'] as ExpenseStatus[]).map((s) => (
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
                : 'Failed to load expenses.'}
            </p>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Expense #</TableHead>
                  <TableHead>Category</TableHead>
                  <TableHead>Description</TableHead>
                  <TableHead>Amount</TableHead>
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
                  : data!.content.map((expense) => (
                      <TableRow key={expense.id}>
                        <TableCell className="font-medium">
                          <Link to={`/finance/expenses/${expense.id}`} className="hover:underline">
                            {expense.expenseNumber}
                          </Link>
                        </TableCell>
                        <TableCell className="text-muted-foreground">{expense.category.replaceAll('_', ' ')}</TableCell>
                        <TableCell className="text-muted-foreground">{expense.description}</TableCell>
                        <TableCell>{currency(expense.amount)}</TableCell>
                        <TableCell>
                          <Badge variant={statusVariant[expense.status]}>{expense.status}</Badge>
                        </TableCell>
                        <TableCell className="text-muted-foreground">{new Date(expense.expenseDate).toLocaleDateString()}</TableCell>
                      </TableRow>
                    ))}
                {!isPending && data!.content.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={6} className="py-8 text-center text-muted-foreground">
                      No expenses found.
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

      <ExpenseFormDialog open={dialogOpen} onOpenChange={setDialogOpen} />
    </div>
  )
}
