<template>
  <router-view />
</template>

<script setup lang="ts">
import { watch } from 'vue'
import { useThemeStore } from '@/stores/theme'

const themeStore = useThemeStore()
watch(
  () => themeStore.isDark,
  (dark) => {
    document.documentElement.classList.toggle('dark', dark)
  },
  { immediate: true }
)
</script>
