import { LogOut, Search } from 'lucide-react'
import { useMutation } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { Button } from '@/components/ui/button'
import { useAuthStore } from '@/stores/auth-store'
import { useCommandPaletteStore } from '@/stores/command-palette-store'
import { refreshTokenStorage } from '@/lib/refresh-token-storage'
import { logout } from '@/features/auth/api'
import { ThemeToggle } from './ThemeToggle'
import { NotificationBell } from '@/features/notifications/NotificationBell'

const isMac = typeof navigator !== 'undefined' && navigator.userAgent.includes('Mac')

export function Topbar() {
  const user = useAuthStore((state) => state.user)
  const clearSession = useAuthStore((state) => state.clearSession)
  const openSearch = useCommandPaletteStore((state) => state.setOpen)
  const navigate = useNavigate()

  const logoutMutation = useMutation({
    mutationFn: async () => {
      const refreshToken = refreshTokenStorage.get()
      if (refreshToken) await logout(refreshToken)
    },
    onSettled: () => {
      clearSession()
      navigate('/login', { replace: true })
    },
  })

  return (
    <header className="flex h-14 items-center justify-between border-b border-border bg-background px-4">
      <button
        type="button"
        onClick={() => openSearch(true)}
        className="flex items-center gap-2 rounded-md border border-input bg-background px-3 py-1.5 text-sm text-muted-foreground transition-colors hover:bg-accent"
      >
        <Search className="size-4" />
        Search…
        <kbd className="ml-4 rounded border border-border bg-muted px-1.5 py-0.5 text-xs">{isMac ? '⌘K' : 'Ctrl+K'}</kbd>
      </button>
      <div className="flex items-center gap-2">
        <NotificationBell />
        <ThemeToggle />
        {user && <span className="ml-1 text-sm text-muted-foreground">{user.email}</span>}
        <Button
          variant="ghost"
          size="sm"
          onClick={() => logoutMutation.mutate()}
          disabled={logoutMutation.isPending}
        >
          <LogOut className="size-4" />
          Sign out
        </Button>
      </div>
    </header>
  )
}
