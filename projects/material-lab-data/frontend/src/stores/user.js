import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import http from '@/api/http'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const profile = ref(JSON.parse(localStorage.getItem('profile') || 'null'))

  const roles = computed(() => profile.value?.roles || [])

  function setAuth(t, p) {
    token.value = t
    profile.value = p
    localStorage.setItem('token', t)
    localStorage.setItem('profile', JSON.stringify(p))
  }

  function logout() {
    token.value = ''
    profile.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('profile')
  }

  async function login(username, password) {
    const data = await http.post('/auth/login', { username, password })
    setAuth(data.token, data.user)
    return data
  }

  async function fetchProfile() {
    const data = await http.get('/auth/me')
    profile.value = data
    localStorage.setItem('profile', JSON.stringify(data))
  }

  function hasRole(role) {
    return roles.value.includes(role)
  }

  return { token, profile, roles, login, logout, fetchProfile, hasRole, setAuth }
})
