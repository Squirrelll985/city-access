import { ref } from 'vue'

const KEY = 'gaokao_theme'

export const theme = ref(localStorage.getItem(KEY) || 'light')

export function applyTheme(value) {
  theme.value = value === 'dark' ? 'dark' : 'light'
  localStorage.setItem(KEY, theme.value)
  const root = document.documentElement
  root.setAttribute('data-theme', theme.value)
  root.classList.toggle('dark', theme.value === 'dark')
}

export function toggleTheme() {
  applyTheme(theme.value === 'dark' ? 'light' : 'dark')
}

export function initTheme() {
  applyTheme(theme.value)
}
