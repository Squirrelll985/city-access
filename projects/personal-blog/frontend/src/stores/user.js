import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import * as authApi from '@/api/auth'
import {
  clearAuthStorage,
  getStoredUser,
  getToken,
  setStoredUser,
  setToken
} from '@/utils/storage'

export const useUserStore = defineStore('user', () => {
  const token = ref(getToken())
  const user = ref(getStoredUser())
  const loggingIn = ref(false)

  const isLoggedIn = computed(() => Boolean(token.value))
  const isAdmin = computed(() => Number(user.value?.role) === 2)
  const displayName = computed(
    () => user.value?.nickname || user.value?.username || '博主'
  )
  const avatarText = computed(() => String(displayName.value || '博').slice(0, 1))

  function persist() {
    setToken(token.value)
    setStoredUser(user.value)
  }

  function setAuth(payload = {}) {
    token.value = payload.token || ''
    user.value = payload.user || null
    persist()
  }

  function clearAuth() {
    token.value = ''
    user.value = null
    clearAuthStorage()
  }

  async function login(credentials) {
    loggingIn.value = true
    try {
      const data = await authApi.login(credentials)
      setAuth(data || {})
      return data
    } finally {
      loggingIn.value = false
    }
  }

  async function fetchMe() {
    if (!token.value) return null
    const data = await authApi.getMe()
    if (data) {
      user.value = data
      setStoredUser(data)
    }
    return data
  }

  async function logout() {
    try {
      if (token.value) {
        await authApi.logout()
      }
    } catch (error) {
      // 令牌可能已失效，忽略接口异常，继续清理本地登录态
    } finally {
      clearAuth()
    }
  }

  return {
    token,
    user,
    loggingIn,
    isLoggedIn,
    isAdmin,
    displayName,
    avatarText,
    login,
    logout,
    fetchMe,
    clearAuth,
    setAuth
  }
})
