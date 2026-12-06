import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/auth/Login.vue'),
    meta: { public: true },
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/auth/Register.vue'),
    meta: { public: true },
  },
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'Dashboard', component: () => import('@/views/dashboard/Dashboard.vue'), meta: { title: '工作台' } },
      { path: 'notices', name: 'Notices', component: () => import('@/views/notice/NoticeList.vue'), meta: { title: '公告中心' } },
      { path: 'notices/:id', name: 'NoticeDetail', component: () => import('@/views/notice/NoticeDetail.vue'), meta: { title: '公告详情' } },
      { path: 'forum', name: 'Forum', component: () => import('@/views/forum/PostList.vue'), meta: { title: '校园论坛' } },
      { path: 'forum/create', name: 'PostCreate', component: () => import('@/views/forum/PostEditor.vue'), meta: { title: '发布帖子' } },
      { path: 'forum/edit/:id', name: 'PostEdit', component: () => import('@/views/forum/PostEditor.vue'), meta: { title: '编辑帖子' } },
      { path: 'forum/:id', name: 'PostDetail', component: () => import('@/views/forum/PostDetail.vue'), meta: { title: '帖子详情' } },
      { path: 'forum/my', name: 'MyPosts', component: () => import('@/views/forum/MyPosts.vue'), meta: { title: '我的帖子' } },
      { path: 'suggestions', name: 'Suggestions', component: () => import('@/views/suggestion/SuggestionList.vue'), meta: { title: '建议反馈' } },
      { path: 'suggestions/create', name: 'SuggestionCreate', component: () => import('@/views/suggestion/SuggestionForm.vue'), meta: { title: '提交建议' } },
      { path: 'suggestions/:id', name: 'SuggestionDetail', component: () => import('@/views/suggestion/SuggestionDetail.vue'), meta: { title: '建议详情' } },
      { path: 'messages', name: 'Messages', component: () => import('@/views/message/MessageCenter.vue'), meta: { title: '私信消息' } },
      { path: 'profile', name: 'Profile', component: () => import('@/views/profile/Profile.vue'), meta: { title: '个人中心' } },
      { path: 'admin/users', name: 'UserManage', component: () => import('@/views/admin/UserManage.vue'), meta: { title: '用户管理', roles: ['ADMIN'] } },
      { path: 'admin/roles', name: 'RoleManage', component: () => import('@/views/admin/RoleManage.vue'), meta: { title: '角色权限', roles: ['ADMIN'] } },
      { path: 'admin/notices', name: 'NoticeManage', component: () => import('@/views/admin/NoticeManage.vue'), meta: { title: '公告管理', roles: ['ADMIN'] } },
      { path: 'admin/suggestions', name: 'SuggestionAudit', component: () => import('@/views/admin/SuggestionAudit.vue'), meta: { title: '建议审核', roles: ['ADMIN'] } },
      { path: 'admin/settings', name: 'SystemSettings', component: () => import('@/views/admin/SystemSettings.vue'), meta: { title: '系统设置', roles: ['ADMIN'] } },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to, _from, next) => {
  const token = localStorage.getItem('token')
  if (!to.meta.public && !token) {
    next('/login')
    return
  }
  if ((to.path === '/login' || to.path === '/register') && token) {
    next('/dashboard')
    return
  }
  const roles = to.meta.roles as string[] | undefined
  if (roles) {
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    if (!roles.includes(user.roleType)) {
      next('/dashboard')
      return
    }
  }
  next()
})

export default router
