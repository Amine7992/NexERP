import { useState } from 'react'
import { useQuery, useMutation, useQueryClient, keepPreviousData } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { Plus, Pencil, Trash2, Link2 } from 'lucide-react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { Badge } from '@/components/ui/badge'
import { Skeleton } from '@/components/ui/skeleton'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { useAuthStore } from '@/stores/auth-store'
import { listDepartments } from '@/features/hr/departments/api'
import { listEmployees, deleteEmployee } from './api'
import { EmployeeFormDialog } from './EmployeeFormDialog'
import { AssignUserDialog } from './AssignUserDialog'
import type { EmployeeResponse, EmployeeStatus } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const PAGE_SIZE = 10

const statusVariant: Record<EmployeeStatus, 'success' | 'secondary' | 'destructive'> = {
  ACTIVE: 'success',
  ON_LEAVE: 'secondary',
  TERMINATED: 'destructive',
}

export default function EmployeesPage() {
  const [page, setPage] = useState(0)
  const [search, setSearch] = useState('')
  const [departmentId, setDepartmentId] = useState('')
  const [status, setStatus] = useState<EmployeeStatus | ''>('')
  const [formDialog, setFormDialog] = useState<{ open: boolean; employee?: EmployeeResponse }>({ open: false })
  const [assignDialog, setAssignDialog] = useState<{ open: boolean; employee?: EmployeeResponse }>({ open: false })

  const hasPermission = useAuthStore((state) => state.hasPermission)
  const canCreate = hasPermission('hr.create')
  const canUpdate = hasPermission('hr.update')
  const queryClient = useQueryClient()

  const { data: departments } = useQuery({ queryKey: ['departments'], queryFn: listDepartments })

  const { data, isPending, isError, error, isFetching } = useQuery({
    queryKey: ['employees', { page, search, departmentId, status }],
    queryFn: () =>
      listEmployees({
        page,
        size: PAGE_SIZE,
        search: search || undefined,
        departmentId: departmentId || undefined,
        status: status || undefined,
      }),
    placeholderData: keepPreviousData,
  })

  const deleteMutation = useMutation({
    mutationFn: deleteEmployee,
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['employees'] }),
  })

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-semibold">Employees</h1>
        {canCreate && (
          <Button onClick={() => setFormDialog({ open: true })}>
            <Plus className="size-4" />
            New employee
          </Button>
        )}
      </div>

      <Card>
        <CardHeader className="flex-row flex-wrap items-center justify-between gap-3 space-y-0">
          <CardTitle className="text-base font-medium">All employees</CardTitle>
          <div className="flex flex-wrap gap-2">
            <Input
              placeholder="Search by name or employee #…"
              value={search}
              onChange={(event) => {
                setSearch(event.target.value)
                setPage(0)
              }}
              className="max-w-xs"
            />
            <Select
              value={departmentId}
              onChange={(event) => {
                setDepartmentId(event.target.value)
                setPage(0)
              }}
              className="w-44"
            >
              <option value="">All departments</option>
              {departments?.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.name}
                </option>
              ))}
            </Select>
            <Select
              value={status}
              onChange={(event) => {
                setStatus(event.target.value as EmployeeStatus | '')
                setPage(0)
              }}
              className="w-40"
            >
              <option value="">All statuses</option>
              <option value="ACTIVE">Active</option>
              <option value="ON_LEAVE">On leave</option>
              <option value="TERMINATED">Terminated</option>
            </Select>
          </div>
        </CardHeader>
        <CardContent>
          {isError ? (
            <p className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">
              {isAxiosError<ApiErrorResponse>(error) && error.response?.data?.message
                ? error.response.data.message
                : 'Failed to load employees.'}
            </p>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Employee #</TableHead>
                  <TableHead>Name</TableHead>
                  <TableHead>Department</TableHead>
                  <TableHead>Position</TableHead>
                  <TableHead>Status</TableHead>
                  {canUpdate && <TableHead className="text-right">Actions</TableHead>}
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
                  : data!.content.map((employee) => (
                      <TableRow key={employee.id}>
                        <TableCell className="font-mono text-xs">{employee.employeeNumber}</TableCell>
                        <TableCell className="font-medium">
                          {employee.firstName} {employee.lastName}
                        </TableCell>
                        <TableCell className="text-muted-foreground">{employee.departmentName ?? '—'}</TableCell>
                        <TableCell className="text-muted-foreground">{employee.positionTitle ?? '—'}</TableCell>
                        <TableCell>
                          <Badge variant={statusVariant[employee.status]}>{employee.status}</Badge>
                        </TableCell>
                        {canUpdate && (
                          <TableCell className="text-right">
                            <div className="flex justify-end gap-1">
                              <Button
                                variant="ghost"
                                size="icon"
                                onClick={() => setAssignDialog({ open: true, employee })}
                                aria-label={`Link login account for ${employee.firstName} ${employee.lastName}`}
                              >
                                <Link2 className="size-4" />
                              </Button>
                              <Button
                                variant="ghost"
                                size="icon"
                                onClick={() => setFormDialog({ open: true, employee })}
                                aria-label={`Edit ${employee.firstName} ${employee.lastName}`}
                              >
                                <Pencil className="size-4" />
                              </Button>
                              <Button
                                variant="ghost"
                                size="icon"
                                onClick={() => {
                                  if (confirm(`Remove employee "${employee.firstName} ${employee.lastName}"?`)) {
                                    deleteMutation.mutate(employee.id)
                                  }
                                }}
                                aria-label={`Delete ${employee.firstName} ${employee.lastName}`}
                              >
                                <Trash2 className="size-4" />
                              </Button>
                            </div>
                          </TableCell>
                        )}
                      </TableRow>
                    ))}
                {!isPending && data!.content.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={6} className="py-8 text-center text-muted-foreground">
                      No employees found.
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

      <EmployeeFormDialog
        open={formDialog.open}
        onOpenChange={(open) => setFormDialog({ open, employee: open ? formDialog.employee : undefined })}
        employee={formDialog.employee}
      />
      <AssignUserDialog
        open={assignDialog.open}
        onOpenChange={(open) => setAssignDialog({ open, employee: open ? assignDialog.employee : undefined })}
        employee={assignDialog.employee}
      />
    </div>
  )
}
