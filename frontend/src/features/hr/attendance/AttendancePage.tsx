import { useState } from 'react'
import { useQuery, keepPreviousData } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { Plus } from 'lucide-react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { Badge } from '@/components/ui/badge'
import { Skeleton } from '@/components/ui/skeleton'
import { Button } from '@/components/ui/button'
import { Select } from '@/components/ui/select'
import { useAuthStore } from '@/stores/auth-store'
import { listEmployees } from '@/features/hr/employees/api'
import { listAttendance } from './api'
import { RecordAttendanceDialog } from './RecordAttendanceDialog'
import type { AttendanceStatus } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const PAGE_SIZE = 15

const statusVariant: Record<AttendanceStatus, 'success' | 'destructive' | 'secondary' | 'warning'> = {
  PRESENT: 'success',
  ABSENT: 'destructive',
  ON_LEAVE: 'secondary',
  HALF_DAY: 'warning',
}

export default function AttendancePage() {
  const [page, setPage] = useState(0)
  const [employeeId, setEmployeeId] = useState('')
  const [dialogOpen, setDialogOpen] = useState(false)

  const hasPermission = useAuthStore((state) => state.hasPermission)
  const canRecord = hasPermission('hr.update')

  const { data: employees } = useQuery({ queryKey: ['employees', 'picker'], queryFn: () => listEmployees({ page: 0, size: 200 }) })

  const { data, isPending, isError, error, isFetching } = useQuery({
    queryKey: ['attendance', { page, employeeId }],
    queryFn: () => listAttendance({ page, size: PAGE_SIZE, employeeId: employeeId || undefined }),
    placeholderData: keepPreviousData,
  })

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-semibold">Attendance</h1>
        {canRecord && (
          <Button onClick={() => setDialogOpen(true)}>
            <Plus className="size-4" />
            Record attendance
          </Button>
        )}
      </div>

      <Card>
        <CardHeader className="flex-row flex-wrap items-center justify-between gap-3 space-y-0">
          <CardTitle className="text-base font-medium">All attendance records</CardTitle>
          <Select
            value={employeeId}
            onChange={(event) => {
              setEmployeeId(event.target.value)
              setPage(0)
            }}
            className="w-56"
          >
            <option value="">All employees</option>
            {employees?.content.map((e) => (
              <option key={e.id} value={e.id}>
                {e.employeeNumber} — {e.firstName} {e.lastName}
              </option>
            ))}
          </Select>
        </CardHeader>
        <CardContent>
          {isError ? (
            <p className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">
              {isAxiosError<ApiErrorResponse>(error) && error.response?.data?.message
                ? error.response.data.message
                : 'Failed to load attendance records.'}
            </p>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Employee</TableHead>
                  <TableHead>Date</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Check in</TableHead>
                  <TableHead>Check out</TableHead>
                  <TableHead>Notes</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {isPending
                  ? Array.from({ length: 5 }).map((_, i) => (
                      <TableRow key={i}>
                        <TableCell colSpan={6}>
                          <Skeleton className="h-5 w-full" />
                        </TableCell>
                      </TableRow>
                    ))
                  : data!.content.map((record) => (
                      <TableRow key={record.id}>
                        <TableCell className="font-medium">{record.employeeName}</TableCell>
                        <TableCell className="text-muted-foreground">{new Date(record.workDate).toLocaleDateString()}</TableCell>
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
                {!isPending && data!.content.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={6} className="py-8 text-center text-muted-foreground">
                      No attendance records found.
                    </TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
          )}

          {data && data.totalPages > 1 && (
            <div className="mt-4 flex items-center justify-between text-sm text-muted-foreground">
              <span>
                Page {data.page + 1} of {data.totalPages} · {data.totalElements} total
              </span>
              <div className="flex gap-2">
                <Button variant="outline" size="sm" disabled={page === 0 || isFetching} onClick={() => setPage((p) => Math.max(0, p - 1))}>
                  Previous
                </Button>
                <Button
                  variant="outline"
                  size="sm"
                  disabled={data.page + 1 >= data.totalPages || isFetching}
                  onClick={() => setPage((p) => p + 1)}
                >
                  Next
                </Button>
              </div>
            </div>
          )}
        </CardContent>
      </Card>

      <RecordAttendanceDialog open={dialogOpen} onOpenChange={setDialogOpen} />
    </div>
  )
}
