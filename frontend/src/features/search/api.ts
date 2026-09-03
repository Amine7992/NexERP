import { apiClient } from '@/lib/api-client'
import type { SearchResultResponse } from './types'

export async function search(query: string): Promise<SearchResultResponse[]> {
  const { data } = await apiClient.get<SearchResultResponse[]>('/search', { params: { q: query } })
  return data
}
