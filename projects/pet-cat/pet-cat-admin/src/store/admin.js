import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

/**
 * 管理员登录状态：令牌与管理信息同步保存到 localStorage，
 * 刷新页面后仍可恢复登录态。
 */
function readAdmin() {
  try {
    return JSON.parse(localStorage.getItem('mq_admin') || 'null')
  } catch (e) {
    return null
  }
}

export const useAdminStore = defineStore('admin', () => {
  const token = ref(localStorage.getItem('mq_admin_token') || '')
  const admin = ref(readAdmin())

  const isLogin = computed(() => !!token.value)
  const adminName = computed(() => admin.value?.name || admin.value?.username || '管理员')
  const initial = computed(() => (adminName.value || '管').slice(0, 1))

  function setLogin(data) {
    token.value = data.token || ''
    admin.value = data.admin || null
    localStorage.setItem('mq_admin_token', token.value)
    localStorage.setItem('mq_admin', JSON.stringify(admin.value))
  }

  function setAdmin(info) {
    admin.value = info
    localStorage.setItem('mq_admin', JSON.stringify(info))
  }

  function logout() {
    token.value = ''
    admin.value = null
    localStorage.removeItem('mq_admin_token')
    localStorage.removeItem('mq_admin')
  }

  return { token, admin, isLogin, adminName, initial, setLogin, setAdmin, logout }
})
