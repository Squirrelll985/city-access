import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { authApi } from '../api'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('lab_h5_token') || '')
  const user = ref(JSON.parse(localStorage.getItem('lab_h5_user') || 'null'))
  const isLoggedIn = computed(() => Boolean(token.value))

  function persist(data) {
    token.value = data.token
    user.value = data.user
    localStorage.setItem('lab_h5_token', data.token)
    localStorage.setItem('lab_h5_user', JSON.stringify(data.user))
  }

  async function login(payload) {
    const data = await authApi.login(payload)
    persist(data)
    return data
  }

  async function register(payload) {
    const data = await authApi.register(payload)
    persist(data)
    return data
  }

  async function logout() {
    try {
      await authApi.logout()
    } catch (error) {
      // 忽略后端退出异常，确保本地登录态被清除
    }
    token.value = ''
    user.value = null
    localStorage.removeItem('lab_h5_token')
    localStorage.removeItem('lab_h5_user')
  }

  function updateUser(next) {
    user.value = { ...(user.value || {}), ...next }
    localStorage.setItem('lab_h5_user', JSON.stringify(user.value))
  }

  return { token, user, isLoggedIn, login, register, logout, updateUser }
})
