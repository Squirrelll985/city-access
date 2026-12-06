<script setup>
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { ref, computed, onMounted } from 'vue'
import * as api from '../api.js'
import { useAuth } from '../auth.js'

const route = useRoute()
const router = useRouter()
const { profile, isLoggedIn, clearSession } = useAuth()

const q = ref('')
const hotTags = ['手机', '电脑', '衣物', '运动', '教材', '日用']

const categories = [
  { label: '全部', value: '' },
  { label: '图书', value: 'Book' },
  { label: '生活用品', value: 'DailyGoods' },
  { label: '电子', value: 'Electronics' },
  { label: '家具', value: 'Furniture' },
]

const activeCat = ref('')

onMounted(() => {
  if (route.query.q) q.value = String(route.query.q)
  if (route.query.cat) activeCat.value = String(route.query.cat)
})

function applySearch() {
  router.push({ path: '/mall/items', query: { q: q.value, cat: activeCat.value } })
}

function tagToCat(tag) {
  const map = { 手机: 'Electronics', 电脑: 'Electronics', 衣物: 'Book', 运动: 'DailyGoods', 教材: 'Book', 日用: 'DailyGoods' }
  activeCat.value = map[tag] || ''
  q.value = tag
  applySearch()
}

async function doLogout() {
  try {
    await api.logout()
  } catch {
    /* ignore */
  }
  clearSession()
  router.push('/login')
}

const greet = computed(() => (isLoggedIn.value ? profile.value?.userName || profile.value?.userId : '游客'))
</script>

<template>
  <div class="mall">
    <header class="top">
      <div class="inner page">
        <RouterLink to="/mall" class="brand">
          <span class="mark" />
          <span class="name">校园二手交易平台</span>
        </RouterLink>
        <div class="search-wrap">
          <div class="search">
            <span class="icon">⌕</span>
            <input v-model="q" class="search-input" placeholder="搜索商品名称…" @keyup.enter="applySearch" />
            <button type="button" class="btn btn-primary btn-search" @click="applySearch">搜索</button>
          </div>
          <div class="hots muted">
            热门：
            <button v-for="t in hotTags" :key="t" type="button" class="tag" @click="tagToCat(t)">{{ t }}</button>
          </div>
        </div>
        <div class="user-zone">
          <template v-if="isLoggedIn">
            <RouterLink to="/mall/profile" class="profile-link muted">你好，<strong>{{ greet }}</strong></RouterLink>
            <button type="button" class="linkish" @click="doLogout">退出</button>
          </template>
          <RouterLink v-else to="/login" class="btn btn-primary btn-sm">登录</RouterLink>
        </div>
      </div>
    </header>

    <div class="body page">
      <aside class="side card">
        <p class="side-title">分类导航</p>
        <RouterLink
          v-for="c in categories"
          :key="c.value || 'all'"
          :to="{ path: '/mall/items', query: { cat: c.value, q: q } }"
          class="cat"
          :class="{ on: (route.query.cat || '') === c.value && route.path.includes('items') }"
          @click="activeCat = c.value"
        >
          {{ c.label }}
        </RouterLink>
        <div class="side-links">
          <RouterLink to="/mall">首页</RouterLink>
          <RouterLink to="/mall/items">全部商品</RouterLink>
          <RouterLink to="/mall/orders">我的订单</RouterLink>
          <RouterLink to="/mall/profile">个人中心</RouterLink>
          <RouterLink to="/mall/data">查询中心</RouterLink>
        </div>
      </aside>
      <section class="main">
        <RouterView />
      </section>
    </div>

    <div class="fab">
      <RouterLink to="/mall/orders" class="fab-btn buy" title="我的订单">购</RouterLink>
      <RouterLink to="/mall/profile" class="fab-btn me" title="个人中心">我</RouterLink>
    </div>
  </div>
</template>

<style scoped>
.mall {
  min-height: 100vh;
  background: #fff;
}
.top {
  border-bottom: 1px solid var(--border);
  background: #fff;
  position: sticky;
  top: 0;
  z-index: 30;
}
.inner {
  display: grid;
  grid-template-columns: auto 1fr auto;
  gap: 1rem;
  align-items: center;
  padding-top: 0.85rem;
  padding-bottom: 0.85rem;
}
@media (max-width: 900px) {
  .inner {
    grid-template-columns: 1fr;
  }
}
.brand {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-weight: 800;
  color: var(--text);
}
.mark {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: linear-gradient(135deg, #0d9488, #2dd4bf);
  flex-shrink: 0;
}
.name {
  font-size: 1rem;
  white-space: nowrap;
}
.search-wrap {
  max-width: 560px;
  width: 100%;
  margin: 0 auto;
}
.search {
  display: flex;
  align-items: center;
  border: 1px solid var(--border);
  border-radius: 999px;
  overflow: hidden;
  background: #f9fafb;
}
.icon {
  padding-left: 0.85rem;
  color: var(--text-muted);
}
.search-input {
  flex: 1;
  border: none;
  background: transparent;
  padding: 0.55rem 0.5rem;
  font-size: 0.95rem;
  outline: none;
}
.btn-search {
  border-radius: 0 999px 999px 0;
  padding-left: 1.1rem;
  padding-right: 1.1rem;
}
.hots {
  margin-top: 0.45rem;
  font-size: 0.8rem;
}
.tag {
  border: none;
  background: none;
  color: var(--primary);
  cursor: pointer;
  margin-right: 0.5rem;
  padding: 0;
  font: inherit;
}
.user-zone {
  display: flex;
  align-items: center;
  gap: 0.65rem;
  flex-wrap: wrap;
}
.btn-sm {
  padding: 0.4rem 0.85rem;
  font-size: 0.82rem;
}
.linkish {
  border: none;
  background: none;
  color: var(--primary);
  cursor: pointer;
  font: inherit;
}
.profile-link {
  text-decoration: none;
  color: inherit;
}
.profile-link:hover strong {
  color: var(--primary);
}
.body {
  display: grid;
  grid-template-columns: 200px 1fr;
  gap: 1.25rem;
  padding-top: 1.25rem;
  padding-bottom: 2rem;
}
@media (max-width: 768px) {
  .body {
    grid-template-columns: 1fr;
  }
  .side {
    display: flex;
    flex-wrap: wrap;
    gap: 0.5rem;
    align-items: center;
  }
  .side-title {
    width: 100%;
  }
}
.side {
  padding: 1rem;
  align-self: start;
  height: fit-content;
}
.side-title {
  font-size: 0.75rem;
  text-transform: uppercase;
  letter-spacing: 0.08em;
  color: var(--text-muted);
  margin: 0 0 0.65rem;
}
.cat {
  display: block;
  padding: 0.45rem 0.5rem;
  border-radius: 6px;
  color: var(--text);
  font-size: 0.9rem;
  margin-bottom: 0.25rem;
}
.cat.on,
.cat.router-link-active {
  background: #ecfdf5;
  color: #0f766e;
  font-weight: 600;
}
.side-links {
  margin-top: 1rem;
  padding-top: 1rem;
  border-top: 1px solid var(--border);
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
  font-size: 0.88rem;
}
.side-links a {
  color: var(--text-muted);
}
.side-links a.router-link-active {
  color: var(--primary);
  font-weight: 600;
}
.main {
  min-width: 0;
}
.fab {
  position: fixed;
  right: 12px;
  bottom: 80px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  z-index: 40;
}
.fab-btn {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 0.85rem;
  font-weight: 700;
  color: #fff;
  box-shadow: var(--shadow);
}
.fab-btn.buy {
  background: #e11d48;
}
.fab-btn.me {
  background: #f97316;
}
</style>
