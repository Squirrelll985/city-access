import request from '@/utils/request'
import type { LoginResult, Result, User } from '@/types'

export function login(data: { username: string; password: string }) {
  return request.post<any, Result<LoginResult>>('/auth/login', data)
}

export function register(data: {
  username: string
  password: string
  nickname: string
  email?: string
  phone?: string
  roleType?: string
}) {
  return request.post<any, Result<void>>('/auth/register', data)
}

export function getProfile() {
  return request.get<any, Result<User>>('/auth/profile')
}

export function updateProfile(data: Partial<User>) {
  return request.put<any, Result<User>>('/auth/profile', data)
}

export function updatePassword(data: { oldPassword: string; newPassword: string }) {
  return request.put<any, Result<void>>('/auth/password', data)
}

export function logout() {
  return request.post<any, Result<void>>('/auth/logout')
}
