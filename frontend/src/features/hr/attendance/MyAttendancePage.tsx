import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { Badge } from '@/components/ui/badge'
import { Skeleton } from '@/components/ui/skeleton'
import { Button } from '@/components/ui/button'
import { useAuthStore } from '@/stores/auth-store'
import { getMyEmployeeProfile } from '@/features/hr/employees/api'
import { listMyAttendance, checkIn, checkOut } from './api'
import type { AttendanceStatus } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const statusVariant: Record<AttendanceStatus, 'success' | 'destructive' | 'secondary' | 'warning'> = {
  PRESENT: 'success',
  ABSENT: 'destructive',
  ON_LEAVE: 'secondary',
  HALF_DAY: 'warning',
}

export default function MyAttendancePage() {
  const hasPermission = useAuthStore((state) => state.hasPermission)
  const canCheckIn = hasPermission('hr.self.checkin')
  const queryClient = useQueryClient()

  const { data: profile, isPending: profilePending, isError: profileError, error: profileErrorObj } = useQuery({
    queryKey: ['employees', 'me'],
    queryFn: getMyEmployeeProfile,
    retry: false,
  })

  const { data: history, isPending: historyPending } = useQuery({
    queryKey: ['attendance', 'me'],
    queryFn: () => listMyAttendance({ page: 0, size: 15 }),
    enabled: !!profile,
  })

  const today = new Date().toISOString().slice(0, 10)
  const todaysRecord = history?.content.find((r) => r.workDate === today)

  const checkInMutation = useMutation({
    mutationFn: checkIn,
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['attendance', 'me'] }),
  })
  const checkOutMutation = useMutation({
    mutationFn: checkOut,
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['attendance', 'me'] }),
  })

  const actionError = checkInMutation.error ?? checkOutMutation.error
  const actionErrorMessage =
    isAxiosError<ApiErrorResponse>(actionError) && actionError.response?.data?.message
      ? actionError.response.data.message
      : actionError
        ? 'Action failed.'
        : null

  if (profilePending) {
    return <p className="text-sm text-muted-foreground">Loading…</p>
  }

  if (profileError || !profile) {
    return (
      <div className="flex flex-col gap-4">
        <h1 className="text-2xl font-semibold">My attendance</h1>
        <p className="rounded-md bg-muted px-3 py-2 text-sm text-muted-foreground">
          {isAxiosError<ApiErrorResponse>(profileErrorObj) && profileErrorObj.response?.data?.message
            ? profileErrorObj.response.data.message
            : 'No employee profile is linked to your account. Contact HR to get set up.'}
        </p>
      </div>
    )
  }

  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-2xl font-semibold">My attendance</h1>

      <Card>
        <CardHeader>
          <CardTitle className="text-base font-medium">
            {profile.firstName} {profile.lastName} — {profile.positionTitle ?? 'No position'}
          </CardTitle>
        </CardHeader>
        <CardContent className="flex flex-col gap-4">
          {actionErrorMessage && (
            <p role="alert" className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">
              {actionErrorMessage}
            </p>
          )}
          {canCheckIn && (
            <div className="flex items-center gap-2">
              <Button
                onClick={() => checkInMutation.mutate()}
                disabled={checkInMutation.isPending || !!todaysRecord?.checkIn}
              >
                Check in
              </Button>
              <Button
                variant="outline"
                onClick={() => checkOutMutation.mutate()}
                disabled={checkOutMutation.isPending || !todaysRecord?.checkIn || !!todaysRecord?.checkOut}
              >
                Check out
              </Button>
              {todaysRecord && (
                <span className="text-sm text-muted-foreground">
                  Today: {todaysRecord.checkIn ? new Date(todaysRecord.checkIn).toLocaleTimeString() : '—'} →{' '}
                  {todaysRecord.checkOut ? new Date(todaysRecord.checkOut).toLocaleTimeString() : '—'}
                </span>
              )}
            </div>
          )}
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="text-base font-medium">Recent history</CardTitle>
        </CardHeader>
        <CardContent>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Date</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Check in</TableHead>
                <TableHead>Check out</TableHead>
                <TableHead>Notes</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {historyPending
                ? Array.from({ length: 4 }).map((_, i) => (
                    <TableRow key={i}>
                      <TableCell colSpan={5}>
                        <Skeleton className="h-5 w-full" />
                      </TableCell>
                    </TableRow>
                  ))
                : history!.content.map((record) => (
                    <TableRow key={record.id}>
                      <TableCell className="font-medium">{new Date(record.workDate).toLocaleDateString()}</TableCell>
                      <TableCell>
                        <Badge variant={statusVariant[record.status]}>{record.status}</Badge>
                      </TableCell>
                      <TableCell className="text-muted-foreground">
                        {record.checkIn ? new Date(record.checkIn).toLocaleTimeString() : '—'}
                      </TableCell>
                      <TableCell className="text-muted-foreground">
                        {record.checkOut ? new Date(record.checkOut).toLocaleTimeString() : '—'}
                      </TableCell>
                      <TableCell className="text-muted-foreground">{record.notes ?? '—'}</TableCell>
                    </TableRow>
                  ))}
              {!historyPending && history!.content.length === 0 && (
                <TableRow>
                  <TableCell colSpan={5} className="py-8 text-center text-muted-foreground">
                    No attendance recorded yet.
                  </TableCell>
                </TableRow>
              )}
            </TableBody>
          </Table>
        </CardContent>
      </Card>
    </div>
  )
}
