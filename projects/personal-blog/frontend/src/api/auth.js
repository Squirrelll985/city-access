import request from './request'

/**
 * 认证相关接口
 * POST /auth/login
 * POST /auth/register
 * GET  /auth/me
 * POST /auth/logout
 */

export function login(data) {
  return request.post('/auth/login', data)
}

export function register(data) {
  return request.post('/auth/register', data)
}

export function getMe() {
  return request.get('/auth/me')
}

export function logout() {
  return request.post('/auth/logout')
}
