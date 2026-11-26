import { defineStore } from 'pinia'
import { ref } from 'vue'
import { authApi } from '../api'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('lab_admin_token') || '')
  const user = ref(JSON.parse(localStorage.getItem('lab_admin_user') || 'null'))

  async function login(payload) {
    const data = await authApi.login(payload)
    token.value = data.token
    user.value = data.user
    localStorage.setItem('lab_admin_token', data.token)
    localStorage.setItem('lab_admin_user', JSON.stringify(data.user))
    return data
  }

  async function logout() {
    try {
      await authApi.logout()
    } catch (error) {
      // 即使后端退出失败，也清除本地登录态
    }
    token.value = ''
    user.value = null
    localStorage.removeItem('lab_admin_token')
    localStorage.removeItem('lab_admin_user')
  }

  return { token, user, login, logout }
})
