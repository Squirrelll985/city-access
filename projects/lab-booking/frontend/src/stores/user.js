import { defineStore } from 'pinia'
import { login as loginApi, getProfile, getMenus, updateProfile as updateProfileApi } from '@/api/auth'

const TOKEN_KEY = 'token'
const USER_KEY = 'lab_user'
const MENU_KEY = 'lab_menus'

function readJSON(key, fallback) {
  try {
    const raw = localStorage.getItem(key)
    return raw ? JSON.parse(raw) : fallback
  } catch (e) {
    return fallback
  }
}

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    user: readJSON(USER_KEY, null),
    menus: readJSON(MENU_KEY, [])
  }),

  getters: {
    isLogin: (state) => !!state.token,
    role: (state) => state.user?.role || '',
    isAdmin: (state) => state.user?.role === 'ADMIN',
    displayName: (state) => state.user?.realName || state.user?.username || '用户',
    avatar: (state) => state.user?.avatar || '',
    creditScore: (state) => state.user?.creditScore ?? 100
  },

  actions: {
    setToken(token) {
      this.token = token || ''
      if (token) {
        localStorage.setItem(TOKEN_KEY, token)
      } else {
        localStorage.removeItem(TOKEN_KEY)
      }
    },

    setUser(user) {
      this.user = user || null
      if (user) {
        localStorage.setItem(USER_KEY, JSON.stringify(user))
      } else {
        localStorage.removeItem(USER_KEY)
      }
    },

    setMenus(menus) {
      this.menus = Array.isArray(menus) ? menus : []
      localStorage.setItem(MENU_KEY, JSON.stringify(this.menus))
    },

    async login(payload) {
      const data = await loginApi(payload)
      if (!data || !data.token) {
        throw new Error('登录返回数据异常')
      }
      this.setToken(data.token)
      if (data.user) this.setUser(data.user)
      return data
    },

    async fetchProfile() {
      const data = await getProfile()
      if (data) this.setUser(data)
      return data
    },

    async fetchMenus() {
      const data = await getMenus()
      this.setMenus(data || [])
      return this.menus
    },

    async updateProfile(payload) {
      const data = await updateProfileApi(payload)
      if (data) this.setUser(data)
      return data
    },

    resetState() {
      this.token = ''
      this.user = null
      this.menus = []
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
      localStorage.removeItem(MENU_KEY)
    },

    logout() {
      this.resetState()
    }
  }
})
