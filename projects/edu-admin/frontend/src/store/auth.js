import { reactive } from 'vue'

const TOKEN_KEY = 'sm_token'
const USER_KEY = 'sm_user'

function readUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch {
    return null
  }
}

export const authState = reactive({
  token: localStorage.getItem(TOKEN_KEY) || '',
  user: readUser()
})

export function getToken() {
  return authState.token
}

export function isLoggedIn() {
  return Boolean(authState.token)
}

export function isAdmin() {
  return authState.user?.role === 'ADMIN'
}

export function setAuth(payload) {
  authState.token = payload.token
  authState.user = payload.user
  localStorage.setItem(TOKEN_KEY, payload.token)
  localStorage.setItem(USER_KEY, JSON.stringify(payload.user))
}

export function updateUser(user) {
  authState.user = { ...(authState.user || {}), ...user }
  localStorage.setItem(USER_KEY, JSON.stringify(authState.user))
}

export function clearAuth() {
  authState.token = ''
  authState.user = null
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

export function roleLabel(role) {
  return role === 'ADMIN' ? '系统管理员' : role === 'TEACHER' ? '教师' : '用户'
}
