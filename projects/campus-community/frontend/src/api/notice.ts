import request from '@/utils/request'
import type { Notice, PageResult, Result } from '@/types'

export function getNotices(params: Record<string, unknown>) {
  return request.get<any, Result<PageResult<Notice>>>('/notices', { params })
}

export function getNotice(id: number) {
  return request.get<any, Result<Notice>>(`/notices/${id}`)
}

export function createNotice(data: Record<string, unknown>) {
  return request.post<any, Result<void>>('/notices', data)
}

export function updateNotice(id: number, data: Record<string, unknown>) {
  return request.put<any, Result<void>>(`/notices/${id}`, data)
}

export function deleteNotice(id: number) {
  return request.delete<any, Result<void>>(`/notices/${id}`)
}

export function topNotice(id: number, isTop: number) {
  return request.put<any, Result<void>>(`/notices/${id}/top`, { isTop })
}
