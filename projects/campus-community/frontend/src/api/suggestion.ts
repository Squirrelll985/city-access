import request from '@/utils/request'
import type { PageResult, Result, Suggestion } from '@/types'

export function getSuggestions(params: Record<string, unknown>) {
  return request.get<any, Result<PageResult<Suggestion>>>('/suggestions', { params })
}

export function getSuggestion(id: number) {
  return request.get<any, Result<Suggestion>>(`/suggestions/${id}`)
}

export function createSuggestion(data: Record<string, unknown>) {
  return request.post<any, Result<void>>('/suggestions', data)
}

export function updateSuggestion(id: number, data: Record<string, unknown>) {
  return request.put<any, Result<void>>(`/suggestions/${id}`, data)
}

export function deleteSuggestion(id: number) {
  return request.delete<any, Result<void>>(`/suggestions/${id}`)
}

export function auditSuggestion(id: number, data: Record<string, unknown>) {
  return request.put<any, Result<void>>(`/suggestions/${id}/audit`, data)
}

export function updateSuggestionStatus(id: number, status: string, remark?: string) {
  return request.put<any, Result<void>>(`/suggestions/${id}/status`, { status, remark })
}

export function getMySuggestions(params: Record<string, unknown>) {
  return request.get<any, Result<PageResult<Suggestion>>>('/suggestions/my', { params })
}
