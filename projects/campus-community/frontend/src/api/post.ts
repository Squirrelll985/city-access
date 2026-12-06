import request from '@/utils/request'
import type { ForumCategory, PageResult, Post, Result, Role, MenuItem } from '@/types'

export function getPosts(params: Record<string, unknown>) {
  return request.get<any, Result<PageResult<Post>>>('/posts', { params })
}

export function getPost(id: number) {
  return request.get<any, Result<Post>>(`/posts/${id}`)
}

export function createPost(data: Record<string, unknown>) {
  return request.post<any, Result<void>>('/posts', data)
}

export function updatePost(id: number, data: Record<string, unknown>) {
  return request.put<any, Result<void>>(`/posts/${id}`, data)
}

export function deletePost(id: number) {
  return request.delete<any, Result<void>>(`/posts/${id}`)
}

export function likePost(id: number) {
  return request.post<any, Result<void>>(`/posts/${id}/like`)
}

export function favoritePost(id: number) {
  return request.post<any, Result<void>>(`/posts/${id}/favorite`)
}

export function getHotPosts(limit = 10) {
  return request.get<any, Result<Post[]>>(`/posts/hot`, { params: { limit } })
}

export function getMyPosts(params: Record<string, unknown>) {
  return request.get<any, Result<PageResult<Post>>>('/posts/my', { params })
}

export function getFavorites(params: Record<string, unknown>) {
  return request.get<any, Result<PageResult<Post>>>('/posts/favorites', { params })
}

export function getCategories() {
  return request.get<any, Result<ForumCategory[]>>('/posts/categories')
}

export function getRoles() {
  return request.get<any, Result<Role[]>>('/roles')
}

export function getMenus() {
  return request.get<any, Result<MenuItem[]>>('/menus')
}

export function getRoleMenus(id: number) {
  return request.get<any, Result<MenuItem[]>>(`/roles/${id}/menus`)
}

export function assignRoleMenus(id: number, menuIds: number[]) {
  return request.put<any, Result<void>>(`/roles/${id}/menus`, menuIds)
}

export function createRole(data: Record<string, unknown>) {
  return request.post<any, Result<void>>('/roles', data)
}

export function updateRole(id: number, data: Record<string, unknown>) {
  return request.put<any, Result<void>>(`/roles/${id}`, data)
}

export function deleteRole(id: number) {
  return request.delete<any, Result<void>>(`/roles/${id}`)
}
