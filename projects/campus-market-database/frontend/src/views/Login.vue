<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import * as api from '../api.js'
import { useAuth } from '../auth.js'

const router = useRouter()
const route = useRoute()
const { setSession } = useAuth()

const userId = ref('u003')
const password = ref('123456')
const portal = ref('USER')
const err = ref('')
const loading = ref(false)

const portals = [
  { key: 'USER', label: '用户', hint: '浏览、搜索、下单（示例 u003）' },
  { key: 'MERCHANT', label: '商家', hint: '管理自己的商品与成交（示例 u002）' },
  { key: 'ADMIN', label: '管理员', hint: '全站数据、公告（示例 u001）' },
]

function homeByRole(role) {
  if (role === 'ADMIN') return '/admin'
  if (role === 'MERCHANT') return '/merchant'
  return '/mall'
}

function redirectAfterLogin(role) {
  const raw = route.query.redirect
  if (typeof raw === 'string' && raw.startsWith('/')) {
    const path = raw.split('#')[0]
    if (role === 'USER' && path.startsWith('/mall')) return path
    if (role === 'MERCHANT' && path.startsWith('/merchant')) return path
    if (role === 'ADMIN' && path.startsWith('/admin')) return path
    if (role === 'ADMIN' && path.startsWith('/mall')) return path
  }
  return homeByRole(role)
}

/** 未登录时返回商城首页 */
function safeBackTarget(raw) {
  let path = typeof raw === 'string' ? raw : Array.isArray(raw) ? raw[0] || '' : ''
  try {
    path = decodeURIComponent(path.trim())
  } catch {
    /* ignore */
  }
  if (path.startsWith('#/')) {
    path = path.slice(1)
  }
  const onlyPath = path.split('?')[0].split('#')[0] || path
  if (!onlyPath.startsWith('/') || onlyPath.startsWith('//')) {
    return '/mall'
  }
  if (onlyPath.startsWith('/merchant') || onlyPath.startsWith('/admin')) {
    return '/mall'
  }
  if (onlyPath === '/login') {
    return '/mall'
  }
  return path.startsWith('/') ? path.split('#')[0] : '/mall'
}

function goBack() {
  const target = safeBackTarget(route.query.redirect)
  router.replace(target)
}

async function onSubmit() {
  err.value = ''
  loading.value = true
  try {
    const data = await api.login({
      userId: userId.value.trim(),
      password: password.value,
      portal: portal.value,
    })
    setSession(data.token, {
      userId: data.userId,
      userName: data.userName,
      phone: data.phone,
      role: data.role,
    })
    router.replace(redirectAfterLogin(data.role))
  } catch (e) {
    err.value = api.formatErr(e)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <div class="panel card">
      <div class="top-bar">
        <button type="button" class="btn-back" @click="goBack">← 返回</button>
      </div>
      <div class="logo-row">
        <span class="logo-dot" />
        <div>
          <h1>校园二手交易平台</h1>
          <p class="muted">请选择身份后登录（演示密码均为 123456）</p>
        </div>
      </div>

      <div class="portal-row">
        <button
          v-for="p in portals"
          :key="p.key"
          type="button"
          class="portal"
          :class="{ active: portal === p.key }"
          @click="portal = p.key"
        >
          <strong>{{ p.label }}</strong>
          <span>{{ p.hint }}</span>
        </button>
      </div>

      <form class="form" @submit.prevent="onSubmit">
        <div class="field">
          <label>账号（user_id）</label>
          <input v-model="userId" class="input" autocomplete="username" />
        </div>
        <div class="field">
          <label>密码</label>
          <input v-model="password" type="password" class="input" autocomplete="current-password" />
        </div>
        <p v-if="err" class="err">{{ err }}</p>
        <button type="submit" class="btn btn-primary full" :disabled="loading">
          {{ loading ? '登录中…' : '登录' }}
        </button>
      </form>

      <p class="tips muted">
        用户 u003 · 商家 u002 · 管理员 u001 — 与数据库 <code>user</code> 表一致。
      </p>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 2rem 1rem;
  background: linear-gradient(160deg, #f0fdfa 0%, #fff 40%, #f8fafc 100%);
}
.panel {
  width: 100%;
  max-width: 460px;
  padding: 2rem 1.75rem;
}
.top-bar {
  margin: -0.25rem 0 1rem;
}
.btn-back {
  border: none;
  background: transparent;
  color: var(--text-muted);
  font-size: 0.88rem;
  cursor: pointer;
  padding: 0.35rem 0.6rem;
  margin-left: -0.35rem;
  border-radius: 6px;
  font-family: inherit;
}
.btn-back:hover {
  color: var(--primary);
  background: #f0fdfa;
}
.logo-row {
  display: flex;
  gap: 1rem;
  align-items: flex-start;
  margin-bottom: 1.5rem;
}
.logo-dot {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  background: linear-gradient(135deg, #0d9488, #14b8a6);
  flex-shrink: 0;
}
h1 {
  margin: 0 0 0.35rem;
  font-size: 1.35rem;
}
.portal-row {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
  margin-bottom: 1.25rem;
}
.portal {
  text-align: left;
  border: 1px solid var(--border);
  border-radius: 10px;
  padding: 0.65rem 0.85rem;
  background: #fff;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 0.2rem;
  font-family: inherit;
}
.portal span {
  font-size: 0.78rem;
  color: var(--text-muted);
  font-weight: 400;
}
.portal.active {
  border-color: #0d9488;
  background: #f0fdfa;
  box-shadow: 0 0 0 1px #0d9488 inset;
}
.form {
  margin-top: 0.5rem;
}
.full {
  width: 100%;
  margin-top: 0.5rem;
}
.tips {
  margin-top: 1.25rem;
  font-size: 0.82rem;
  line-height: 1.5;
}
code {
  font-size: 0.85em;
  color: #0d9488;
}
</style>
