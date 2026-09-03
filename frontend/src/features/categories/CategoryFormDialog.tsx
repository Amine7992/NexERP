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
import { createCategory, updateCategory, listCategories } from './api'
import type { CategoryResponse } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

const categorySchema = z.object({
  name: z.string().min(1, 'Required').max(150),
  description: z.string().max(500).optional().or(z.literal('')),
  parentId: z.string().optional().or(z.literal('')),
})
type CategoryFormValues = z.infer<typeof categorySchema>

interface CategoryFormDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  category?: CategoryResponse
}

export function CategoryFormDialog({ open, onOpenChange, category }: CategoryFormDialogProps) {
  const queryClient = useQueryClient()
  const isEdit = !!category

  const { data: categories } = useQuery({ queryKey: ['categories'], queryFn: listCategories, enabled: open })

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<CategoryFormValues>({
    resolver: zodResolver(categorySchema),
    defaultValues: { name: '', description: '', parentId: '' },
  })

  useEffect(() => {
    if (open) {
      reset(
        category
          ? { name: category.name, description: category.description ?? '', parentId: category.parentId ?? '' }
          : { name: '', description: '', parentId: '' },
      )
    }
  }, [open, category, reset])

  const mutation = useMutation({
    mutationFn: (values: CategoryFormValues) => {
      const payload = { name: values.name, description: values.description || null, parentId: values.parentId || null }
      return isEdit ? updateCategory(category.id, payload) : createCategory(payload)
    },
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['categories'] })
      onOpenChange(false)
    },
  })

  const serverError =
    isAxiosError<ApiErrorResponse>(mutation.error) && mutation.error.response?.data?.message
      ? mutation.error.response.data.message
      : mutation.isError
        ? 'Failed to save category.'
        : null

  return (
    <Dialog open={open} onOpenChange={onOpenChange} title={isEdit ? 'Edit category' : 'New category'}>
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
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="parentId">Parent category</Label>
          <Select id="parentId" {...register('parentId')}>
            <option value="">None</option>
            {categories
              ?.filter((c) => c.id !== category?.id)
              .map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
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
          <Button type="submit" disabled={isSubmitting || mutation.isPending}>
            {mutation.isPending ? 'Saving…' : isEdit ? 'Save changes' : 'Create category'}
          </Button>
        </div>
      </form>
    </Dialog>
  )
}
