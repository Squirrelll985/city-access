<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { session, clearSession } from './store'

const router = useRouter()
const isAdmin = computed(() => session.user?.role === 'ADMIN')

function logout() {
  clearSession()
  router.push('/login')
}
</script>

<template>
  <header class="top">
    <RouterLink to="/" class="brand">
      惠家政
      <span>HOME SERVICE</span>
    </RouterLink>
    <nav class="nav">
      <RouterLink to="/">首页</RouterLink>
      <RouterLink to="/services">服务预约</RouterLink>
      <RouterLink v-if="session.token" to="/orders">我的订单</RouterLink>
      <template v-if="isAdmin">
        <RouterLink to="/admin/providers">服务人员管理</RouterLink>
        <RouterLink to="/admin/orders">订单管理</RouterLink>
      </template>
    </nav>
    <div class="user-area">
      <template v-if="session.token">
        <span class="user-chip">
          {{ session.user?.username || '用户' }}
          <em v-if="isAdmin">管理员</em>
        </span>
        <button type="button" class="btn btn-ghost btn-sm" @click="logout">退出</button>
      </template>
      <RouterLink v-else to="/login" class="btn btn-primary btn-sm">登录</RouterLink>
    </div>
  </header>
  <main class="app-main">
    <RouterView />
  </main>
  <footer class="app-footer">惠家政预约平台 · 让服务更透明，让预约更安心</footer>
</template>
