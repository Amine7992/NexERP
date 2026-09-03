import { useEffect } from 'react'
import { Route, Routes } from 'react-router-dom'
import { bootstrapSession } from '@/lib/api-client'
import { RequireAuth } from '@/routes/RequireAuth'
import { AppShell } from '@/components/layout/AppShell'
import LoginPage from '@/features/auth/LoginPage'
import DashboardPage from '@/features/dashboard/DashboardPage'
import UsersPage from '@/features/users/UsersPage'
import CustomersPage from '@/features/customers/CustomersPage'
import SuppliersPage from '@/features/suppliers/SuppliersPage'
import CategoriesPage from '@/features/categories/CategoriesPage'
import ProductsPage from '@/features/products/ProductsPage'
import WarehousesPage from '@/features/warehouses/WarehousesPage'
import InventoryPage from '@/features/inventory/InventoryPage'
import SalesOrdersPage from '@/features/sales-orders/SalesOrdersPage'
import SalesOrderFormPage from '@/features/sales-orders/SalesOrderFormPage'
import SalesOrderDetailPage from '@/features/sales-orders/SalesOrderDetailPage'
import PurchaseOrdersPage from '@/features/purchase-orders/PurchaseOrdersPage'
import PurchaseOrderFormPage from '@/features/purchase-orders/PurchaseOrderFormPage'
import PurchaseOrderDetailPage from '@/features/purchase-orders/PurchaseOrderDetailPage'
import InvoicesPage from '@/features/invoices/InvoicesPage'
import InvoiceFormPage from '@/features/invoices/InvoiceFormPage'
import InvoiceDetailPage from '@/features/invoices/InvoiceDetailPage'
import DepartmentsPage from '@/features/hr/departments/DepartmentsPage'
import PositionsPage from '@/features/hr/positions/PositionsPage'
import EmployeesPage from '@/features/hr/employees/EmployeesPage'
import AttendancePage from '@/features/hr/attendance/AttendancePage'
import MyAttendancePage from '@/features/hr/attendance/MyAttendancePage'
import ExpensesPage from '@/features/finance/expenses/ExpensesPage'
import ExpenseDetailPage from '@/features/finance/expenses/ExpenseDetailPage'
import TransactionsPage from '@/features/finance/transactions/TransactionsPage'
import ProductionOrdersPage from '@/features/production/ProductionOrdersPage'
import ProductionOrderFormPage from '@/features/production/ProductionOrderFormPage'
import ProductionOrderDetailPage from '@/features/production/ProductionOrderDetailPage'
import ShipmentsPage from '@/features/logistics/ShipmentsPage'
import ShipmentDetailPage from '@/features/logistics/ShipmentDetailPage'

function App() {
  useEffect(() => {
    void bootstrapSession()
  }, [])

  return (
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
  )
}

export default App
