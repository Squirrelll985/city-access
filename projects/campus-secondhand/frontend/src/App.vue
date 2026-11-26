<template>
  <router-view v-if="$route.path === '/login'" />
  <div v-else class="app-shell">
    <aside class="sidebar">
      <div class="brand"><span class="brand-mark">拾</span><div><strong>校园拾光</strong><small>Campus market</small></div></div>
      <div class="side-caption">工作台</div>
      <nav>
        <RouterLink to="/"><el-icon><DataBoard /></el-icon><span>数据总览</span></RouterLink>
        <RouterLink to="/products"><el-icon><Goods /></el-icon><span>闲置集市</span><span class="nav-dot"></span></RouterLink>
        <RouterLink to="/orders"><el-icon><Tickets /></el-icon><span>我的订单</span></RouterLink>
      </nav>
      <template v-if="user?.role==='ADMIN'"><div class="side-caption management-caption">管理中心</div><nav><RouterLink to="/users"><el-icon><UserFilled /></el-icon><span>用户管理</span></RouterLink><RouterLink to="/logs"><el-icon><Document /></el-icon><span>操作日志</span></RouterLink></nav></template>
      <div class="sidebar-bottom"><div class="help-card"><div class="help-orb">✦</div><strong>让闲置重新发光</strong><p>每一次交易，都是<br/>校园生活的另一种延续。</p><el-button text>了解集市守则 <el-icon><ArrowRight /></el-icon></el-button></div><div class="sidebar-foot">© 2026 CAMPUS MOMENT</div></div>
    </aside>
    <main class="main-area">
      <header class="topbar"><div class="crumb"><span>校园拾光</span><span class="crumb-slash">/</span><b>{{ title }}</b></div><div class="top-actions"><button class="icon-button" aria-label="帮助"><el-icon><QuestionFilled /></el-icon></button><button class="icon-button notification" aria-label="通知"><el-icon><Bell /></el-icon><i></i></button><div class="top-divider"></div><el-dropdown trigger="click"><div class="user-chip"><el-avatar :size="34" :src="avatarUrl">{{ user?.name?.slice(0,1) || '林' }}</el-avatar><div class="user-meta"><b>{{ user?.name || '同学' }}</b><small>{{ user?.role==='ADMIN'?'平台管理员':'校园用户' }}</small></div><el-icon class="chevron"><ArrowDown /></el-icon></div><template #dropdown><el-dropdown-menu><el-dropdown-item @click="$router.push('/profile')">个人资料</el-dropdown-item><el-dropdown-item divided @click="logout">退出登录</el-dropdown-item></el-dropdown-menu></template></el-dropdown></div></header>
      <section class="page-content"><router-view /></section>
    </main>
  </div>
</template>
<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { DataBoard, Goods, Tickets, UserFilled, Document, ArrowRight, Bell, QuestionFilled, ArrowDown } from '@element-plus/icons-vue'
const route=useRoute(),router=useRouter()
const user=computed(()=>JSON.parse(localStorage.getItem('campus_user')||'{}'))
const avatarUrl=computed(()=>user.value.avatar?user.value.avatar.startsWith('http')?user.value.avatar:user.value.avatar:'')
const title=computed(()=>({'/':'数据总览','/products':'闲置集市','/orders':'我的订单','/profile':'个人资料','/users':'用户管理','/logs':'操作日志'}[route.path]||'校园拾光'))
function logout(){localStorage.removeItem('campus_token');localStorage.removeItem('campus_user');router.push('/login')}
</script>
