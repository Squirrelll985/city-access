import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  { path: '/', name: 'home', component: () => import('../views/Home.vue'), meta: { title: '首页' } },
  { path: '/cats', name: 'cats', component: () => import('../views/CatList.vue'), meta: { title: '猫咪领养' } },
  { path: '/cats/:id', name: 'catDetail', component: () => import('../views/CatDetail.vue'), meta: { title: '猫咪详情' } },
  { path: '/shop', name: 'shop', component: () => import('../views/Shop.vue'), meta: { title: '宠物商城' } },
  { path: '/shop/:id', name: 'productDetail', component: () => import('../views/ProductDetail.vue'), meta: { title: '商品详情' } },
  { path: '/services', name: 'services', component: () => import('../views/Services.vue'), meta: { title: '服务预约' } },
  { path: '/community', name: 'community', component: () => import('../views/Community.vue'), meta: { title: '猫咪社区' } },
  { path: '/community/:id', name: 'postDetail', component: () => import('../views/PostDetail.vue'), meta: { title: '动态详情' } },
  { path: '/notices', name: 'notices', component: () => import('../views/Notices.vue'), meta: { title: '平台公告' } },
  { path: '/cart', name: 'cart', component: () => import('../views/Cart.vue'), meta: { title: '购物车', auth: true } },
  { path: '/checkout', name: 'checkout', component: () => import('../views/Checkout.vue'), meta: { title: '确认订单', auth: true } },
  { path: '/orders', name: 'orders', component: () => import('../views/Orders.vue'), meta: { title: '我的订单', auth: true } },
  { path: '/profile', name: 'profile', component: () => import('../views/Profile.vue'), meta: { title: '个人中心', auth: true } },
  { path: '/login', name: 'login', component: () => import('../views/Login.vue'), meta: { title: '登录' } },
  { path: '/register', name: 'register', component: () => import('../views/Register.vue'), meta: { title: '注册' } },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
  scrollBehavior(to, from, saved) {
    return saved || { top: 0 }
  }
})

router.beforeEach((to, from, next) => {
  document.title = (to.meta.title ? to.meta.title + ' · ' : '') + '喵趣宠物猫综合服务平台'
  if (to.meta.auth && !localStorage.getItem('mq_token')) {
    next({ path: '/login', query: { redirect: to.fullPath } })
    return
  }
  next()
})

export default router
