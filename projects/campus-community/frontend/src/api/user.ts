import request from '@/utils/request'
import type { PageResult, Result, User } from '@/types'

export function getUsers(params: Record<string, unknown>) {
  return request.get<any, Result<PageResult<User>>>('/users', { params })
}

export function getUser(id: number) {
  return request.get<any, Result<User>>(`/users/${id}`)
}

export function createUser(data: Record<string, unknown>) {
  return request.post<any, Result<void>>('/users', data)
}

export function updateUser(id: number, data: Record<string, unknown>) {
  return request.put<any, Result<void>>(`/users/${id}`, data)
}

export function deleteUser(id: number) {
  return request.delete<any, Result<void>>(`/users/${id}`)
}

export function updateUserStatus(id: number, status: number) {
  return request.put<any, Result<void>>(`/users/${id}/status`, { status })
}

export function assignRoles(id: number, roleIds: number[]) {
  return request.put<any, Result<void>>(`/users/${id}/roles`, roleIds)
}
