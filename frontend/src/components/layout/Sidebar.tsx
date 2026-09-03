import { NavLink } from 'react-router-dom'
import { LayoutDashboard, Users } from 'lucide-react'
import { cn } from '@/lib/utils'
import { useAuthStore } from '@/stores/auth-store'

const navItems = [
  { to: '/', label: 'Dashboard', icon: LayoutDashboard, permission: null as string | null },
  { to: '/users', label: 'Users', icon: Users, permission: 'users.view' },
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
