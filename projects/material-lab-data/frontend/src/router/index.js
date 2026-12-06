import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes = [
  { path: '/login', name: 'login', component: () => import('@/views/Login.vue'), meta: { public: true } },
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    meta: { requiresAuth: true },
    children: [
      { path: '', redirect: '/dashboard' },
      { path: 'dashboard', name: 'dashboard', component: () => import('@/views/Dashboard.vue') },
      { path: 'profile', name: 'profile', component: () => import('@/views/Profile.vue') },
      // 实验人员
      { path: 'projects', name: 'projects', component: () => import('@/views/experimenter/ProjectList.vue'), meta: { roles: ['EXPERIMENTER'] } },
      { path: 'projects/edit', name: 'projectEdit', component: () => import('@/views/experimenter/ProjectEdit.vue'), meta: { roles: ['EXPERIMENTER'] } },
      { path: 'projects/:projectId/data', name: 'dataList', component: () => import('@/views/experimenter/DataList.vue'), meta: { roles: ['EXPERIMENTER'] } },
      { path: 'projects/:projectId/analysis', name: 'analysis', component: () => import('@/views/experimenter/Analysis.vue'), meta: { roles: ['EXPERIMENTER'] } },
      { path: 'reports', name: 'reports', component: () => import('@/views/experimenter/ReportList.vue'), meta: { roles: ['EXPERIMENTER'] } },
      { path: 'reports/:id', name: 'reportEdit', component: () => import('@/views/experimenter/ReportEdit.vue'), meta: { roles: ['EXPERIMENTER'] } },
      // 审核员
      { path: 'audit/projects', name: 'auditProjects', component: () => import('@/views/auditor/AuditProjects.vue'), meta: { roles: ['AUDITOR'] } },
      { path: 'audit/reports', name: 'auditReports', component: () => import('@/views/auditor/AuditReports.vue'), meta: { roles: ['AUDITOR'] } },
      { path: 'audit/stats', name: 'auditStats', component: () => import('@/views/auditor/AuditStats.vue'), meta: { roles: ['AUDITOR'] } },
      // 管理员
      { path: 'admin/dashboard', name: 'adminDashboard', component: () => import('@/views/admin/AdminDashboard.vue'), meta: { roles: ['ADMIN'] } },
      { path: 'admin/users', name: 'adminUsers', component: () => import('@/views/admin/UserManage.vue'), meta: { roles: ['ADMIN'] } },
      { path: 'admin/types', name: 'adminTypes', component: () => import('@/views/admin/ExperimentTypes.vue'), meta: { roles: ['ADMIN'] } },
      { path: 'admin/backup', name: 'adminBackup', component: () => import('@/views/admin/Backup.vue'), meta: { roles: ['ADMIN'] } },
      { path: 'admin/logs', name: 'adminLogs', component: () => import('@/views/admin/Logs.vue'), meta: { roles: ['ADMIN'] } }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const store = useUserStore()
  if (to.meta.public) {
    next()
    return
  }
  if (!store.token) {
    next('/login')
    return
  }
  if (to.meta.roles && to.meta.roles.length) {
    const ok = to.meta.roles.some((r) => store.hasRole(r))
    if (!ok) {
      next('/dashboard')
      return
    }
  }
  next()
})

export default router
