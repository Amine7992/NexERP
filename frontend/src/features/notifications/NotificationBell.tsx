import { useEffect, useRef, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { Bell } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { cn } from '@/lib/utils'
import { listNotifications, getUnreadCount, markNotificationRead, markAllNotificationsRead } from './api'
import { useNotificationSocket } from './useNotificationSocket'
import type { NotificationResponse } from './types'

export function NotificationBell() {
  const [open, setOpen] = useState(false)
  const containerRef = useRef<HTMLDivElement>(null)
  const navigate = useNavigate()
  const queryClient = useQueryClient()

  useNotificationSocket()

  const { data: unreadCount } = useQuery({ queryKey: ['notifications', 'unread-count'], queryFn: getUnreadCount })
  const { data: page } = useQuery({
    queryKey: ['notifications', 'list', 'recent'],
    queryFn: () => listNotifications({ page: 0, size: 10 }),
    enabled: open,
  })

  const markReadMutation = useMutation({
    mutationFn: markNotificationRead,
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['notifications'] }),
  })
  const markAllReadMutation = useMutation({
    mutationFn: markAllNotificationsRead,
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['notifications'] }),
  })

  useEffect(() => {
    if (!open) return
    const onClickOutside = (event: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(event.target as Node)) setOpen(false)
    }
    const onEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setOpen(false)
    }
    document.addEventListener('mousedown', onClickOutside)
    document.addEventListener('keydown', onEscape)
    return () => {
      document.removeEventListener('mousedown', onClickOutside)
      document.removeEventListener('keydown', onEscape)
    }
  }, [open])

  const openNotification = (notification: NotificationResponse) => {
    if (!notification.read) markReadMutation.mutate(notification.id)
    setOpen(false)
    if (notification.link) navigate(notification.link)
  }

  return (
    <div ref={containerRef} className="relative">
      <Button variant="ghost" size="icon" aria-label="Notifications" onClick={() => setOpen((o) => !o)}>
        <Bell className="size-4" />
      </Button>
      {!!unreadCount && unreadCount > 0 && (
        <span className="absolute right-0.5 top-0.5 flex size-4 items-center justify-center rounded-full bg-destructive text-[10px] font-medium text-destructive-foreground">
          {unreadCount > 9 ? '9+' : unreadCount}
        </span>
      )}

      {open && (
        <div className="absolute right-0 z-50 mt-2 w-80 rounded-lg border border-border bg-popover text-popover-foreground shadow-lg">
          <div className="flex items-center justify-between border-b border-border px-3 py-2">
            <span className="text-sm font-medium">Notifications</span>
            {!!unreadCount && unreadCount > 0 && (
              <Button
                variant="ghost"
                size="sm"
                onClick={() => markAllReadMutation.mutate()}
                disabled={markAllReadMutation.isPending}
              >
                Mark all read
              </Button>
            )}
          </div>
          <div className="max-h-96 overflow-y-auto">
            {page?.content.length === 0 && (
              <p className="px-3 py-6 text-center text-sm text-muted-foreground">No notifications yet.</p>
            )}
            {page?.content.map((notification) => (
              <button
                key={notification.id}
                type="button"
                onClick={() => openNotification(notification)}
                className={cn(
                  'flex w-full flex-col gap-0.5 border-b border-border px-3 py-2 text-left text-sm transition-colors last:border-0 hover:bg-accent',
                  !notification.read && 'bg-accent/40',
                )}
              >
                <div className="flex items-center gap-2">
                  {!notification.read && <span className="size-1.5 shrink-0 rounded-full bg-primary" />}
                  <span className="font-medium">{notification.title}</span>
                </div>
                <span className="text-muted-foreground">{notification.message}</span>
                <span className="text-xs text-muted-foreground">{new Date(notification.createdAt).toLocaleString()}</span>
              </button>
            ))}
          </div>
          <div className="border-t border-border px-3 py-2 text-right">
            <Badge variant="outline">{unreadCount ?? 0} unread</Badge>
          </div>
        </div>
      )}
    </div>
  )
}
