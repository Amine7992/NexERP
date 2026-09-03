import { lazy, Suspense, useEffect } from 'react'
import { Route, Routes } from 'react-router-dom'
import { bootstrapSession } from '@/lib/api-client'
import { RequireAuth } from '@/routes/RequireAuth'
import { AppShell } from '@/components/layout/AppShell'

// Route-level code splitting: each screen ships in its own chunk, fetched
// only when its route is visited, instead of one bundle containing every
// module's forms/tables/dialogs up front.
const LoginPage = lazy(() => import('@/features/auth/LoginPage'))
const DashboardPage = lazy(() => import('@/features/dashboard/DashboardPage'))
const UsersPage = lazy(() => import('@/features/users/UsersPage'))
const CustomersPage = lazy(() => import('@/features/customers/CustomersPage'))
const SuppliersPage = lazy(() => import('@/features/suppliers/SuppliersPage'))
const CategoriesPage = lazy(() => import('@/features/categories/CategoriesPage'))
const ProductsPage = lazy(() => import('@/features/products/ProductsPage'))
const WarehousesPage = lazy(() => import('@/features/warehouses/WarehousesPage'))
const InventoryPage = lazy(() => import('@/features/inventory/InventoryPage'))
const SalesOrdersPage = lazy(() => import('@/features/sales-orders/SalesOrdersPage'))
const SalesOrderFormPage = lazy(() => import('@/features/sales-orders/SalesOrderFormPage'))
const SalesOrderDetailPage = lazy(() => import('@/features/sales-orders/SalesOrderDetailPage'))
const PurchaseOrdersPage = lazy(() => import('@/features/purchase-orders/PurchaseOrdersPage'))
const PurchaseOrderFormPage = lazy(() => import('@/features/purchase-orders/PurchaseOrderFormPage'))
const PurchaseOrderDetailPage = lazy(() => import('@/features/purchase-orders/PurchaseOrderDetailPage'))
const InvoicesPage = lazy(() => import('@/features/invoices/InvoicesPage'))
const InvoiceFormPage = lazy(() => import('@/features/invoices/InvoiceFormPage'))
const InvoiceDetailPage = lazy(() => import('@/features/invoices/InvoiceDetailPage'))
const DepartmentsPage = lazy(() => import('@/features/hr/departments/DepartmentsPage'))
const PositionsPage = lazy(() => import('@/features/hr/positions/PositionsPage'))
const EmployeesPage = lazy(() => import('@/features/hr/employees/EmployeesPage'))
const AttendancePage = lazy(() => import('@/features/hr/attendance/AttendancePage'))
const MyAttendancePage = lazy(() => import('@/features/hr/attendance/MyAttendancePage'))
const ExpensesPage = lazy(() => import('@/features/finance/expenses/ExpensesPage'))
const ExpenseDetailPage = lazy(() => import('@/features/finance/expenses/ExpenseDetailPage'))
const TransactionsPage = lazy(() => import('@/features/finance/transactions/TransactionsPage'))
const ProductionOrdersPage = lazy(() => import('@/features/production/ProductionOrdersPage'))
const ProductionOrderFormPage = lazy(() => import('@/features/production/ProductionOrderFormPage'))
const ProductionOrderDetailPage = lazy(() => import('@/features/production/ProductionOrderDetailPage'))
const ShipmentsPage = lazy(() => import('@/features/logistics/ShipmentsPage'))
const ShipmentDetailPage = lazy(() => import('@/features/logistics/ShipmentDetailPage'))

function RouteFallback() {
  return <div className="flex min-h-screen items-center justify-center text-sm text-muted-foreground">Loading…</div>
}

function App() {
  useEffect(() => {
    void bootstrapSession()
  }, [])

  return (
    <Suspense fallback={<RouteFallback />}>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route element={<RequireAuth />}>
          <Route element={<AppShell />}>
            <Route path="/" element={<DashboardPage />} />
            <Route path="/users" element={<UsersPage />} />
            <Route path="/customers" element={<CustomersPage />} />
            <Route path="/suppliers" element={<SuppliersPage />} />
            <Route path="/categories" element={<CategoriesPage />} />
            <Route path="/products" element={<ProductsPage />} />
            <Route path="/warehouses" element={<WarehousesPage />} />
            <Route path="/inventory" element={<InventoryPage />} />
            <Route path="/sales-orders" element={<SalesOrdersPage />} />
            <Route path="/sales-orders/new" element={<SalesOrderFormPage />} />
            <Route path="/sales-orders/:id" element={<SalesOrderDetailPage />} />
            <Route path="/purchase-orders" element={<PurchaseOrdersPage />} />
            <Route path="/purchase-orders/new" element={<PurchaseOrderFormPage />} />
            <Route path="/purchase-orders/:id" element={<PurchaseOrderDetailPage />} />
            <Route path="/invoices" element={<InvoicesPage />} />
            <Route path="/invoices/new" element={<InvoiceFormPage />} />
            <Route path="/invoices/:id" element={<InvoiceDetailPage />} />
            <Route path="/hr/departments" element={<DepartmentsPage />} />
            <Route path="/hr/positions" element={<PositionsPage />} />
            <Route path="/hr/employees" element={<EmployeesPage />} />
            <Route path="/hr/attendance" element={<AttendancePage />} />
            <Route path="/hr/my-attendance" element={<MyAttendancePage />} />
            <Route path="/finance/expenses" element={<ExpensesPage />} />
            <Route path="/finance/expenses/:id" element={<ExpenseDetailPage />} />
            <Route path="/finance/transactions" element={<TransactionsPage />} />
            <Route path="/production-orders" element={<ProductionOrdersPage />} />
            <Route path="/production-orders/new" element={<ProductionOrderFormPage />} />
            <Route path="/production-orders/:id" element={<ProductionOrderDetailPage />} />
            <Route path="/shipments" element={<ShipmentsPage />} />
            <Route path="/shipments/:id" element={<ShipmentDetailPage />} />
          </Route>
        </Route>
      </Routes>
    </Suspense>
  )
}

export default App
