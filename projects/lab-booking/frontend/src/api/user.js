import request from './request'

// 用户分页（管理员）
export function getUsers(params) {
  return request.get('/api/users', { params })
}

// 启用 / 禁用
export function updateUserStatus(id, status) {
  return request.put(`/api/users/${id}/status`, { status })
}

// 重置密码为 123456
export function resetUserPassword(id) {
  return request.put(`/api/users/${id}/reset-password`)
}
