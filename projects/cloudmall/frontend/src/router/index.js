import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../stores/user'

const routes = [
  {
    path: '/',
    component: () => import('../layouts/MallLayout.vue'),
    children: [
      { path: '', name: 'home', component: () => import('../views/mall/Home.vue') },
      { path: 'product/:id', name: 'product', component: () => import('../views/mall/ProductDetail.vue') },
      { path: 'cart', name: 'cart', component: () => import('../views/mall/Cart.vue'), meta: { auth: true } },
      { path: 'orders', name: 'orders', component: () => import('../views/mall/Orders.vue'), meta: { auth: true } },
      { path: 'user', name: 'user', component: () => import('../views/mall/UserCenter.vue'), meta: { auth: true } },
      { path: 'coupons', name: 'coupons', component: () => import('../views/mall/Coupons.vue') },
      { path: 'login', name: 'login', component: () => import('../views/mall/Login.vue') }
    ]
  },
  { path: '/admin/login', name: 'adminLogin', component: () => import('../views/admin/Login.vue') },
  {
    path: '/admin',
    component: () => import('../layouts/AdminLayout.vue'),
    meta: { merchant: true },
    children: [
      { path: '', redirect: '/admin/dashboard' },
      { path: 'dashboard', name: 'dashboard', component: () => import('../views/admin/Dashboard.vue') },
      { path: 'products', name: 'adminProducts', component: () => import('../views/admin/Products.vue') },
      { path: 'categories', name: 'adminCategories', component: () => import('../views/admin/Categories.vue') },
      { path: 'orders', name: 'adminOrders', component: () => import('../views/admin/Orders.vue') },
      { path: 'users', name: 'adminUsers', component: () => import('../views/admin/Users.vue'), meta: { admin: true } },
      { path: 'marketing', name: 'adminMarketing', component: () => import('../views/admin/Marketing.vue') }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  const store = useUserStore()
  if (to.meta.merchant) {
    if (!store.token) {
      return { path: '/admin/login', query: { redirect: to.fullPath } }
    }
    if (!store.isMerchant) {
      ElMessage.error('当前账号没有后台访问权限')
      return { path: '/' }
    }
  }
  if (to.meta.admin && !store.isAdmin) {
    ElMessage.error('该功能仅管理员可用')
    return { path: '/admin/dashboard' }
  }
  if (to.meta.auth && !store.token) {
    ElMessage.warning('请先登录')
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  return true
})

export default router
