// 简单的响应式视口判断，供表格分页等场景共用
import { ref } from 'vue'

export const isMobile = ref(typeof window !== 'undefined' ? window.innerWidth <= 768 : false)

export const isTablet = ref(typeof window !== 'undefined' ? window.innerWidth <= 1200 : false)

if (typeof window !== 'undefined') {
  window.addEventListener('resize', () => {
    isMobile.value = window.innerWidth <= 768
    isTablet.value = window.innerWidth <= 1200
  })
}
