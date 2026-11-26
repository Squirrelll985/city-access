import { defineStore } from 'pinia'
import { authApi } from '../api'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    user: JSON.parse(localStorage.getItem('user') || 'null')
  }),
  getters: {
    isLogin: (state) => !!state.token,
    isAdmin: (state) => !!state.user && state.user.role === 2,
    isMerchant: (state) => !!state.user && state.user.role >= 1,
    displayName: (state) => (state.user ? state.user.nickname || state.user.username : '')
  },
  actions: {
    setAuth(data) {
      this.token = data.token
      this.user = data.user
      localStorage.setItem('token', data.token)
      localStorage.setItem('user', JSON.stringify(data.user))
    },
    async login(form) {
      const data = await authApi.login(form)
      this.setAuth(data)
      return data
    },
    async register(form) {
      const data = await authApi.register(form)
      this.setAuth(data)
      return data
    },
    async refresh() {
      if (!this.token) return
      try {
        this.user = await authApi.me()
        localStorage.setItem('user', JSON.stringify(this.user))
      } catch (e) {
        this.logout()
      }
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('token')
      localStorage.removeItem('user')
    }
  }
})
