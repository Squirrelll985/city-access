import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { User, MenuItem } from '@/types'
import { login as loginApi, getProfile } from '@/api/auth'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('token') || '')
  const user = ref<User | null>(null)
  const menus = ref<MenuItem[]>([])

  const isLoggedIn = computed(() => !!token.value)
  const isAdmin = computed(() => user.value?.roleType === 'ADMIN')
  const isTeacher = computed(() => user.value?.roleType === 'TEACHER')

  function setAuth(t: string, u: User, m: MenuItem[]) {
    token.value = t
    user.value = u
    menus.value = m
    localStorage.setItem('token', t)
    localStorage.setItem('user', JSON.stringify(u))
    localStorage.setItem('menus', JSON.stringify(m))
  }

  function loadFromStorage() {
    const u = localStorage.getItem('user')
    const m = localStorage.getItem('menus')
    if (u) user.value = JSON.parse(u)
    if (m) menus.value = JSON.parse(m)
  }

  async function login(username: string, password: string) {
    const res = await loginApi({ username, password })
    setAuth(res.data.token, res.data.user, res.data.menus)
    return res.data
  }

  async function fetchProfile() {
    const res = await getProfile()
    user.value = res.data
    localStorage.setItem('user', JSON.stringify(res.data))
    return res.data
  }

  function logout() {
    token.value = ''
    user.value = null
    menus.value = []
    localStorage.removeItem('token')
    localStorage.removeItem('user')
    localStorage.removeItem('menus')
  }

  loadFromStorage()

  return { token, user, menus, isLoggedIn, isAdmin, isTeacher, login, fetchProfile, logout, setAuth }
})
