import { createRouter, createWebHistory } from 'vue-router'
import Login from './views/Login.vue'
import Dashboard from './views/Dashboard.vue'
import Products from './views/Products.vue'
import Orders from './views/Orders.vue'
import Profile from './views/Profile.vue'
import Users from './views/Users.vue'
import Logs from './views/Logs.vue'
const routes = [{path:'/login',component:Login,meta:{public:true}},{path:'/',component:Dashboard},{path:'/products',component:Products},{path:'/orders',component:Orders},{path:'/profile',component:Profile},{path:'/users',component:Users,meta:{admin:true}},{path:'/logs',component:Logs,meta:{admin:true}}]
const router=createRouter({history:createWebHistory(),routes})
router.beforeEach(to=>{const token=localStorage.getItem('campus_token');if(!to.meta.public&&!token)return '/login';if(to.meta.admin&&JSON.parse(localStorage.getItem('campus_user')||'{}').role!=='ADMIN')return '/';if(to.path==='/login'&&token)return '/';})
export default router
