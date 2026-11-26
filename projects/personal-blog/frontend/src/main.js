import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import 'element-plus/dist/index.css'

import App from './App.vue'
import router from './router'
import { useUserStore } from './stores/user'
import { setUnauthorizedHandler } from './api/request'
import './styles/main.css'
import './styles/article.css'

const app = createApp(App)

// 全局注册 Element Plus 图标，模板中可直接使用 <Search /> 等
for (const [name, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(name, component)
}

app.use(createPinia())
app.use(router)
app.use(ElementPlus, { locale: zhCn })

// 令牌失效：清理登录态并跳转到登录页，记录来源地址
setUnauthorizedHandler(async () => {
  const current = router.currentRoute.value
  if (current.name === 'Login') return
  await router.replace({
    path: '/login',
    query: current.fullPath && current.fullPath !== '/' ? { redirect: current.fullPath } : {}
  })
})

window.addEventListener('auth-expired', () => {
  useUserStore().clearAuth()
})

app.mount('#app')
