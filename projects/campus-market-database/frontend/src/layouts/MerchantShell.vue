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
      <div class="logo">商家后台</div>
      <nav>
        <RouterLink to="/merchant">经营概览</RouterLink>
        <RouterLink to="/merchant/items">我的货源</RouterLink>
        <RouterLink to="/merchant/sales">成交订单</RouterLink>
      </nav>
      <div class="foot">
        <p class="muted small">{{ profile?.userName }}（{{ profile?.userId }}）</p>
        <button type="button" class="btn btn-ghost full" @click="logout">退出</button>
        <RouterLink to="/mall" class="muted small link">去商城前台</RouterLink>
      </div>
    </aside>
    <div class="main">
      <header class="top">
        <span class="crumb">商家工作台</span>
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
  background: var(--sidebar);
  color: #e5e7eb;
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
  color: #cbd5e1;
  font-size: 0.92rem;
}
nav a.router-link-active {
  background: var(--sidebar-hover);
  color: #fff;
  border-right: 3px solid #2dd4bf;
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
  margin-bottom: 0.5rem;
}
.link {
  display: block;
  margin-top: 0.35rem;
}

.sidebar :deep(.btn-ghost) {
  color: #e2e8f0;
  border-color: rgba(255, 255, 255, 0.25);
  background: transparent;
}
.sidebar :deep(.btn-ghost:hover) {
  background: rgba(255, 255, 255, 0.08);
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
.content {
  padding: 1.25rem 1.5rem;
  flex: 1;
}
</style>
