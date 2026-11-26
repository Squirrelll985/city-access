import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('../views/Register.vue'),
    meta: { title: '注册' }
  },
  {
    path: '/',
    component: () => import('../layout/PortalLayout.vue'),
    children: [
      { path: '', name: 'Home', component: () => import('../views/portal/Home.vue'), meta: { title: '首页' } },
      {
        path: 'products',
        name: 'ProductList',
        component: () => import('../views/portal/ProductList.vue'),
        meta: { title: '全部商品' }
      },
      {
        path: 'product/:id',
        name: 'ProductDetail',
        component: () => import('../views/portal/ProductDetail.vue'),
        meta: { title: '商品详情' }
      },
      {
        path: 'cart',
        name: 'Cart',
        component: () => import('../views/portal/Cart.vue'),
        meta: { title: '购物车', auth: true }
      },
      {
        path: 'orders',
        name: 'OrderList',
        component: () => import('../views/portal/OrderList.vue'),
        meta: { title: '我的订单', auth: true }
      },
      {
        path: 'order/:id',
        name: 'OrderDetail',
        component: () => import('../views/portal/OrderDetail.vue'),
        meta: { title: '订单详情', auth: true }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('../views/portal/Profile.vue'),
        meta: { title: '个人中心', auth: true }
      },
      {
        path: 'notices',
        name: 'NoticeList',
        component: () => import('../views/portal/NoticeList.vue'),
        meta: { title: '公告' }
      }
    ]
  },
  {
    path: '/admin',
    component: () => import('../layout/AdminLayout.vue'),
    meta: { auth: true, admin: true },
    children: [
      { path: '', redirect: '/admin/dashboard' },
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('../views/admin/Dashboard.vue'),
        meta: { title: '数据看板', auth: true, admin: true }
      },
      {
        path: 'analysis',
        name: 'Analysis',
        component: () => import('../views/admin/Analysis.vue'),
        meta: { title: '销售分析', auth: true, admin: true }
      },
      {
        path: 'product',
        name: 'AdminProduct',
        component: () => import('../views/admin/Product.vue'),
        meta: { title: '商品管理', auth: true, admin: true }
      },
      {
        path: 'category',
        name: 'AdminCategory',
        component: () => import('../views/admin/Category.vue'),
        meta: { title: '分类管理', auth: true, admin: true }
      },
      {
        path: 'order',
        name: 'AdminOrder',
        component: () => import('../views/admin/Order.vue'),
        meta: { title: '订单管理', auth: true, admin: true }
      },
      {
        path: 'member',
        name: 'AdminMember',
        component: () => import('../views/admin/Member.vue'),
        meta: { title: '会员管理', auth: true, admin: true }
      },
      {
        path: 'notice',
        name: 'AdminNotice',
        component: () => import('../views/admin/Notice.vue'),
        meta: { title: '公告管理', auth: true, admin: true }
      },
      {
        path: 'stock',
        name: 'StockLog',
        component: () => import('../views/admin/StockLog.vue'),
        meta: { title: '库存流水', auth: true, admin: true }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to, from, next) => {
  document.title = (to.meta.title ? to.meta.title + ' · ' : '') + '惠邻生活 · 商超销售数据可视化管理系统'
  const token = localStorage.getItem('smv_token')
  const user = JSON.parse(localStorage.getItem('smv_user') || 'null')

  if (to.meta.auth && !token) {
    next({ path: '/login', query: { redirect: to.fullPath } })
    return
  }
  if (to.meta.admin && (!user || user.role !== 'admin')) {
    next('/')
    return
  }
  next()
})

export default router
