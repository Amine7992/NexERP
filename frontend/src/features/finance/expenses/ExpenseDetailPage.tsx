import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useNavigate, useParams } from 'react-router-dom'
import { isAxiosError } from 'axios'
import { ArrowLeft, Pencil } from 'lucide-react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { useAuthStore } from '@/stores/auth-store'
import {
  getExpense,
  submitExpense,
  approveExpense,
  rejectExpense,
  markExpensePaid,
  cancelExpense,
} from './api'
import { ExpenseFormDialog } from './ExpenseFormDialog'
import type { ExpenseStatus } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const statusVariant: Record<ExpenseStatus, 'success' | 'secondary' | 'warning' | 'destructive' | 'outline'> = {
  DRAFT: 'outline',
  SUBMITTED: 'secondary',
  APPROVED: 'warning',
  REJECTED: 'destructive',
  PAID: 'success',
  CANCELLED: 'destructive',
}

const currency = (value: number) => value.toLocaleString(undefined, { style: 'currency', currency: 'USD' })

export default function ExpenseDetailPage() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const hasPermission = useAuthStore((state) => state.hasPermission)
  const canWrite = hasPermission('finance.create')
  const [editOpen, setEditOpen] = useState(false)

  const { data: expense, isPending, isError, error } = useQuery({
    queryKey: ['expenses', id],
    queryFn: () => getExpense(id!),
    enabled: !!id,
  })

  const actionMutation = useMutation({
    mutationFn: (action: (expenseId: string) => Promise<unknown>) => action(id!),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['expenses'] }),
  })

  const rejectMutation = useMutation({
    mutationFn: () => {
      const reason = prompt('Reason for rejecting this expense (optional):') ?? ''
      return rejectExpense(id!, reason || null)
    },
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['expenses'] }),
  })

  const anyError = actionMutation.error ?? rejectMutation.error
  const errorMessage =
    isAxiosError<ApiErrorResponse>(anyError) && anyError.response?.data?.message
      ? anyError.response.data.message
      : anyError
        ? 'Action failed.'
        : null

  if (isPending) {
    return <p className="text-sm text-muted-foreground">Loading…</p>
  }

  if (isError || !expense) {
    return (
      <p className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">
        {isAxiosError<ApiErrorResponse>(error) && error.response?.data?.message ? error.response.data.message : 'Expense not found.'}
      </p>
    )
  }

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center gap-3">
        <Button variant="ghost" size="icon" onClick={() => navigate('/finance/expenses')} aria-label="Back to expenses">
          <ArrowLeft className="size-4" />
        </Button>
        <h1 className="text-2xl font-semibold">{expense.expenseNumber}</h1>
        <Badge variant={statusVariant[expense.status]}>{expense.status}</Badge>
        {canWrite && expense.status === 'DRAFT' && (
          <Button variant="ghost" size="icon" onClick={() => setEditOpen(true)} aria-label="Edit expense">
            <Pencil className="size-4" />
          </Button>
        )}
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="text-base font-medium">Details</CardTitle>
        </CardHeader>
        <CardContent className="grid grid-cols-2 gap-4 text-sm sm:grid-cols-4">
          <div>
            <p className="text-muted-foreground">Category</p>
            <p className="font-medium">{expense.category.replaceAll('_', ' ')}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Amount</p>
            <p className="font-medium">{currency(expense.amount)}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Date</p>
            <p className="font-medium">{new Date(expense.expenseDate).toLocaleDateString()}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Paid at</p>
            <p className="font-medium">{expense.paidAt ? new Date(expense.paidAt).toLocaleString() : '—'}</p>
          </div>
          <div className="col-span-full">
            <p className="text-muted-foreground">Description</p>
            <p className="font-medium">{expense.description}</p>
          </div>
          {expense.notes && (
            <div className="col-span-full">
              <p className="text-muted-foreground">Notes</p>
              <p className="font-medium">{expense.notes}</p>
            </div>
          )}
        </CardContent>
      </Card>

      {errorMessage && (
        <p role="alert" className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">
          {errorMessage}
        </p>
      )}

      <div className="flex justify-end gap-2">
        {canWrite && expense.status === 'DRAFT' && (
          <Button onClick={() => actionMutation.mutate(submitExpense)} disabled={actionMutation.isPending}>
            Submit
          </Button>
        )}
        {canWrite && expense.status === 'SUBMITTED' && (
          <>
            <Button variant="outline" onClick={() => rejectMutation.mutate()} disabled={rejectMutation.isPending}>
              Reject
            </Button>
            <Button onClick={() => actionMutation.mutate(approveExpense)} disabled={actionMutation.isPending}>
              Approve
            </Button>
          </>
        )}
        {canWrite && expense.status === 'APPROVED' && (
          <Button onClick={() => actionMutation.mutate(markExpensePaid)} disabled={actionMutation.isPending}>
            Mark paid
          </Button>
        )}
        {canWrite && ['DRAFT', 'SUBMITTED', 'APPROVED'].includes(expense.status) && (
          <Button
            variant="destructive"
            onClick={() => {
              if (confirm('Cancel this expense?')) actionMutation.mutate(cancelExpense)
            }}
            disabled={actionMutation.isPending}
          >
            Cancel
          </Button>
        )}
      </div>

      <ExpenseFormDialog open={editOpen} onOpenChange={setEditOpen} expense={expense} />
    </div>
  )
}
