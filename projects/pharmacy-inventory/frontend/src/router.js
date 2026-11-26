import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/login', component: () => import('./views/Login.vue'), meta: { guest: true } },
  {
    path: '/', component: () => import('./views/Layout.vue'), children: [
      { path: '', redirect: '/dashboard' },
      { path: 'dashboard', component: () => import('./views/Dashboard.vue') },
      { path: 'medicines', component: () => import('./views/Medicines.vue') },
      { path: 'suppliers', component: () => import('./views/Suppliers.vue') },
      { path: 'inbounds', component: () => import('./views/Inbounds.vue') },
      { path: 'files', component: () => import('./views/Files.vue') },
      { path: 'logs', component: () => import('./views/Logs.vue') },
      { path: 'profile', component: () => import('./views/Profile.vue') },
      { path: 'users', component: () => import('./views/Users.vue'), meta: { adminOnly: true } },
    ],
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' },
]

const router = createRouter({ history: createWebHistory(), routes })
router.beforeEach(to => {
  const token = localStorage.getItem('campus_token')
  if (!token && !to.matched.some(route => route.meta.guest)) return '/login'
  if (token && to.matched.some(route => route.meta.guest)) return '/dashboard'
  if (to.matched.some(route => route.meta.adminOnly)) {
    try {
      const user = JSON.parse(localStorage.getItem('campus_user') || '{}')
      if (user.role !== 'ADMIN') return '/dashboard'
    } catch { return '/login' }
  }
})

export default router
