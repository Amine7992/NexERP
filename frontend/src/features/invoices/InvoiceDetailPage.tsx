import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useNavigate, useParams } from 'react-router-dom'
import { isAxiosError } from 'axios'
import { ArrowLeft } from 'lucide-react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { useAuthStore } from '@/stores/auth-store'
import { getInvoice, listInvoicePayments, issueInvoice, markInvoiceOverdue, cancelInvoice } from './api'
import { RecordPaymentDialog } from './RecordPaymentDialog'
import type { InvoiceStatus, PaymentMethod } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const statusVariant: Record<InvoiceStatus, 'success' | 'secondary' | 'warning' | 'destructive' | 'outline'> = {
  DRAFT: 'outline',
  ISSUED: 'secondary',
  PAID: 'success',
  OVERDUE: 'destructive',
  CANCELLED: 'destructive',
}

const methodLabels: Record<PaymentMethod, string> = {
  CASH: 'Cash',
  CARD: 'Card',
  BANK_TRANSFER: 'Bank transfer',
  OTHER: 'Other',
}

const currency = (value: number) => value.toLocaleString(undefined, { style: 'currency', currency: 'USD' })

export default function InvoiceDetailPage() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const hasPermission = useAuthStore((state) => state.hasPermission)
  const canWrite = hasPermission('finance.create')
  const [paymentDialogOpen, setPaymentDialogOpen] = useState(false)

  const { data: invoice, isPending, isError, error } = useQuery({
    queryKey: ['invoices', id],
    queryFn: () => getInvoice(id!),
    enabled: !!id,
  })

  const { data: payments } = useQuery({
    queryKey: ['invoices', id, 'payments'],
    queryFn: () => listInvoicePayments(id!),
    enabled: !!id,
  })

  const actionMutation = useMutation({
    mutationFn: (action: (invoiceId: string) => Promise<unknown>) => action(id!),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['invoices'] })
    },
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

  if (isError || !invoice) {
    return (
      <p className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">
        {isAxiosError<ApiErrorResponse>(error) && error.response?.data?.message ? error.response.data.message : 'Invoice not found.'}
      </p>
    )
  }

  const paidSoFar = (payments ?? []).reduce((sum, p) => sum + p.amount, 0)
  const balanceDue = invoice.total - paidSoFar
  const isPastDue = invoice.dueDate ? new Date(invoice.dueDate) < new Date() : false

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center gap-3">
        <Button variant="ghost" size="icon" onClick={() => navigate('/invoices')} aria-label="Back to invoices">
          <ArrowLeft className="size-4" />
        </Button>
        <h1 className="text-2xl font-semibold">{invoice.invoiceNumber}</h1>
        <Badge variant={statusVariant[invoice.status]}>{invoice.status}</Badge>
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="text-base font-medium">Invoice details</CardTitle>
        </CardHeader>
        <CardContent className="grid grid-cols-2 gap-4 text-sm sm:grid-cols-4">
          <div>
            <p className="text-muted-foreground">Customer</p>
            <p className="font-medium">{invoice.customerName}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Issue date</p>
            <p className="font-medium">{invoice.issueDate ? new Date(invoice.issueDate).toLocaleDateString() : '—'}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Due date</p>
            <p className="font-medium">{invoice.dueDate ? new Date(invoice.dueDate).toLocaleDateString() : '—'}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Total</p>
            <p className="font-medium">{currency(invoice.total)}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Subtotal</p>
            <p className="font-medium">{currency(invoice.subtotal)}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Tax</p>
            <p className="font-medium">{currency(invoice.tax)}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Paid</p>
            <p className="font-medium">{currency(paidSoFar)}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Balance due</p>
            <p className="font-medium">{currency(balanceDue)}</p>
          </div>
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
                <TableHead>Description</TableHead>
                <TableHead>Quantity</TableHead>
                <TableHead>Unit price</TableHead>
                <TableHead>Line total</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {invoice.items.map((item) => (
                <TableRow key={item.id}>
                  <TableCell className="font-medium">{item.description}</TableCell>
                  <TableCell>{item.quantity}</TableCell>
                  <TableCell>{currency(item.unitPrice)}</TableCell>
                  <TableCell>{currency(item.lineTotal)}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="text-base font-medium">Payments</CardTitle>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Amount</TableHead>
                <TableHead>Method</TableHead>
                <TableHead>Reference</TableHead>
                <TableHead>Paid at</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {(payments ?? []).map((payment) => (
                <TableRow key={payment.id}>
                  <TableCell className="font-medium">{currency(payment.amount)}</TableCell>
                  <TableCell className="text-muted-foreground">{methodLabels[payment.method]}</TableCell>
                  <TableCell className="text-muted-foreground">{payment.reference ?? '—'}</TableCell>
                  <TableCell className="text-muted-foreground">{new Date(payment.paidAt).toLocaleString()}</TableCell>
                </TableRow>
              ))}
              {(payments ?? []).length === 0 && (
                <TableRow>
                  <TableCell colSpan={4} className="py-6 text-center text-muted-foreground">
                    No payments recorded yet.
                  </TableCell>
                </TableRow>
              )}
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
        {canWrite && invoice.status === 'DRAFT' && (
          <Button onClick={() => actionMutation.mutate(issueInvoice)} disabled={actionMutation.isPending}>
            Issue invoice
          </Button>
        )}
        {canWrite && (invoice.status === 'ISSUED' || invoice.status === 'OVERDUE') && balanceDue > 0 && (
          <Button onClick={() => setPaymentDialogOpen(true)}>Record payment</Button>
        )}
        {canWrite && invoice.status === 'ISSUED' && isPastDue && (
          <Button variant="secondary" onClick={() => actionMutation.mutate(markInvoiceOverdue)} disabled={actionMutation.isPending}>
            Mark overdue
          </Button>
        )}
        {canWrite && ['DRAFT', 'ISSUED', 'OVERDUE'].includes(invoice.status) && (
          <Button
            variant="destructive"
            onClick={() => {
              if (confirm('Cancel this invoice?')) actionMutation.mutate(cancelInvoice)
            }}
            disabled={actionMutation.isPending}
          >
            Cancel invoice
          </Button>
        )}
      </div>

      <RecordPaymentDialog open={paymentDialogOpen} onOpenChange={setPaymentDialogOpen} invoiceId={invoice.id} balanceDue={balanceDue} />
    </div>
  )
}
