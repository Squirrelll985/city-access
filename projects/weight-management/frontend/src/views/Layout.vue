<template>
  <div class="app-shell">
    <aside class="sidebar">
      <div class="brand"><div class="brand-mark">✿</div><div><b>轻盈计划</b><small>HEALTH JOURNAL</small></div></div>
      <div class="nav-cap">我的健康</div>
      <nav class="nav-list">
        <RouterLink to="/dashboard"><el-icon><DataLine /></el-icon><span>健康总览</span></RouterLink>
        <RouterLink to="/weights"><el-icon><TrendCharts /></el-icon><span>体重记录</span></RouterLink>
        <RouterLink to="/diet"><el-icon><KnifeFork /></el-icon><span>饮食日记</span></RouterLink>
        <RouterLink to="/exercise"><el-icon><Bicycle /></el-icon><span>运动记录</span></RouterLink>
        <RouterLink to="/plans"><el-icon><Calendar /></el-icon><span>减脂计划</span></RouterLink>
        <RouterLink to="/reports"><el-icon><DataAnalysis /></el-icon><span>数据报告</span></RouterLink>
      </nav>
      <template v-if="isAdmin"><div class="nav-cap">系统管理</div><nav class="nav-list"><RouterLink to="/users"><el-icon><UserFilled /></el-icon><span>用户管理</span></RouterLink><RouterLink to="/logs"><el-icon><Clock /></el-icon><span>操作日志</span></RouterLink></nav></template>
      <div class="nav-note"><b>一点一点，稳稳向前</b><p>健康的改变不必匆忙，持续记录就是很好的开始。</p></div>
      <div class="user-mini"><el-avatar :size="34" :src="avatarUrl">{{ initials }}</el-avatar><div class="user-meta"><b>{{ profile.realName || profile.username || user.username }}</b><small>{{ isAdmin ? '系统管理员' : '健康用户' }}</small></div><el-dropdown><span class="muted">···</span><template #dropdown><el-dropdown-menu><el-dropdown-item @click="$router.push('/profile')">个人资料</el-dropdown-item><el-dropdown-item divided @click="logout">退出登录</el-dropdown-item></el-dropdown-menu></template></el-dropdown></div>
    </aside>
    <main class="main-area"><header class="topbar"><div class="breadcrumb">轻盈计划 <b>/ {{ pageName }}</b></div><div class="top-actions"><span class="top-date">{{ dateLabel }}</span><el-tag class="role-badge" effect="plain" round>{{ isAdmin ? '管理员' : '健康用户' }}</el-tag><el-avatar :size="31" :src="avatarUrl">{{ initials }}</el-avatar></div></header><section class="page-content"><RouterView /></section></main>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import api from '../api'
const route = useRoute(), router = useRouter()
const user = ref(JSON.parse(localStorage.getItem('campus_user') || '{}'))
const profile = ref({ ...user.value })
const isAdmin = computed(() => user.value.role === 'ADMIN')
const pageName = computed(() => ({ '/dashboard':'健康总览','/weights':'体重记录','/diet':'饮食日记','/exercise':'运动记录','/plans':'减脂计划','/reports':'数据报告','/profile':'个人资料','/users':'用户管理','/logs':'操作日志' }[route.path] || '健康管理'))
const initials = computed(() => String(profile.value.realName || profile.value.real_name || user.value.username || '轻').slice(0,1))
const avatarUrl = computed(() => profile.value.avatarUrl || profile.value.avatar_url || profile.value.avatar || '')
const dateLabel = new Intl.DateTimeFormat('zh-CN',{month:'long',day:'numeric',weekday:'long'}).format(new Date())
onMounted(async () => { try { profile.value = await api.get('/auth/me'); user.value = profile.value; localStorage.setItem('campus_user', JSON.stringify(user.value)) } catch {} })
function logout(){localStorage.removeItem('campus_token');localStorage.removeItem('campus_user');router.push('/login')}
</script>
