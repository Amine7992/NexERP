import { useEffect } from 'react'
import { Client } from '@stomp/stompjs'
import { useQueryClient } from '@tanstack/react-query'
import { useAuthStore } from '@/stores/auth-store'

const API_BASE_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080/api/v1'

function websocketUrl(): string {
  const origin = API_BASE_URL.replace(/\/api\/v1\/?$/, '')
  return origin.replace(/^http/, 'ws') + '/ws/websocket'
}

/**
 * Opens one STOMP connection for the lifetime of an authenticated session
 * and subscribes to the current user's private notification queue. A
 * pushed notification just invalidates the notifications queries - the
 * bell re-fetches from the real REST endpoints rather than trusting the
 * push payload as the source of truth, so a missed message (e.g. the tab
 * was in the background) never leaves the badge count wrong for long.
 */
export function useNotificationSocket() {
  const accessToken = useAuthStore((state) => state.accessToken)
  const status = useAuthStore((state) => state.status)
  const queryClient = useQueryClient()

  useEffect(() => {
    if (status !== 'authenticated' || !accessToken) return undefined

    const client = new Client({
      brokerURL: websocketUrl(),
      connectHeaders: { Authorization: `Bearer ${accessToken}` },
      reconnectDelay: 5000,
      onConnect: () => {
        // Invalidating (rather than trusting the push payload as the source of
        // truth) matches ['notifications'] and ['notifications', 'unread-count']
        // both, since TanStack Query invalidation is prefix-based.
        client.subscribe('/user/queue/notifications', () => {
          void queryClient.invalidateQueries({ queryKey: ['notifications'] })
        })
      },
    })
    client.activate()

    return () => {
      void client.deactivate()
    }
  }, [accessToken, status, queryClient])
}
