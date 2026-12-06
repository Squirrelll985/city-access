import request from '@/utils/request'
import type { DashboardData, ForumCategory, Result, SysSetting, SensitiveWord } from '@/types'

export function getStatistics() {
  return request.get<any, Result<DashboardData>>('/dashboard/statistics')
}

export function getLogs(params: Record<string, unknown>) {
  return request.get<any, Result<{ records: Record<string, unknown>[]; total: number }>>('/dashboard/logs', { params })
}

export function getSettings() {
  return request.get<any, Result<SysSetting[]>>('/dashboard/settings')
}

export function updateSettings(settings: SysSetting[]) {
  return request.put<any, Result<void>>('/dashboard/settings', settings)
}

export function getAdminCategories() {
  return request.get<any, Result<ForumCategory[]>>('/dashboard/categories')
}

export function saveCategory(data: ForumCategory) {
  return request.post<any, Result<void>>('/dashboard/categories', data)
}

export function deleteCategory(id: number) {
  return request.delete<any, Result<void>>(`/dashboard/categories/${id}`)
}

export function getSensitiveWords() {
  return request.get<any, Result<SensitiveWord[]>>('/dashboard/sensitive-words')
}

export function saveSensitiveWord(data: SensitiveWord) {
  return request.post<any, Result<void>>('/dashboard/sensitive-words', data)
}

export function deleteSensitiveWord(id: number) {
  return request.delete<any, Result<void>>(`/dashboard/sensitive-words/${id}`)
}
