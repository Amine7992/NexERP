import { LogOut } from 'lucide-react'
import { useMutation } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { Button } from '@/components/ui/button'
import { useAuthStore } from '@/stores/auth-store'
import { refreshTokenStorage } from '@/lib/refresh-token-storage'
import { logout } from '@/features/auth/api'

export function Topbar() {
  const user = useAuthStore((state) => state.user)
  const clearSession = useAuthStore((state) => state.clearSession)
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
      <div />
      <div className="flex items-center gap-3">
        {user && <span className="text-sm text-muted-foreground">{user.email}</span>}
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
