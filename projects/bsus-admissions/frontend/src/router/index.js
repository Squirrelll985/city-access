import { createRouter, createWebHistory } from 'vue-router'
import { isAdmin, userStore } from '../store/user'

const routes = [
  {
    path: '/',
    component: () => import('../layout/MainLayout.vue'),
    children: [
      {
        path: '',
        name: 'home',
        component: () => import('../views/Home.vue'),
        meta: { title: '首页', plain: true, public: true, icon: 'HomeFilled' }
      },
      {
        path: 'college',
        name: 'college',
        component: () => import('../views/UniversityManage.vue'),
        meta: { title: '院校查询', icon: 'School', group: '信息查询', public: true }
      },
      {
        path: 'college/:id',
        name: 'collegeDetail',
        component: () => import('../views/UniversityDetail.vue'),
        meta: { title: '院校详情', hidden: true, public: true }
      },
      {
        path: 'policy',
        name: 'policy',
        component: () => import('../views/PolicyList.vue'),
        meta: { title: '报考政策', icon: 'Document', group: '信息查询', public: true }
      },
      {
        path: 'policy/rank',
        name: 'rank',
        component: () => import('../views/RankQuery.vue'),
        meta: { title: '一分一档', icon: 'DataAnalysis', group: '信息查询', public: true }
      },
      {
        path: 'ai',
        name: 'ai',
        component: () => import('../views/AiChat.vue'),
        meta: { title: 'AI 小志', icon: 'ChatDotRound', group: '信息查询', public: true }
      },
      {
        path: 'volunteer',
        name: 'volunteer',
        component: () => import('../views/VolunteerPlan.vue'),
        meta: { title: '个性化志愿填报', icon: 'MagicStick', group: '志愿填报' }
      },
      {
        path: 'assessment',
        name: 'assessment',
        component: () => import('../views/Assessment.vue'),
        meta: { title: '考生个性分析', icon: 'Compass', group: '信息查询' }
      },
      {
        path: 'role/student',
        name: 'roleStudent',
        component: () => import('../views/RolePage.vue'),
        meta: { title: '考生中心', role: 'student', hidden: true }
      },
      {
        path: 'role/parent',
        name: 'roleParent',
        component: () => import('../views/RolePage.vue'),
        meta: { title: '家长中心', role: 'parent', hidden: true }
      },
      {
        path: 'role/teacher',
        name: 'roleTeacher',
        component: () => import('../views/RolePage.vue'),
        meta: { title: '教师中心', role: 'teacher', hidden: true }
      },
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('../views/Dashboard.vue'),
        meta: { title: '数据概览', icon: 'DataBoard', group: '系统管理' }
      },
      // ---------------- 管理员 ----------------
      {
        path: 'admin/college',
        name: 'collegeManage',
        component: () => import('../views/UniversityManage.vue'),
        meta: { title: '院校管理', icon: 'Management', group: '数据维护', admin: true }
      },
      {
        path: 'admin/major',
        name: 'major',
        component: () => import('../views/MajorManage.vue'),
        meta: { title: '专业管理', icon: 'Reading', group: '数据维护', admin: true }
      },
      {
        path: 'admin/score',
        name: 'scoreManage',
        component: () => import('../views/ScoreManage.vue'),
        meta: { title: '分数线管理', icon: 'TrendCharts', group: '数据维护', admin: true }
      },
      {
        path: 'admin/dorm',
        name: 'dormManage',
        component: () => import('../views/DormManage.vue'),
        meta: { title: '宿舍管理', icon: 'House', group: '数据维护', admin: true }
      },
      {
        path: 'admin/policy',
        name: 'policyManage',
        component: () => import('../views/PolicyList.vue'),
        meta: { title: '政策管理', icon: 'EditPen', group: '内容维护', admin: true }
      },
      {
        path: 'admin/news',
        name: 'newsManage',
        component: () => import('../views/ArticleManage.vue'),
        meta: { title: '资讯管理', icon: 'Notebook', group: '内容维护', admin: true }
      },
      {
        path: 'admin/banner',
        name: 'bannerManage',
        component: () => import('../views/BannerManage.vue'),
        meta: { title: '轮播 / 主题', icon: 'Picture', group: '内容维护', admin: true }
      },
      {
        path: 'admin/file',
        name: 'fileManage',
        component: () => import('../views/FileManage.vue'),
        meta: { title: '文件管理', icon: 'Folder', group: '内容维护', admin: true }
      },
      {
        path: 'admin/user',
        name: 'user',
        component: () => import('../views/UserManage.vue'),
        meta: { title: '用户管理', icon: 'User', group: '系统管理', admin: true }
      },
      {
        path: 'admin/monitor',
        name: 'monitor',
        component: () => import('../views/Monitor.vue'),
        meta: { title: '系统监控', icon: 'DataLine', group: '系统管理', admin: true }
      },
      {
        path: 'profile',
        name: 'profile',
        component: () => import('../views/Profile.vue'),
        meta: { title: '个人中心', icon: 'Setting', group: '系统管理' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'notFound',
    component: () => import('../views/NotFound.vue'),
    meta: { public: true, plain: true }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  document.title = `${to.meta.title || '高考志愿填报系统'} - BSUS 志愿填报`
  const publicPage = to.matched.some((r) => r.meta.public)
  if (!publicPage && !userStore.token) {
    return { path: '/', query: { redirect: to.fullPath, login: '1' } }
  }
  if (to.meta.admin && !isAdmin.value) {
    return { path: '/dashboard' }
  }
  return true
})

export default router
