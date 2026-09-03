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
import { listDepartments } from '@/features/hr/departments/api'
import { listPositions } from '@/features/hr/positions/api'
import { createEmployee, updateEmployee } from './api'
import type { EmployeeResponse } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const employeeSchema = z.object({
  firstName: z.string().min(1, 'Required').max(100),
  lastName: z.string().min(1, 'Required').max(100),
  email: z.string().email('Invalid email').max(255).optional().or(z.literal('')),
  phone: z.string().max(50).optional().or(z.literal('')),
  departmentId: z.string().optional().or(z.literal('')),
  positionId: z.string().optional().or(z.literal('')),
  hireDate: z.string().min(1, 'Required'),
  status: z.enum(['ACTIVE', 'ON_LEAVE', 'TERMINATED']),
  terminationDate: z.string().optional().or(z.literal('')),
})
type EmployeeFormValues = z.infer<typeof employeeSchema>

interface EmployeeFormDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  employee?: EmployeeResponse
}

export function EmployeeFormDialog({ open, onOpenChange, employee }: EmployeeFormDialogProps) {
  const queryClient = useQueryClient()
  const isEdit = !!employee

  const { data: departments } = useQuery({ queryKey: ['departments'], queryFn: listDepartments, enabled: open })
  const { data: positions } = useQuery({ queryKey: ['positions'], queryFn: listPositions, enabled: open })

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<EmployeeFormValues>({
    resolver: zodResolver(employeeSchema),
    defaultValues: {
      firstName: '',
      lastName: '',
      email: '',
      phone: '',
      departmentId: '',
      positionId: '',
      hireDate: '',
      status: 'ACTIVE',
      terminationDate: '',
    },
  })

  useEffect(() => {
    if (open) {
      reset(
        employee
          ? {
              firstName: employee.firstName,
              lastName: employee.lastName,
              email: employee.email ?? '',
              phone: employee.phone ?? '',
              departmentId: employee.departmentId ?? '',
              positionId: employee.positionId ?? '',
              hireDate: employee.hireDate,
              status: employee.status,
              terminationDate: employee.terminationDate ?? '',
            }
          : {
              firstName: '',
              lastName: '',
              email: '',
              phone: '',
              departmentId: '',
              positionId: '',
              hireDate: '',
              status: 'ACTIVE',
              terminationDate: '',
            },
      )
    }
  }, [open, employee, reset])

  const mutation = useMutation({
    mutationFn: (values: EmployeeFormValues) => {
      const shared = {
        firstName: values.firstName,
        lastName: values.lastName,
        email: values.email || null,
        phone: values.phone || null,
        departmentId: values.departmentId || null,
        positionId: values.positionId || null,
      }
      return isEdit
        ? updateEmployee(employee.id, { ...shared, status: values.status, terminationDate: values.terminationDate || null })
        : createEmployee({ ...shared, hireDate: values.hireDate })
    },
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['employees'] })
      onOpenChange(false)
    },
  })

  const serverError =
    isAxiosError<ApiErrorResponse>(mutation.error) && mutation.error.response?.data?.message
      ? mutation.error.response.data.message
      : mutation.isError
        ? 'Failed to save employee.'
        : null

  return (
    <Dialog open={open} onOpenChange={onOpenChange} title={isEdit ? 'Edit employee' : 'New employee'} className="max-w-2xl">
      <form onSubmit={handleSubmit((values) => mutation.mutate(values))} noValidate className="flex flex-col gap-4">
        <div className="grid grid-cols-2 gap-4">
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="firstName">First name</Label>
            <Input id="firstName" aria-invalid={!!errors.firstName} {...register('firstName')} />
            {errors.firstName && <p className="text-xs text-destructive">{errors.firstName.message}</p>}
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="lastName">Last name</Label>
            <Input id="lastName" aria-invalid={!!errors.lastName} {...register('lastName')} />
            {errors.lastName && <p className="text-xs text-destructive">{errors.lastName.message}</p>}
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="email">Email</Label>
            <Input id="email" type="email" aria-invalid={!!errors.email} {...register('email')} />
            {errors.email && <p className="text-xs text-destructive">{errors.email.message}</p>}
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="phone">Phone</Label>
            <Input id="phone" {...register('phone')} />
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="departmentId">Department</Label>
            <Select id="departmentId" {...register('departmentId')}>
              <option value="">None</option>
              {departments?.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.name}
                </option>
              ))}
            </Select>
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="positionId">Position</Label>
            <Select id="positionId" {...register('positionId')}>
              <option value="">None</option>
              {positions?.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.title}
                </option>
              ))}
            </Select>
          </div>
          {!isEdit && (
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="hireDate">Hire date</Label>
              <Input id="hireDate" type="date" aria-invalid={!!errors.hireDate} {...register('hireDate')} />
              {errors.hireDate && <p className="text-xs text-destructive">{errors.hireDate.message}</p>}
            </div>
          )}
          {isEdit && (
            <>
              <div className="flex flex-col gap-1.5">
                <Label htmlFor="status">Status</Label>
                <Select id="status" {...register('status')}>
                  <option value="ACTIVE">Active</option>
                  <option value="ON_LEAVE">On leave</option>
                  <option value="TERMINATED">Terminated</option>
                </Select>
              </div>
              <div className="flex flex-col gap-1.5">
                <Label htmlFor="terminationDate">Termination date</Label>
                <Input id="terminationDate" type="date" {...register('terminationDate')} />
              </div>
            </>
          )}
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
            {mutation.isPending ? 'Saving…' : isEdit ? 'Save changes' : 'Create employee'}
          </Button>
        </div>
      </form>
    </Dialog>
  )
}
