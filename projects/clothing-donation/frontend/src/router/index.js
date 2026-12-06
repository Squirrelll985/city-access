import { createRouter, createWebHistory } from 'vue-router';
import { useAuthStore } from '../stores/auth';

import Login from '../views/Login.vue';
import Register from '../views/Register.vue';
import Shell from '../views/Shell.vue';
import AdminShell from '../layouts/AdminShell.vue';

import UserHome from '../views/user/UserHome.vue';
import UserDonate from '../views/user/UserDonate.vue';
import UserMine from '../views/user/UserMine.vue';
import UserTrace from '../views/user/UserTrace.vue';
import UserProfile from '../views/user/UserProfile.vue';
import UserFeedback from '../views/user/UserFeedback.vue';

import RecipientHome from '../views/recipient/RecipientHome.vue';
import RecipientDemandForm from '../views/recipient/RecipientDemandForm.vue';
import RecipientStatus from '../views/recipient/RecipientStatus.vue';

import AdminDashboard from '../views/admin/AdminDashboard.vue';
import AdminProfile from '../views/admin/AdminProfile.vue';
import AdminSettings from '../views/admin/AdminSettings.vue';
import AdminUsers from '../views/admin/AdminUsers.vue';
import AdminRecipients from '../views/admin/AdminRecipients.vue';
import AdminSysSettings from '../views/admin/AdminSysSettings.vue';
import AdminClothingTypes from '../views/admin/AdminClothingTypes.vue';
import AdminPoints from '../views/admin/AdminPoints.vue';
import AdminDonations from '../views/admin/AdminDonations.vue';
import AdminDemands from '../views/admin/AdminDemands.vue';
import AdminMatch from '../views/admin/AdminMatch.vue';
import AdminDest from '../views/admin/AdminDest.vue';
import AdminNotices from '../views/admin/AdminNotices.vue';
import AdminFeedback from '../views/admin/AdminFeedback.vue';
import AdminRedeemItems from '../views/admin/AdminRedeemItems.vue';
import AdminRedeemRecords from '../views/admin/AdminRedeemRecords.vue';
import DonationCenter from '../views/DonationCenter.vue';

const routes = [
  { path: '/login', component: Login, meta: { guest: true } },
  { path: '/register', component: Register, meta: { guest: true } },
  {
    path: '/admin',
    component: AdminShell,
    meta: { requiresAuth: true, adminOnly: true },
    children: [
      { path: '', redirect: 'dashboard' },
      { path: 'dashboard', component: AdminDashboard, meta: { title: '首页' } },
      { path: 'profile', component: AdminProfile, meta: { title: '个人中心' } },
      { path: 'settings', component: AdminSettings, meta: { title: '个人设置' } },
      { path: 'users', component: AdminUsers, meta: { title: '用户管理' } },
      { path: 'recipients', component: AdminRecipients, meta: { title: '受赠方管理' } },
      { path: 'sys-settings', component: AdminSysSettings, meta: { title: '系统设置' } },
      { path: 'clothing-types', component: AdminClothingTypes, meta: { title: '衣物类型管理' } },
      { path: 'points', component: AdminPoints, meta: { title: '捐赠点位管理' } },
      { path: 'donations', component: AdminDonations, meta: { title: '捐赠记录管理' } },
      { path: 'dest', component: AdminDest, meta: { title: '衣物流转管理' } },
      { path: 'demands', component: AdminDemands, meta: { title: '需求管理' } },
      { path: 'match', component: AdminMatch, meta: { title: '供需匹配管理' } },
      { path: 'feedback', component: AdminFeedback, meta: { title: '捐赠反馈管理' } },
      { path: 'redeem-items', component: AdminRedeemItems, meta: { title: '积分礼品管理' } },
      { path: 'redeem-records', component: AdminRedeemRecords, meta: { title: '积分兑换记录' } },
      { path: 'notices', component: AdminNotices, meta: { title: '信息公示' } },
      { path: 'center', component: DonationCenter, meta: { title: '捐赠中心' } },
      { path: 'trace/:id', component: UserTrace, meta: { title: '捐赠追踪' } },
      {
        path: 'recipient-status/:id',
        component: RecipientStatus,
        meta: { title: '需求进度' },
      },
    ],
  },
  {
    path: '/',
    component: Shell,
    meta: { requiresAuth: true },
    children: [
      { path: '', redirect: '/app' },
      {
        path: 'app',
        component: UserHome,
        meta: { roles: ['USER', 'RECIPIENT'], title: '首页公示' },
      },
      {
        path: 'center',
        component: DonationCenter,
        meta: { roles: ['USER', 'RECIPIENT'], title: '捐赠中心' },
      },
      {
        path: 'user/donate',
        component: UserDonate,
        meta: { roles: ['USER'], title: '我要捐赠' },
      },
      {
        path: 'user/mine',
        component: UserMine,
        meta: { roles: ['USER'], title: '我的捐赠' },
      },
      {
        path: 'user/profile',
        component: UserProfile,
        meta: { roles: ['USER', 'RECIPIENT'], title: '个人中心' },
      },
      {
        path: 'feedback',
        component: UserFeedback,
        meta: { roles: ['USER', 'RECIPIENT'], title: '反馈管理' },
      },
      {
        path: 'user/trace/:id',
        component: UserTrace,
        meta: { roles: ['USER'], title: '捐赠追踪' },
      },
      {
        path: 'recipient/demand',
        component: RecipientDemandForm,
        meta: { roles: ['RECIPIENT'], title: '发布需求' },
      },
      {
        path: 'recipient/mine',
        component: RecipientHome,
        meta: { roles: ['RECIPIENT'], title: '我的需求' },
      },
      {
        path: 'recipient/status/:id',
        component: RecipientStatus,
        meta: { roles: ['RECIPIENT'], title: '需求进度' },
      },
    ],
  },
];

const router = createRouter({
  history: createWebHistory(),
  routes,
});

router.beforeEach((to, from, next) => {
  const auth = useAuthStore();
  if (to.meta.guest && auth.isLoggedIn) {
    if (auth.role === 'ADMIN') return next('/admin/dashboard');
    if (auth.role === 'RECIPIENT') return next('/recipient/mine');
    return next('/app');
  }
  if (to.meta.requiresAuth && !auth.isLoggedIn) {
    return next('/login');
  }
  if (to.meta.adminOnly && auth.role !== 'ADMIN') {
    return next('/app');
  }
  if (auth.role === 'ADMIN' && !to.path.startsWith('/admin') && !to.meta.guest) {
    return next('/admin/dashboard');
  }
  const roles = to.meta.roles;
  if (roles && !roles.includes(auth.role)) {
    if (auth.role === 'ADMIN') return next('/admin/dashboard');
    if (auth.role === 'RECIPIENT') return next('/recipient/mine');
    if (auth.role === 'USER') return next('/app');
    return next('/login');
  }
  next();
});

export default router;
