import { NavLink } from 'react-router-dom'
import {
  LayoutDashboard,
  Users,
  Contact,
  Truck,
  FolderTree,
  Package,
  Warehouse,
  Boxes,
  ShoppingCart,
  ClipboardList,
  Receipt,
  Building2,
  IdCard,
  Users2,
  CalendarCheck,
  CalendarClock,
  Wallet,
  ArrowLeftRight,
  Factory,
  PackageCheck,
} from 'lucide-react'
import { cn } from '@/lib/utils'
import { useAuthStore } from '@/stores/auth-store'

const navItems = [
  { to: '/', label: 'Dashboard', icon: LayoutDashboard, permission: null as string | null },
  { to: '/users', label: 'Users', icon: Users, permission: 'users.view' },
  { to: '/customers', label: 'Customers', icon: Contact, permission: 'sales.view' },
  { to: '/suppliers', label: 'Suppliers', icon: Truck, permission: 'purchases.view' },
  { to: '/categories', label: 'Categories', icon: FolderTree, permission: 'inventory.view' },
  { to: '/products', label: 'Products', icon: Package, permission: 'inventory.view' },
  { to: '/warehouses', label: 'Warehouses', icon: Warehouse, permission: 'inventory.view' },
  { to: '/inventory', label: 'Inventory', icon: Boxes, permission: 'inventory.view' },
  { to: '/sales-orders', label: 'Sales orders', icon: ShoppingCart, permission: 'sales.view' },
  { to: '/purchase-orders', label: 'Purchase orders', icon: ClipboardList, permission: 'purchases.view' },
  { to: '/invoices', label: 'Invoices', icon: Receipt, permission: 'finance.view' },
  { to: '/hr/departments', label: 'Departments', icon: Building2, permission: 'hr.view' },
  { to: '/hr/positions', label: 'Positions', icon: IdCard, permission: 'hr.view' },
  { to: '/hr/employees', label: 'Employees', icon: Users2, permission: 'hr.view' },
  { to: '/hr/attendance', label: 'Attendance', icon: CalendarCheck, permission: 'hr.view' },
  { to: '/hr/my-attendance', label: 'My attendance', icon: CalendarClock, permission: 'hr.self.view' },
  { to: '/finance/expenses', label: 'Expenses', icon: Wallet, permission: 'finance.view' },
  { to: '/finance/transactions', label: 'Transactions', icon: ArrowLeftRight, permission: 'finance.view' },
  { to: '/production-orders', label: 'Production orders', icon: Factory, permission: 'production.view' },
  { to: '/shipments', label: 'Shipments', icon: PackageCheck, permission: 'logistics.view' },
]

export function Sidebar() {
  const hasPermission = useAuthStore((state) => state.hasPermission)

  return (
    <aside className="hidden w-56 shrink-0 border-r border-border bg-card md:flex md:flex-col">
      <div className="flex h-14 items-center px-4 text-lg font-semibold">NexERP</div>
      <nav className="flex flex-col gap-1 px-2">
        {navItems
          .filter((item) => item.permission === null || hasPermission(item.permission))
          .map(({ to, label, icon: Icon }) => (
            <NavLink
              key={to}
              to={to}
              end={to === '/'}
              className={({ isActive }) =>
                cn(
                  'flex items-center gap-2 rounded-md px-3 py-2 text-sm font-medium transition-colors',
                  isActive
                    ? 'bg-secondary text-secondary-foreground'
                    : 'text-muted-foreground hover:bg-secondary/60 hover:text-foreground',
                )
              }
            >
              <Icon className="size-4" />
              {label}
            </NavLink>
          ))}
      </nav>
    </aside>
  )
}
