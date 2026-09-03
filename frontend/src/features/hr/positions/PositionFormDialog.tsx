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
import { Textarea } from '@/components/ui/textarea'
import { listDepartments } from '@/features/hr/departments/api'
import { createPosition, updatePosition } from './api'
import type { PositionResponse } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const positionSchema = z.object({
  title: z.string().min(1, 'Required').max(150),
  departmentId: z.string().optional().or(z.literal('')),
  description: z.string().max(500).optional().or(z.literal('')),
})
type PositionFormValues = z.infer<typeof positionSchema>

interface PositionFormDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  position?: PositionResponse
}

export function PositionFormDialog({ open, onOpenChange, position }: PositionFormDialogProps) {
  const queryClient = useQueryClient()
  const isEdit = !!position

  const { data: departments } = useQuery({ queryKey: ['departments'], queryFn: listDepartments, enabled: open })

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<PositionFormValues>({
    resolver: zodResolver(positionSchema),
    defaultValues: { title: '', departmentId: '', description: '' },
  })

  useEffect(() => {
    if (open) {
      reset(
        position
          ? { title: position.title, departmentId: position.departmentId ?? '', description: position.description ?? '' }
          : { title: '', departmentId: '', description: '' },
      )
    }
  }, [open, position, reset])

  const mutation = useMutation({
    mutationFn: (values: PositionFormValues) => {
      const payload = { title: values.title, departmentId: values.departmentId || null, description: values.description || null }
      return isEdit ? updatePosition(position.id, payload) : createPosition(payload)
    },
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['positions'] })
      onOpenChange(false)
    },
  })

  const serverError =
    isAxiosError<ApiErrorResponse>(mutation.error) && mutation.error.response?.data?.message
      ? mutation.error.response.data.message
      : mutation.isError
        ? 'Failed to save position.'
        : null

  return (
    <Dialog open={open} onOpenChange={onOpenChange} title={isEdit ? 'Edit position' : 'New position'}>
      <form onSubmit={handleSubmit((values) => mutation.mutate(values))} noValidate className="flex flex-col gap-4">
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="title">Title</Label>
          <Input id="title" aria-invalid={!!errors.title} {...register('title')} />
          {errors.title && <p className="text-xs text-destructive">{errors.title.message}</p>}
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
            {mutation.isPending ? 'Saving…' : isEdit ? 'Save changes' : 'Create position'}
          </Button>
        </div>
      </form>
    </Dialog>
  )
}
