import Vue from 'vue'
import ElementUI from 'element-ui'
import 'element-ui/lib/theme-chalk/index.css'
import App from './App.vue'
import router from './router'
import './assets/style.css'

Vue.use(ElementUI, { size: 'small' })
Vue.config.productionTip = false

// 全局登录校验
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  if (to.meta && to.meta.guest) {
    next()
    return
  }
  if (!token) {
    next('/login')
    return
  }
  // 后台管理需要管理员角色
  if (to.meta && to.meta.admin) {
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    if (user.role !== 'ADMIN') {
      next('/')
      return
    }
  }
  next()
})

new Vue({
  router,
  render: h => h(App)
}).$mount('#app')
