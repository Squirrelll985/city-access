import { createRouter, createWebHashHistory } from 'vue-router'
import AdminLayout from '../layout/AdminLayout.vue'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/Login.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/',
    component: AdminLayout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('../views/Dashboard.vue'),
        meta: { title: '数据看板' }
      },
      {
        path: 'cats',
        name: 'cats',
        component: () => import('../views/CatManage.vue'),
        meta: { title: '猫咪档案' }
      },
      {
        path: 'adoptions',
        name: 'adoptions',
        component: () => import('../views/AdoptionManage.vue'),
        meta: { title: '领养审核' }
      },
      {
        path: 'products',
        name: 'products',
        component: () => import('../views/ProductManage.vue'),
        meta: { title: '商品管理' }
      },
      {
        path: 'orders',
        name: 'orders',
        component: () => import('../views/OrderManage.vue'),
        meta: { title: '订单管理' }
      },
      {
        path: 'services',
        name: 'services',
        component: () => import('../views/ServiceManage.vue'),
        meta: { title: '服务与预约' }
      },
      {
        path: 'community',
        name: 'community',
        component: () => import('../views/CommunityManage.vue'),
        meta: { title: '社区管理' }
      },
      {
        path: 'users',
        name: 'users',
        component: () => import('../views/UserManage.vue'),
        meta: { title: '用户管理' }
      },
      {
        path: 'content',
        name: 'content',
        component: () => import('../views/ContentManage.vue'),
        meta: { title: '内容维护' }
      },
      {
        path: 'profile',
        name: 'profile',
        component: () => import('../views/Profile.vue'),
        meta: { title: '账号设置' }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
  scrollBehavior(to, from, saved) {
    return saved || { top: 0 }
  }
})

router.beforeEach((to, from, next) => {
  document.title = (to.meta.title ? to.meta.title + ' · ' : '') + '喵趣管理后台'
  const token = localStorage.getItem('mq_admin_token')
  if (!to.meta.public && !token) {
    next({ path: '/login', query: { redirect: to.fullPath } })
    return
  }
  if (to.path === '/login' && token) {
    next({ path: '/dashboard' })
    return
  }
  next()
})

export default router
