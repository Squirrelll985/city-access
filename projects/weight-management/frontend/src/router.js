import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/login', component: () => import('./views/Login.vue'), meta: { guest: true } },
  { path: '/', component: () => import('./views/Layout.vue'), children: [
    { path: '', redirect: '/dashboard' },
    { path: 'dashboard', component: () => import('./views/Dashboard.vue') },
    { path: 'weights', component: () => import('./views/Weights.vue') },
    { path: 'diet', component: () => import('./views/Diet.vue') },
    { path: 'exercise', component: () => import('./views/Exercise.vue') },
    { path: 'plans', component: () => import('./views/Plans.vue') },
    { path: 'reports', component: () => import('./views/Reports.vue') },
    { path: 'profile', component: () => import('./views/Profile.vue') },
    { path: 'users', component: () => import('./views/Users.vue'), meta: { adminOnly: true } },
    { path: 'logs', component: () => import('./views/Logs.vue'), meta: { adminOnly: true } },
  ] },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' },
]
const router = createRouter({ history: createWebHistory(), routes })
router.beforeEach(to => {
  const token = localStorage.getItem('campus_token')
  if (!token && !to.matched.some(route => route.meta.guest)) return '/login'
  if (token && to.matched.some(route => route.meta.guest)) return '/dashboard'
  if (to.matched.some(route => route.meta.adminOnly)) {
    try { if (JSON.parse(localStorage.getItem('campus_user') || '{}').role !== 'ADMIN') return '/dashboard' }
    catch { return '/login' }
  }
})
export default router
