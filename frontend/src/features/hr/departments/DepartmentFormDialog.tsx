import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { z } from 'zod'
import { Dialog } from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'
import { createDepartment, updateDepartment } from './api'
import type { DepartmentResponse } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const departmentSchema = z.object({
  name: z.string().min(1, 'Required').max(150),
  description: z.string().max(500).optional().or(z.literal('')),
})
type DepartmentFormValues = z.infer<typeof departmentSchema>

interface DepartmentFormDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  department?: DepartmentResponse
}

export function DepartmentFormDialog({ open, onOpenChange, department }: DepartmentFormDialogProps) {
  const queryClient = useQueryClient()
  const isEdit = !!department

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<DepartmentFormValues>({
    resolver: zodResolver(departmentSchema),
    defaultValues: { name: '', description: '' },
  })

  useEffect(() => {
    if (open) {
      reset(department ? { name: department.name, description: department.description ?? '' } : { name: '', description: '' })
    }
  }, [open, department, reset])

  const mutation = useMutation({
    mutationFn: (values: DepartmentFormValues) => {
      const payload = { name: values.name, description: values.description || null }
      return isEdit ? updateDepartment(department.id, payload) : createDepartment(payload)
    },
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['departments'] })
      onOpenChange(false)
    },
  })

  const serverError =
    isAxiosError<ApiErrorResponse>(mutation.error) && mutation.error.response?.data?.message
      ? mutation.error.response.data.message
      : mutation.isError
        ? 'Failed to save department.'
        : null

  return (
    <Dialog open={open} onOpenChange={onOpenChange} title={isEdit ? 'Edit department' : 'New department'}>
      <form onSubmit={handleSubmit((values) => mutation.mutate(values))} noValidate className="flex flex-col gap-4">
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="name">Name</Label>
          <Input id="name" aria-invalid={!!errors.name} {...register('name')} />
          {errors.name && <p className="text-xs text-destructive">{errors.name.message}</p>}
        </div>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="description">Description</Label>
          <Textarea id="description" {...register('description')} />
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
            {mutation.isPending ? 'Saving…' : isEdit ? 'Save changes' : 'Create department'}
          </Button>
        </div>
      </form>
    </Dialog>
  )
}
