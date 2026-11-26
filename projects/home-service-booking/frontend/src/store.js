import { reactive } from 'vue'

function readStoredUser() {
  try {
    return JSON.parse(localStorage.getItem('user') || 'null')
  } catch (error) {
    return null
  }
}

/**
 * 全局登录状态：token 与用户信息同时写入 localStorage，刷新页面后仍然有效。
 */
export const session = reactive({
  token: localStorage.getItem('token') || '',
  user: readStoredUser(),
})

export function setSession(token, user) {
  session.token = token
  session.user = user
  localStorage.setItem('token', token)
  localStorage.setItem('user', JSON.stringify(user))
}

export function clearSession() {
  session.token = ''
  session.user = null
  localStorage.removeItem('token')
  localStorage.removeItem('user')
}
