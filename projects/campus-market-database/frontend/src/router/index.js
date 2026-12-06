import { createRouter, createWebHashHistory } from 'vue-router'
import { useAuth } from '../auth.js'
import Login from '../views/Login.vue'
import MallShell from '../layouts/MallShell.vue'
import MallHome from '../views/mall/MallHome.vue'
import MallItems from '../views/mall/MallItems.vue'
import MallItemDetail from '../views/mall/MallItemDetail.vue'
import MallOrders from '../views/mall/MallOrders.vue'
import MallProfile from '../views/mall/MallProfile.vue'
import DataCenter from '../views/DataCenter.vue'
import MerchantShell from '../layouts/MerchantShell.vue'
import MerchantDash from '../views/merchant/MerchantDash.vue'
import MerchantItems from '../views/merchant/MerchantItems.vue'
import MerchantSales from '../views/merchant/MerchantSales.vue'
import AdminShell from '../layouts/AdminShell.vue'
import AdminDash from '../views/admin/AdminDash.vue'
import AdminUsers from '../views/admin/AdminUsers.vue'
import AdminItems from '../views/admin/AdminItems.vue'
import AdminOrders from '../views/admin/AdminOrders.vue'
import AdminBulletins from '../views/admin/AdminBulletins.vue'

const routes = [
  { path: '/login', component: Login },
  {
    path: '/mall',
    component: MallShell,
    children: [
      { path: '', name: 'mall-home', component: MallHome },
      { path: 'items', component: MallItems },
      { path: 'items/:itemId', name: 'item-detail', component: MallItemDetail },
      { path: 'orders', component: MallOrders, meta: { roles: ['USER', 'ADMIN'] } },
      { path: 'profile', component: MallProfile, meta: { roles: ['USER', 'ADMIN'] } },
      { path: 'data', component: DataCenter },
    ],
  },
  {
    path: '/merchant',
    component: MerchantShell,
    meta: { roles: ['MERCHANT', 'ADMIN'] },
    children: [
      { path: '', component: MerchantDash },
      { path: 'items', component: MerchantItems },
      { path: 'sales', component: MerchantSales },
    ],
  },
  {
    path: '/admin',
    component: AdminShell,
    meta: { roles: ['ADMIN'] },
    children: [
      { path: '', component: AdminDash },
      { path: 'users', component: AdminUsers },
      { path: 'items', component: AdminItems },
      { path: 'orders', component: AdminOrders },
      { path: 'bulletins', component: AdminBulletins },
    ],
  },
  { path: '/', redirect: '/mall' },
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
})

router.beforeEach((to, from, next) => {
  const { isLoggedIn, profile } = useAuth()
  if (to.path === '/login') {
    if (isLoggedIn.value) {
      const r = profile.value?.role
      if (r === 'ADMIN') return next('/admin')
      if (r === 'MERCHANT') return next('/merchant')
      return next('/mall')
    }
    return next()
  }
  const rule = to.matched.find((m) => m.meta?.roles)?.meta?.roles
  if (rule && rule.length) {
    if (!isLoggedIn.value) {
      return next({ path: '/login', query: { redirect: to.fullPath } })
    }
    const r = profile.value?.role
    if (!rule.includes(r)) {
      if (r === 'MERCHANT') return next('/merchant')
      if (r === 'ADMIN') return next('/admin')
      return next('/mall')
    }
  }
  next()
})

export default router
