import { computed, reactive } from 'vue'

const savedUser = localStorage.getItem('gaokao_user')

export const userStore = reactive({
  token: localStorage.getItem('gaokao_token') || '',
  user: savedUser ? JSON.parse(savedUser) : null
})

export const token = computed(() => userStore.token)

export function setAuth(newToken, newUser) {
  userStore.token = newToken
  userStore.user = newUser
  localStorage.setItem('gaokao_token', newToken)
  localStorage.setItem('gaokao_user', JSON.stringify(newUser))
}

export function setUser(newUser) {
  userStore.user = newUser
  localStorage.setItem('gaokao_user', JSON.stringify(newUser))
}

export function clearAuth() {
  userStore.token = ''
  userStore.user = null
  localStorage.removeItem('gaokao_token')
  localStorage.removeItem('gaokao_user')
}

export const isAdmin = computed(() => userStore.user?.role === 'ADMIN')

export const roleText = computed(() => {
  const map = { ADMIN: '管理员', TEACHER: '教师', STUDENT: '考生', PARENT: '家长' }
  return map[userStore.user?.role] || '未知角色'
})
