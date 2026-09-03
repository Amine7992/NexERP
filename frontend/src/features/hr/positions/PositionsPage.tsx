import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { Plus, Pencil } from 'lucide-react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { Skeleton } from '@/components/ui/skeleton'
import { Button } from '@/components/ui/button'
import { useAuthStore } from '@/stores/auth-store'
import { listPositions } from './api'
import { PositionFormDialog } from './PositionFormDialog'
import type { PositionResponse } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

export default function PositionsPage() {
  const [dialogState, setDialogState] = useState<{ open: boolean; position?: PositionResponse }>({ open: false })
  const hasPermission = useAuthStore((state) => state.hasPermission)
  const canCreate = hasPermission('hr.create')
  const canUpdate = hasPermission('hr.update')

  const { data, isPending, isError, error } = useQuery({ queryKey: ['positions'], queryFn: listPositions })

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-semibold">Positions</h1>
        {canCreate && (
          <Button onClick={() => setDialogState({ open: true })}>
            <Plus className="size-4" />
            New position
          </Button>
        )}
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="text-base font-medium">All positions</CardTitle>
        </CardHeader>
        <CardContent>
          {isError ? (
            <p className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">
              {isAxiosError<ApiErrorResponse>(error) && error.response?.data?.message
                ? error.response.data.message
                : 'Failed to load positions.'}
            </p>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Title</TableHead>
                  <TableHead>Department</TableHead>
                  <TableHead>Description</TableHead>
                  {canUpdate && <TableHead className="text-right">Actions</TableHead>}
                </TableRow>
              </TableHeader>
              <TableBody>
                {isPending
                  ? Array.from({ length: 4 }).map((_, i) => (
                      <TableRow key={i}>
                        <TableCell colSpan={4}>
                          <Skeleton className="h-5 w-full" />
                        </TableCell>
                      </TableRow>
                    ))
                  : data!.map((position) => (
                      <TableRow key={position.id}>
                        <TableCell className="font-medium">{position.title}</TableCell>
                        <TableCell className="text-muted-foreground">{position.departmentName ?? '—'}</TableCell>
                        <TableCell className="text-muted-foreground">{position.description ?? '—'}</TableCell>
                        {canUpdate && (
                          <TableCell className="text-right">
                            <Button
                              variant="ghost"
                              size="icon"
                              onClick={() => setDialogState({ open: true, position })}
                              aria-label={`Edit ${position.title}`}
                            >
                              <Pencil className="size-4" />
                            </Button>
                          </TableCell>
                        )}
                      </TableRow>
                    ))}
                {!isPending && data!.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={4} className="py-8 text-center text-muted-foreground">
                      No positions found.
                    </TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
          )}
        </CardContent>
      </Card>

      <PositionFormDialog
        open={dialogState.open}
        onOpenChange={(open) => setDialogState({ open, position: open ? dialogState.position : undefined })}
        position={dialogState.position}
      />
    </div>
  )
}
