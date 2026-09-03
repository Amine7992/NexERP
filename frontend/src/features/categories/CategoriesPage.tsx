import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
import { Plus, Pencil, Trash2 } from 'lucide-react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { Skeleton } from '@/components/ui/skeleton'
import { Button } from '@/components/ui/button'
import { useAuthStore } from '@/stores/auth-store'
import { listCategories, deleteCategory } from './api'
import { CategoryFormDialog } from './CategoryFormDialog'
import type { CategoryResponse } from './types'
import type { ApiErrorResponse } from '@/lib/api-client'

export default function CategoriesPage() {
  const [dialogState, setDialogState] = useState<{ open: boolean; category?: CategoryResponse }>({ open: false })
  const hasPermission = useAuthStore((state) => state.hasPermission)
  const canCreate = hasPermission('inventory.create')
  const canUpdate = hasPermission('inventory.update')
  const canDelete = hasPermission('inventory.delete')
  const queryClient = useQueryClient()

  const { data, isPending, isError, error } = useQuery({ queryKey: ['categories'], queryFn: listCategories })

  const deleteMutation = useMutation({
    mutationFn: deleteCategory,
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['categories'] }),
  })

  const nameById = new Map((data ?? []).map((c) => [c.id, c.name]))

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-semibold">Categories</h1>
        {canCreate && (
          <Button onClick={() => setDialogState({ open: true })}>
            <Plus className="size-4" />
            New category
          </Button>
        )}
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="text-base font-medium">All categories</CardTitle>
        </CardHeader>
        <CardContent>
          {isError ? (
            <p className="rounded-md bg-destructive/10 px-3 py-2 text-sm text-destructive">
              {isAxiosError<ApiErrorResponse>(error) && error.response?.data?.message
                ? error.response.data.message
                : 'Failed to load categories.'}
            </p>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Name</TableHead>
                  <TableHead>Description</TableHead>
                  <TableHead>Parent</TableHead>
                  {(canUpdate || canDelete) && <TableHead className="text-right">Actions</TableHead>}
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
                  : data!.map((category) => (
                      <TableRow key={category.id}>
                        <TableCell className="font-medium">{category.name}</TableCell>
                        <TableCell className="text-muted-foreground">{category.description ?? '—'}</TableCell>
                        <TableCell className="text-muted-foreground">
                          {category.parentId ? (nameById.get(category.parentId) ?? '—') : '—'}
                        </TableCell>
                        {(canUpdate || canDelete) && (
                          <TableCell className="text-right">
                            <div className="flex justify-end gap-1">
                              {canUpdate && (
                                <Button
                                  variant="ghost"
                                  size="icon"
                                  onClick={() => setDialogState({ open: true, category })}
                                  aria-label={`Edit ${category.name}`}
                                >
                                  <Pencil className="size-4" />
                                </Button>
                              )}
                              {canDelete && (
                                <Button
                                  variant="ghost"
                                  size="icon"
                                  onClick={() => {
                                    if (confirm(`Delete category "${category.name}"?`)) {
                                      deleteMutation.mutate(category.id)
                                    }
                                  }}
                                  aria-label={`Delete ${category.name}`}
                                >
                                  <Trash2 className="size-4" />
                                </Button>
                              )}
                            </div>
                          </TableCell>
                        )}
                      </TableRow>
                    ))}
                {!isPending && data!.length === 0 && (
                  <TableRow>
                    <TableCell colSpan={4} className="py-8 text-center text-muted-foreground">
                      No categories found.
                    </TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
          )}
        </CardContent>
      </Card>

      <CategoryFormDialog
        open={dialogState.open}
        onOpenChange={(open) => setDialogState({ open, category: open ? dialogState.category : undefined })}
        category={dialogState.category}
      />
    </div>
  )
}
