import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/LoginView.vue'),
    meta: { title: '管理员登录' }
  },
  {
    path: '/',
    component: () => import('../layouts/AdminLayout.vue'),
    redirect: '/dashboard',
    meta: { requiresAuth: true },
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('../views/DashboardView.vue'),
        meta: { title: '工作台', requiresAuth: true }
      },
      {
        path: 'categories',
        name: 'categories',
        component: () => import('../views/CategoryView.vue'),
        meta: { title: '分类管理', requiresAuth: true }
      },
      {
        path: 'documents',
        name: 'documents',
        component: () => import('../views/DocumentView.vue'),
        meta: { title: '文档管理', requiresAuth: true }
      },
      {
        path: 'documents/new',
        name: 'document-new',
        component: () => import('../views/DocumentEditorView.vue'),
        meta: { title: '上传文档', requiresAuth: true }
      },
      {
        path: 'documents/:id/edit',
        name: 'document-edit',
        component: () => import('../views/DocumentEditorView.vue'),
        meta: { title: '编辑文档', requiresAuth: true }
      },
      {
        path: 'qa',
        name: 'qa',
        component: () => import('../views/QaRecordView.vue'),
        meta: { title: '问答记录', requiresAuth: true }
      },
      {
        path: 'users',
        name: 'users',
        component: () => import('../views/UserView.vue'),
        meta: { title: '用户管理', requiresAuth: true }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach((to) => {
  document.title = `${to.meta.title || '管理后台'} · 实验室安全知识库`
  const token = localStorage.getItem('lab_admin_token')
  if (to.meta.requiresAuth && !token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.path === '/login' && token) {
    return '/dashboard'
  }
  return true
})

export default router
