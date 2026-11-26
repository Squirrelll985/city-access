import request from './request'

// 登录
export function login(data) {
  return request.post('/api/auth/login', data)
}

// 注册（固定 STUDENT）
export function register(data) {
  return request.post('/api/auth/register', data)
}

// 当前用户
export function getProfile() {
  return request.get('/api/auth/me')
}

// 修改资料
export function updateProfile(data) {
  return request.put('/api/auth/profile', data)
}

// 修改密码
export function changePassword(data) {
  return request.put('/api/auth/password', data)
}

// 当前角色菜单树
export function getMenus() {
  return request.get('/api/auth/menus')
}
