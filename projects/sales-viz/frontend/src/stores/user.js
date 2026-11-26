import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('smv_token') || '')
  const user = ref(JSON.parse(localStorage.getItem('smv_user') || 'null'))

  const isLogin = computed(() => !!token.value)
  const isAdmin = computed(() => user.value && user.value.role === 'admin')

  function setLogin(data) {
    token.value = data.token
    user.value = data
    localStorage.setItem('smv_token', data.token)
    localStorage.setItem('smv_user', JSON.stringify(data))
  }

  function logout() {
    token.value = ''
    user.value = null
    localStorage.removeItem('smv_token')
    localStorage.removeItem('smv_user')
  }

  function updateUser(patch) {
    user.value = { ...(user.value || {}), ...patch }
    localStorage.setItem('smv_user', JSON.stringify(user.value))
  }

  return { token, user, isLogin, isAdmin, setLogin, logout, updateUser }
})
