import { useQuery } from '@tanstack/react-query'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { useAuthStore } from '@/stores/auth-store'
import { listLowStock } from '@/features/inventory/api'
import { listSalesOrders } from '@/features/sales-orders/api'
import { listPurchaseOrders } from '@/features/purchase-orders/api'
import { listExpenses } from '@/features/finance/expenses/api'
import { getTransactionSummary } from '@/features/finance/transactions/api'
import { listEmployees } from '@/features/hr/employees/api'

const currency = (value: number) => value.toLocaleString(undefined, { style: 'currency', currency: 'USD' })

function firstOfMonth(): string {
  const d = new Date()
  return new Date(d.getFullYear(), d.getMonth(), 1).toISOString().slice(0, 10)
}
function today(): string {
  return new Date().toISOString().slice(0, 10)
}

interface WidgetProps {
  title: string
  isLoading: boolean
  value: string
  hint?: string
}

function Widget({ title, isLoading, value, hint }: WidgetProps) {
  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-sm font-medium text-muted-foreground">{title}</CardTitle>
      </CardHeader>
      <CardContent>
        {isLoading ? <Skeleton className="h-8 w-24" /> : <p className="text-2xl font-semibold">{value}</p>}
        {hint && !isLoading && <p className="mt-1 text-xs text-muted-foreground">{hint}</p>}
      </CardContent>
    </Card>
  )
}

export default function DashboardPage() {
  const user = useAuthStore((state) => state.user)
  const hasPermission = useAuthStore((state) => state.hasPermission)

  const canViewFinance = hasPermission('finance.view')
  const canViewInventory = hasPermission('inventory.view')
  const canViewSales = hasPermission('sales.view')
  const canViewPurchases = hasPermission('purchases.view')
  const canViewHr = hasPermission('hr.view')

  const financeSummary = useQuery({
    queryKey: ['dashboard', 'finance-summary'],
    queryFn: () => getTransactionSummary({ from: firstOfMonth(), to: today() }),
    enabled: canViewFinance,
  })
  const pendingExpenses = useQuery({
    queryKey: ['dashboard', 'pending-expenses'],
    queryFn: () => listExpenses({ page: 0, size: 1, status: 'SUBMITTED' }),
    enabled: canViewFinance,
  })
  const lowStock = useQuery({
    queryKey: ['dashboard', 'low-stock'],
    queryFn: listLowStock,
    enabled: canViewInventory,
  })
  const draftSalesOrders = useQuery({
    queryKey: ['dashboard', 'draft-sales-orders'],
    queryFn: () => listSalesOrders({ page: 0, size: 1, status: 'DRAFT' }),
    enabled: canViewSales,
  })
  const purchaseOrdersAwaitingApproval = useQuery({
    queryKey: ['dashboard', 'purchase-orders-awaiting-approval'],
    queryFn: () => listPurchaseOrders({ page: 0, size: 1, status: 'SUBMITTED' }),
    enabled: canViewPurchases,
  })
  const activeEmployees = useQuery({
    queryKey: ['dashboard', 'active-employees'],
    queryFn: () => listEmployees({ page: 0, size: 1, status: 'ACTIVE' }),
    enabled: canViewHr,
  })

  const anyWidgetVisible = canViewFinance || canViewInventory || canViewSales || canViewPurchases || canViewHr

  return (
    <div className="flex flex-col gap-4">
      <div>
        <h1 className="text-2xl font-semibold">Welcome{user ? `, ${user.email}` : ''}</h1>
        <p className="text-muted-foreground">This is your NexERP workspace.</p>
      </div>

      {anyWidgetVisible ? (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {canViewFinance && (
            <>
              <Widget
                title="Revenue this month"
                isLoading={financeSummary.isPending}
                value={financeSummary.data ? currency(financeSummary.data.totalIncome) : '—'}
                hint="Payments recorded this month"
              />
              <Widget
                title="Expenses this month"
                isLoading={financeSummary.isPending}
                value={financeSummary.data ? currency(financeSummary.data.totalExpense) : '—'}
              />
              <Widget
                title="Expenses awaiting approval"
                isLoading={pendingExpenses.isPending}
                value={String(pendingExpenses.data?.totalElements ?? 0)}
              />
            </>
          )}
          {canViewInventory && (
            <Widget
              title="Products at/below reorder point"
              isLoading={lowStock.isPending}
              value={String(lowStock.data?.length ?? 0)}
            />
          )}
          {canViewSales && (
            <Widget
              title="Sales orders in draft"
              isLoading={draftSalesOrders.isPending}
              value={String(draftSalesOrders.data?.totalElements ?? 0)}
            />
          )}
          {canViewPurchases && (
            <Widget
              title="Purchase orders awaiting approval"
              isLoading={purchaseOrdersAwaitingApproval.isPending}
              value={String(purchaseOrdersAwaitingApproval.data?.totalElements ?? 0)}
            />
          )}
          {canViewHr && (
            <Widget
              title="Active employees"
              isLoading={activeEmployees.isPending}
              value={String(activeEmployees.data?.totalElements ?? 0)}
            />
          )}
        </div>
      ) : (
        <Card>
          <CardHeader>
            <CardTitle>No dashboard widgets to show</CardTitle>
          </CardHeader>
          <CardContent className="text-sm text-muted-foreground">
            Your current role doesn't have view access to any module with a dashboard widget yet.
          </CardContent>
        </Card>
      )}
    </div>
  )
}
