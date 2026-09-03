import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { z } from 'zod'
import { Dialog } from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import { listEmployees } from '@/features/hr/employees/api'
import { recordAttendance } from './api'
import type { ApiErrorResponse } from '@/lib/api-client'

const attendanceSchema = z.object({
  employeeId: z.string().min(1, 'Required'),
  workDate: z.string().min(1, 'Required'),
  status: z.enum(['PRESENT', 'ABSENT', 'ON_LEAVE', 'HALF_DAY']),
  checkIn: z.string().optional().or(z.literal('')),
  checkOut: z.string().optional().or(z.literal('')),
  notes: z.string().max(500).optional().or(z.literal('')),
})
type AttendanceFormValues = z.infer<typeof attendanceSchema>

interface RecordAttendanceDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
}

export function RecordAttendanceDialog({ open, onOpenChange }: RecordAttendanceDialogProps) {
  const queryClient = useQueryClient()

  const { data: employees } = useQuery({
    queryKey: ['employees', 'picker'],
    queryFn: () => listEmployees({ page: 0, size: 200 }),
    enabled: open,
  })

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<AttendanceFormValues>({
    resolver: zodResolver(attendanceSchema),
    defaultValues: {
      employeeId: '',
      workDate: new Date().toISOString().slice(0, 10),
      status: 'PRESENT',
      checkIn: '',
      checkOut: '',
      notes: '',
    },
  })

  useEffect(() => {
    if (open) {
      reset({
        employeeId: '',
        workDate: new Date().toISOString().slice(0, 10),
        status: 'PRESENT',
        checkIn: '',
        checkOut: '',
        notes: '',
      })
    }
  }, [open, reset])

  const mutation = useMutation({
    mutationFn: (values: AttendanceFormValues) =>
      recordAttendance({
        employeeId: values.employeeId,
        workDate: values.workDate,
        status: values.status,
        checkIn: values.checkIn ? new Date(values.checkIn).toISOString() : null,
        checkOut: values.checkOut ? new Date(values.checkOut).toISOString() : null,
        notes: values.notes || null,
      }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['attendance'] })
      onOpenChange(false)
    },
  })

  const serverError =
    isAxiosError<ApiErrorResponse>(mutation.error) && mutation.error.response?.data?.message
      ? mutation.error.response.data.message
      : mutation.isError
        ? 'Failed to record attendance.'
        : null

  return (
    <Dialog open={open} onOpenChange={onOpenChange} title="Record attendance" description="Manual entry or correction for a single day.">
      <form onSubmit={handleSubmit((values) => mutation.mutate(values))} noValidate className="flex flex-col gap-4">
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="employeeId">Employee</Label>
          <Select id="employeeId" aria-invalid={!!errors.employeeId} {...register('employeeId')}>
            <option value="">Select an employee…</option>
            {employees?.content.map((e) => (
              <option key={e.id} value={e.id}>
                {e.employeeNumber} — {e.firstName} {e.lastName}
              </option>
            ))}
          </Select>
          {errors.employeeId && <p className="text-xs text-destructive">{errors.employeeId.message}</p>}
        </div>
        <div className="grid grid-cols-2 gap-4">
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="workDate">Date</Label>
            <Input id="workDate" type="date" aria-invalid={!!errors.workDate} {...register('workDate')} />
            {errors.workDate && <p className="text-xs text-destructive">{errors.workDate.message}</p>}
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="status">Status</Label>
            <Select id="status" {...register('status')}>
              <option value="PRESENT">Present</option>
              <option value="ABSENT">Absent</option>
              <option value="ON_LEAVE">On leave</option>
              <option value="HALF_DAY">Half day</option>
            </Select>
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="checkIn">Check in</Label>
            <Input id="checkIn" type="datetime-local" {...register('checkIn')} />
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="checkOut">Check out</Label>
            <Input id="checkOut" type="datetime-local" {...register('checkOut')} />
          </div>
        </div>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="notes">Notes</Label>
          <Input id="notes" {...register('notes')} />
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
          <Button type="submit" disabled={isSubmitting || mutation.isPending}>
            {mutation.isPending ? 'Saving…' : 'Save'}
          </Button>
        </div>
      </form>
    </Dialog>
  )
}
