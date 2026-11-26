import { createApp } from 'vue'
import { createRouter, createWebHistory } from 'vue-router'
import App from './App.vue'
import Home from './views/Home.vue'
import Services from './views/Services.vue'
import Orders from './views/Orders.vue'
import Login from './views/Login.vue'
import AdminProviders from './views/AdminProviders.vue'
import AdminOrders from './views/AdminOrders.vue'
import { session } from './store'
import './styles.css'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', component: Home },
    { path: '/login', component: Login, meta: { guest: true } },
    { path: '/services', component: Services },
    { path: '/orders', component: Orders, meta: { auth: true } },
    { path: '/admin/providers', component: AdminProviders, meta: { auth: true, admin: true } },
    { path: '/admin/orders', component: AdminOrders, meta: { auth: true, admin: true } },
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
})

router.beforeEach((to) => {
  if (to.meta.auth && !session.token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.admin && (!session.user || session.user.role !== 'ADMIN')) {
    return { path: '/login', query: { redirect: to.fullPath, admin: '1' } }
  }
  if (to.meta.guest && session.token && !to.query.redirect) {
    return { path: '/' }
  }
  return true
})

createApp(App).use(router).mount('#app')
