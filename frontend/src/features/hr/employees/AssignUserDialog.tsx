import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { Dialog } from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import { listUsers } from '@/features/users/api'
import { assignEmployeeUser } from './api'
import type { EmployeeResponse } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

interface AssignUserDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  employee?: EmployeeResponse
}

export function AssignUserDialog({ open, onOpenChange, employee }: AssignUserDialogProps) {
  const queryClient = useQueryClient()
  const [userId, setUserId] = useState('')
  const [initializedForEmployeeId, setInitializedForEmployeeId] = useState<string | undefined>(undefined)

  const { data: users } = useQuery({ queryKey: ['users', 'picker'], queryFn: () => listUsers({ page: 0, size: 200 }), enabled: open })

  // Reset the picker to the employee's current link whenever the dialog is
  // (re)opened for a (possibly different) employee - adjusting state during
  // render instead of an Effect, per React's guidance for this exact case.
  if (open && employee?.id !== initializedForEmployeeId) {
    setInitializedForEmployeeId(employee?.id)
    setUserId(employee?.userId ?? '')
  }

  const mutation = useMutation({
    mutationFn: () => assignEmployeeUser(employee!.id, userId || null),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['employees'] })
      onOpenChange(false)
    },
  })

  const serverError =
    isAxiosError<ApiErrorResponse>(mutation.error) && mutation.error.response?.data?.message
      ? mutation.error.response.data.message
      : mutation.isError
        ? 'Failed to link user account.'
        : null

  if (!employee) return null

  return (
    <Dialog
      open={open}
      onOpenChange={onOpenChange}
      title="Link login account"
      description={`Link ${employee.firstName} ${employee.lastName} to a login account for self-service access.`}
    >
      <div className="flex flex-col gap-4">
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="userId">User account</Label>
          <Select id="userId" value={userId} onChange={(e) => setUserId(e.target.value)}>
            <option value="">None (unlink)</option>
            {users?.content.map((u) => (
              <option key={u.id} value={u.id}>
                {u.firstName} {u.lastName} ({u.email})
              </option>
            ))}
          </Select>
        </div>

        {serverError && (
          <p role="alert" className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">
            {serverError}
          </p>
        )}

        <div className="flex justify-end gap-2">
          <Button type="button" variant="outline" onClick={() => onOpenChange(false)}>
            Cancel
          </Button>
          <Button type="button" disabled={mutation.isPending} onClick={() => mutation.mutate()}>
            {mutation.isPending ? 'Saving…' : 'Save'}
          </Button>
        </div>
      </div>
    </Dialog>
  )
}
