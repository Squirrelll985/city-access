import Vue from 'vue'
import VueRouter from 'vue-router'
import Layout from '../views/Layout.vue'

Vue.use(VueRouter)

const routes = [
  {
    path: '/login',
    component: () => import('../views/Login.vue'),
    meta: { guest: true }
  },
  {
    path: '/register',
    component: () => import('../views/Register.vue'),
    meta: { guest: true }
  },
  {
    path: '/',
    component: Layout,
    children: [
      { path: '', component: () => import('../views/Home.vue') },
      { path: 'item/:type/:id', component: () => import('../views/ItemDetail.vue') },
      { path: 'publish', component: () => import('../views/Publish.vue') },
      { path: 'claims', component: () => import('../views/Claims.vue') },
      { path: 'notices', component: () => import('../views/Notices.vue') },
      { path: 'notices/:id', component: () => import('../views/NoticeDetail.vue') },
      { path: 'profile', component: () => import('../views/Profile.vue') },
      {
        path: 'admin',
        component: () => import('../views/admin/AdminLayout.vue'),
        meta: { admin: true },
        redirect: '/admin/users',
        children: [
          { path: 'users', component: () => import('../views/admin/Users.vue') },
          { path: 'audit', component: () => import('../views/admin/Audit.vue') },
          { path: 'notices', component: () => import('../views/admin/Notices.vue') },
          { path: 'stats', component: () => import('../views/admin/Stats.vue') }
        ]
      }
    ]
  },
  { path: '*', redirect: '/' }
]

const router = new VueRouter({
  mode: 'hash',
  routes
})

export default router
