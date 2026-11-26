import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const Layout = () => import('@/layout/index.vue')

// 静态路由：无需登录可访问 / 固定页面
const staticRoutes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/register/index.vue'),
    meta: { title: '注册', public: true }
  },
  {
    path: '/403',
    name: 'Forbidden',
    component: () => import('@/views/error/403.vue'),
    meta: { title: '无权限', public: true }
  },
  {
    path: '/',
    name: 'Layout',
    component: Layout,
    redirect: '/dashboard',
    children: [
      {
        path: '/profile',
        name: 'Profile',
        component: () => import('@/views/profile/index.vue'),
        meta: { title: '个人中心', icon: 'User' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/error/404.vue'),
    meta: { title: '页面不存在' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes: staticRoutes,
  scrollBehavior: () => ({ left: 0, top: 0 })
})

// 后端菜单 path -> 本地视图组件
const componentMap = {
  '/dashboard': 'dashboard/index.vue',
  '/devices': 'device/list.vue',
  '/my-reservations': 'reservation/my.vue',
  '/consumables': 'consumable/list.vue',
  '/notices': 'notice/index.vue',
  '/admin/devices': 'admin/device.vue',
  '/admin/categories': 'admin/category.vue',
  '/admin/reservations': 'admin/reservation.vue',
  '/admin/consumables': 'admin/consumable.vue',
  '/admin/records': 'admin/record.vue',
  '/admin/users': 'admin/user.vue',
  '/admin/stats': 'admin/stats.vue'
}

const viewModules = import.meta.glob('../views/**/*.vue')

const dynamicRouteNames = []
let dynamicRoutesReady = false

function flattenMenus(menus, result = []) {
  ;(menus || []).forEach((menu) => {
    if (!menu) return
    if (menu.path) result.push(menu)
    if (Array.isArray(menu.children) && menu.children.length) {
      flattenMenus(menu.children, result)
    }
  })
  return result
}

function normalizePath(path) {
  if (!path) return ''
  return path.startsWith('/') ? path : `/${path}`
}

/** 登录后按后端菜单注册动态路由 */
export function registerDynamicRoutes(menus) {
  const list = flattenMenus(menus)
  // 兜底：即使后端菜单为空也保证首页可访问
  if (!list.some((menu) => normalizePath(menu.path) === '/dashboard')) {
    list.unshift({ path: '/dashboard', name: 'Dashboard', title: '首页', icon: 'HomeFilled' })
  }
  list.forEach((menu) => {
    const path = normalizePath(menu.path)
    const target = componentMap[path]
    if (!target || !viewModules[`../views/${target}`]) {
      // 未匹配到本地视图时跳过，避免整站崩溃
      console.warn('[router] 菜单未匹配到视图组件:', path)
      return
    }
    const name = menu.name || path.replace(/^\//, '').replace(/\//g, '-')
    if (router.hasRoute(name)) return
    router.addRoute('Layout', {
      path,
      name,
      component: viewModules[`../views/${target}`],
      meta: { title: menu.title || menu.name || '', icon: menu.icon || '', fromMenu: true }
    })
    dynamicRouteNames.push(name)
  })
  dynamicRoutesReady = true
}

/** 退出登录 / 401 时移除动态路由，避免角色切换后残留 */
export function resetRouter() {
  dynamicRouteNames.forEach((name) => {
    if (router.hasRoute(name)) router.removeRoute(name)
  })
  dynamicRouteNames.length = 0
  dynamicRoutesReady = false
}

// 权限守卫
router.beforeEach(async (to) => {
  const userStore = useUserStore()

  // 兼容手动清空 localStorage 但页面未刷新的场景，避免带着旧登录态跳转
  if (userStore.token && !localStorage.getItem('token')) {
    userStore.resetState()
    resetRouter()
  }

  // 白名单页面
  if (!userStore.token) {
    if (to.meta.public) return true
    return { path: '/login', query: to.fullPath === '/' ? {} : { redirect: to.fullPath } }
  }

  if (to.path === '/login' || to.path === '/register') {
    return { path: '/dashboard' }
  }

  // 刷新页面：使用本地缓存的菜单恢复动态路由
  if (!dynamicRoutesReady) {
    try {
      if (!userStore.menus || userStore.menus.length === 0) {
        await userStore.fetchMenus()
      }
      registerDynamicRoutes(userStore.menus)
      if (!userStore.user) {
        await userStore.fetchProfile()
      }
      return { path: to.path, query: to.query, hash: to.hash, replace: true }
    } catch (e) {
      userStore.resetState()
      resetRouter()
      return { path: '/login' }
    }
  }

  // 学生禁止访问管理员页面
  if (to.path.startsWith('/admin') && userStore.role !== 'ADMIN') {
    ElMessage.warning('该页面仅管理员可访问')
    return { path: '/403' }
  }

  if (to.meta.title) {
    document.title = `${to.meta.title} · 智约`
  }
  return true
})

router.afterEach((to) => {
  document.title = to.meta?.title ? `${to.meta.title} · 智约实验室预约平台` : '智约 · 实验室设备预约平台'
})

export default router
