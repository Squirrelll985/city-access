<script setup>
import { RouterLink, RouterView, useRouter } from 'vue-router'
import * as api from '../api.js'
import { useAuth } from '../auth.js'

const router = useRouter()
const { profile, clearSession } = useAuth()

async function logout() {
  try {
    await api.logout()
  } catch {
    /* ignore */
  }
  clearSession()
  router.push('/login')
}
</script>

<template>
  <div class="dash">
    <aside class="sidebar">
      <div class="logo">管理后台</div>
      <nav>
        <RouterLink to="/admin">控制台</RouterLink>
        <RouterLink to="/admin/users">用户管理</RouterLink>
        <RouterLink to="/admin/items">商品管理</RouterLink>
        <RouterLink to="/admin/orders">订单管理</RouterLink>
        <RouterLink to="/admin/bulletins">公告管理</RouterLink>
      </nav>
      <div class="foot">
        <p class="muted small">{{ profile?.userName }}（管理员）</p>
        <button type="button" class="btn btn-ghost full" @click="logout">退出</button>
      </div>
    </aside>
    <div class="main">
      <header class="top">
        <span class="crumb">系统首页 - 管理模块</span>
      </header>
      <div class="content">
        <RouterView />
      </div>
    </div>
  </div>
</template>

<style scoped>
.dash {
  display: flex;
  min-height: 100vh;
  background: #f3f4f6;
}
.sidebar {
  width: 220px;
  background: #0f172a;
  color: #e2e8f0;
  display: flex;
  flex-direction: column;
  padding: 1.25rem 0;
}
.logo {
  font-weight: 800;
  padding: 0 1.25rem 1rem;
  font-size: 1.05rem;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}
nav {
  flex: 1;
  padding: 1rem 0;
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
}
nav a {
  padding: 0.55rem 1.25rem;
  color: #94a3b8;
  font-size: 0.92rem;
}
nav a.router-link-active {
  background: rgba(255, 255, 255, 0.08);
  color: #fff;
  border-right: 3px solid #38bdf8;
}
.foot {
  padding: 1rem 1.25rem;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}
.small {
  font-size: 0.78rem;
  margin: 0 0 0.5rem;
}
.full {
  width: 100%;
}
.main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.top {
  background: #fff;
  border-bottom: 1px solid var(--border);
  padding: 0.85rem 1.5rem;
}
.crumbs,
.crumbs {
  font-size: 0.88rem;
  color: var(--text-muted);
}

.sidebar :deep(.btn-ghost) {
  color: #e2e8f0;
  border-color: rgba(255, 255, 255, 0.25);
  background: transparent;
}
.sidebar :deep(.btn-ghost:hover) {
  background: rgba(255, 255, 255, 0.08);
}
.content {
  padding: 1.25rem 1.5rem;
  flex: 1;
  background: #fff;
  margin: 1rem 1.5rem;
  border-radius: 10px;
  border: 1px solid var(--border);
}
</style>
