import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { getCartCount, getUserInfo } from '../api'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('mq_token') || '')
  const user = ref(JSON.parse(localStorage.getItem('mq_user') || 'null'))
  const cartCount = ref(0)

  const isLogin = computed(() => !!token.value)

  function setLogin(data) {
    token.value = data.token
    user.value = data.user
    localStorage.setItem('mq_token', data.token)
    localStorage.setItem('mq_user', JSON.stringify(data.user))
    refreshCart()
  }

  function setUser(u) {
    user.value = u
    localStorage.setItem('mq_user', JSON.stringify(u))
  }

  function logout() {
    token.value = ''
    user.value = null
    cartCount.value = 0
    localStorage.removeItem('mq_token')
    localStorage.removeItem('mq_user')
  }

  async function refreshCart() {
    if (!token.value) {
      cartCount.value = 0
      return
    }
    try {
      const res = await getCartCount()
      cartCount.value = res.data || 0
    } catch (e) {
      cartCount.value = 0
    }
  }

  async function loadProfile() {
    if (!token.value) return
    try {
      const res = await getUserInfo()
      setUser(res.data)
    } catch (e) {
      /* 令牌失效由拦截器统一处理 */
    }
  }

  return { token, user, cartCount, isLogin, setLogin, setUser, logout, refreshCart, loadProfile }
})
