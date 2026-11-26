import { createRouter, createWebHistory } from 'vue-router'
import { isLoggedIn } from '../store/auth'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/LoginView.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/',
    component: () => import('../layout/AppLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('../views/DashboardView.vue'),
        meta: { title: '数据看板', icon: 'DataBoard' }
      },
      {
        path: 'students',
        name: 'students',
        component: () => import('../views/StudentsView.vue'),
        meta: { title: '学生管理', icon: 'User' }
      },
      {
        path: 'classes',
        name: 'classes',
        component: () => import('../views/ClassesView.vue'),
        meta: { title: '班级管理', icon: 'OfficeBuilding' }
      },
      {
        path: 'courses',
        name: 'courses',
        component: () => import('../views/CoursesView.vue'),
        meta: { title: '课程管理', icon: 'Reading' }
      },
      {
        path: 'scores',
        name: 'scores',
        component: () => import('../views/ScoresView.vue'),
        meta: { title: '成绩管理', icon: 'TrendCharts' }
      },
      {
        path: 'logs',
        name: 'logs',
        component: () => import('../views/LogsView.vue'),
        meta: { title: '操作日志', icon: 'Document' }
      },
      {
        path: 'profile',
        name: 'profile',
        component: () => import('../views/ProfileView.vue'),
        meta: { title: '个人中心', icon: 'Setting' }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  document.title = to.meta.title
    ? `${to.meta.title} · 高校教务综合管理系统`
    : '高校教务综合管理系统'
  if (!to.meta.public && !isLoggedIn()) {
    return { name: 'login', query: to.fullPath === '/' ? {} : { redirect: to.fullPath } }
  }
  if (to.name === 'login' && isLoggedIn()) {
    return { path: '/dashboard' }
  }
  return true
})

export default router
