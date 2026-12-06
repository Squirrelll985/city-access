import { ref, computed } from 'vue'

const TOKEN_KEY = 'ct_token'
const PROFILE_KEY = 'ct_profile'

const token = ref(localStorage.getItem(TOKEN_KEY) || '')
const profile = ref(JSON.parse(localStorage.getItem(PROFILE_KEY) || 'null'))

export function useAuth() {
  const isLoggedIn = computed(() => !!token.value)
  const role = computed(() => profile.value?.role || '')

  function setSession(t, p) {
    token.value = t
    profile.value = p
    localStorage.setItem(TOKEN_KEY, t)
    localStorage.setItem(PROFILE_KEY, JSON.stringify(p))
  }

  function clearSession() {
    token.value = ''
    profile.value = null
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(PROFILE_KEY)
  }

  function hasAnyRole(...roles) {
    const r = role.value
    if (!r) return false
    return roles.includes(r)
  }

  return { token, profile, isLoggedIn, role, setSession, clearSession, hasAnyRole }
}
