<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import * as api from '../../api.js'
import { useAuth } from '../../auth.js'

const router = useRouter()
const { profile, isLoggedIn, clearSession } = useAuth()

const roleLabel = computed(() => {
  const r = profile.value?.role
  if (r === 'ADMIN') return '管理员'
  if (r === 'MERCHANT') return '商家'
  return '普通用户'
})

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
  <div class="profile-page">
    <h2>个人中心</h2>
    <div v-if="isLoggedIn && profile" class="card panel">
      <div class="avatar">{{ (profile.userName || profile.userId || '?')[0] }}</div>
      <div class="info">
        <h3>{{ profile.userName }}</h3>
        <p class="muted">账号 {{ profile.userId }} · {{ roleLabel }}</p>
        <p v-if="profile.phone" class="muted">手机 {{ profile.phone }}</p>
      </div>
    </div>

    <div class="card links">
      <h3>常用功能</h3>
      <RouterLink to="/mall/orders" class="link-row">我的订单 →</RouterLink>
      <RouterLink to="/mall/items" class="link-row">浏览商品 →</RouterLink>
      <RouterLink to="/mall/data" class="link-row">查询中心 →</RouterLink>
    </div>

    <div class="card demo">
      <h3>演示账号</h3>
      <ul>
        <li><strong>用户 u003</strong> — 浏览、购买、看订单</li>
        <li><strong>商家 u002</strong> — 上架货源、看成交</li>
        <li><strong>管理员 u001</strong> — 全站管理与公告</li>
      </ul>
      <p class="muted">密码均为 123456</p>
    </div>

    <button type="button" class="btn btn-ghost" @click="logout">退出登录</button>
  </div>
</template>

<style scoped>
.profile-page {
  max-width: 520px;
  padding-bottom: 2rem;
}
h2 {
  margin: 0 0 1rem;
}
.panel {
  display: flex;
  gap: 1rem;
  align-items: center;
  padding: 1.25rem;
  margin-bottom: 1rem;
}
.avatar {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: linear-gradient(135deg, #0d9488, #2dd4bf);
  color: #fff;
  font-size: 1.5rem;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.info h3 {
  margin: 0 0 0.25rem;
}
.info p {
  margin: 0.15rem 0;
}
.links,
.demo {
  padding: 1rem 1.25rem;
  margin-bottom: 1rem;
}
.links h3,
.demo h3 {
  margin: 0 0 0.75rem;
  font-size: 0.95rem;
}
.link-row {
  display: block;
  padding: 0.55rem 0;
  border-bottom: 1px solid var(--border);
  color: var(--text);
  font-weight: 500;
}
.link-row:last-child {
  border-bottom: none;
}
.demo ul {
  margin: 0 0 0.5rem;
  padding-left: 1.2rem;
  line-height: 1.7;
  font-size: 0.9rem;
}
</style>
