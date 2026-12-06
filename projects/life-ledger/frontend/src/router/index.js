import Vue from 'vue'
import Router from 'vue-router'
import Login from '../views/Login.vue'
import Dashboard from '../views/Dashboard.vue'
import Transactions from '../views/Transactions.vue'
import Categories from '../views/Categories.vue'
import Budgets from '../views/Budgets.vue'
import Analysis from '../views/Analysis.vue'
import Assistant from '../views/Assistant.vue'
import Profile from '../views/Profile.vue'

Vue.use(Router)

const router = new Router({
  routes: [
    { path: '/login', component: Login },
    { path: '/', redirect: '/dashboard' },
    { path: '/dashboard', component: Dashboard },
    { path: '/transactions', component: Transactions },
    { path: '/categories', component: Categories },
    { path: '/budgets', component: Budgets },
    { path: '/analysis', component: Analysis },
    { path: '/assistant', component: Assistant },
    { path: '/profile', component: Profile }
  ]
})

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  if (to.path !== '/login' && !token) next('/login')
  else next()
})

export default router
