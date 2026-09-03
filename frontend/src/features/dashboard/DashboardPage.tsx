import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { useAuthStore } from '@/stores/auth-store'

export default function DashboardPage() {
  const user = useAuthStore((state) => state.user)

  return (
    <div className="flex flex-col gap-4">
      <div>
        <h1 className="text-2xl font-semibold">Welcome{user ? `, ${user.email}` : ''}</h1>
        <p className="text-muted-foreground">This is your NexERP workspace.</p>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Dashboard widgets are coming in a later phase</CardTitle>
          <CardDescription>
            Revenue, orders, inventory and activity widgets will appear here once the business modules
            (sales, inventory, finance) exist to back them with real data. This page intentionally does not
            show placeholder numbers.
          </CardDescription>
        </CardHeader>
        <CardContent className="text-sm text-muted-foreground">
          Your effective permissions: {user?.permissions.length ? user.permissions.join(', ') : 'none'}
        </CardContent>
      </Card>
    </div>
  )
}
