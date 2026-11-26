<template>
  <header class="site-head">
    <div class="strip">
      <div class="wrap row between">
        <div class="strip-left row gap-8">
          <span class="dot"></span>
          <span>天津电子信息职业技术学院 · 人工智能学院 毕业设计作品</span>
        </div>
        <div class="strip-right row gap-20">
          <span>领养咨询：022-5863 2100</span>
          <span>服务时间 09:00 - 21:00</span>
        </div>
      </div>
    </div>

    <div class="bar">
      <div class="wrap row between">
        <router-link to="/" class="brand">
          <span class="mark">
            <svg viewBox="0 0 48 48" width="34" height="34" aria-hidden="true">
              <path
                d="M24 41c-7.2 0-13-4.2-13-9.4 0-3.4 2.2-5.5 4.6-5.5 1.9 0 3.2 1.1 4.4 2.3 1.2-1.2 2.5-2.3 4-2.3s2.8 1.1 4 2.3c1.2-1.2 2.5-2.3 4.4-2.3 2.4 0 4.6 2.1 4.6 5.5C37 36.8 31.2 41 24 41z"
                fill="currentColor"
              />
              <ellipse cx="10.5" cy="19" rx="4.6" ry="6.2" fill="currentColor" transform="rotate(-18 10.5 19)" />
              <ellipse cx="19" cy="11.5" rx="4.4" ry="6.4" fill="currentColor" />
              <ellipse cx="29" cy="11.5" rx="4.4" ry="6.4" fill="currentColor" />
              <ellipse cx="37.5" cy="19" rx="4.6" ry="6.2" fill="currentColor" transform="rotate(18 37.5 19)" />
            </svg>
          </span>
          <span class="text">
            <strong>喵趣</strong>
            <em>MIAOQU PET CAT</em>
          </span>
        </router-link>

        <nav class="nav">
          <router-link to="/" :class="{ on: route.path === '/' }">首页</router-link>
          <router-link to="/cats" :class="{ on: route.path.startsWith('/cats') }">猫咪领养</router-link>
          <router-link to="/shop" :class="{ on: route.path.startsWith('/shop') }">宠物商城</router-link>
          <router-link to="/services" :class="{ on: route.path === '/services' }">洗护寄养</router-link>
          <router-link to="/community" :class="{ on: route.path.startsWith('/community') }">猫咪社区</router-link>
          <router-link to="/notices" :class="{ on: route.path === '/notices' }">平台公告</router-link>
        </nav>

        <div class="tools row gap-12">
          <div class="search" :class="{ open: searchOpen }">
            <input
              v-model="keyword"
              class="search-input"
              placeholder="搜索猫咪、猫粮、服务"
              @keyup.enter="doSearch"
              @blur="searchOpen = false"
            />
            <span class="search-btn" @click="toggleSearch">
              <el-icon><Search /></el-icon>
            </span>
          </div>

          <router-link to="/cart" class="tool-btn" title="购物车">
            <el-icon><ShoppingCart /></el-icon>
            <i v-if="store.cartCount > 0" class="badge">{{ store.cartCount }}</i>
          </router-link>

          <el-dropdown v-if="store.isLogin" trigger="click" @command="onCommand">
            <div class="user-chip">
              <img :src="store.user?.avatar || '/upload/avatar/1.jpg'" alt="头像" />
              <span class="ellipsis">{{ store.user?.nickname || '铲屎官' }}</span>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="orders">我的订单</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>

          <router-link v-else to="/login" class="btn btn-sm">登录 / 注册</router-link>
        </div>
      </div>
    </div>
  </header>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Search, ShoppingCart } from '@element-plus/icons-vue'
import { useUserStore } from '../store/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const keyword = ref('')
const searchOpen = ref(false)

function toggleSearch() {
  if (searchOpen.value && keyword.value.trim()) {
    doSearch()
    return
  }
  searchOpen.value = !searchOpen.value
}

function doSearch() {
  const kw = keyword.value.trim()
  if (!kw) return
  router.push({ path: '/shop', query: { keyword: kw } })
  searchOpen.value = false
}

function onCommand(cmd) {
  if (cmd === 'logout') {
    store.logout()
    router.push('/')
    return
  }
  router.push('/' + cmd)
}
</script>

<style scoped>
.site-head {
  position: sticky;
  top: 0;
  z-index: 50;
}

.strip {
  background: var(--ink);
  color: rgba(255, 255, 255, 0.72);
  font-size: 12px;
  letter-spacing: 0.4px;
}

.strip .wrap {
  height: 34px;
}

.strip-left .dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--orange);
}

.bar {
  background: rgba(250, 246, 240, 0.92);
  backdrop-filter: saturate(180%) blur(14px);
  border-bottom: 1px solid var(--line);
}

.bar .wrap {
  height: 76px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--orange);
}

.brand .mark {
  display: flex;
}

.brand .text {
  display: flex;
  flex-direction: column;
  line-height: 1.1;
}

.brand strong {
  font-family: var(--serif);
  font-size: 25px;
  letter-spacing: 3px;
  color: var(--ink);
}

.brand em {
  font-style: normal;
  font-size: 9px;
  letter-spacing: 2.4px;
  color: var(--ink-4);
  margin-top: 4px;
}

.nav {
  display: flex;
  gap: 34px;
  font-size: 15px;
}

.nav a {
  position: relative;
  padding: 6px 0;
  color: var(--ink-2);
  font-weight: 500;
  transition: color 0.2s;
}

.nav a::after {
  content: '';
  position: absolute;
  left: 50%;
  bottom: 0;
  width: 0;
  height: 2px;
  border-radius: 2px;
  background: var(--orange);
  transform: translateX(-50%);
  transition: width 0.28s ease;
}

.nav a:hover,
.nav a.on {
  color: var(--ink);
}

.nav a.on::after {
  width: 18px;
}

.tools {
  align-items: center;
}

.search {
  display: flex;
  align-items: center;
  height: 38px;
  border-radius: 999px;
  background: #fff;
  border: 1px solid var(--line);
  overflow: hidden;
  transition: width 0.3s ease, border-color 0.2s;
  width: 38px;
}

.search.open {
  width: 210px;
  border-color: var(--orange);
}

.search-input {
  flex: 1;
  width: 0;
  height: 100%;
  border: 0;
  outline: none;
  background: transparent;
  padding: 0 0 0 14px;
  font-size: 13px;
  font-family: inherit;
  opacity: 0;
  transition: opacity 0.2s;
}

.search.open .search-input {
  opacity: 1;
  width: auto;
  padding-left: 14px;
}

.search-btn {
  width: 38px;
  height: 38px;
  flex: 0 0 38px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--ink-2);
  cursor: pointer;
}

.tool-btn {
  position: relative;
  width: 38px;
  height: 38px;
  border-radius: 50%;
  background: #fff;
  border: 1px solid var(--line);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--ink-2);
  transition: all 0.2s;
}

.tool-btn:hover {
  color: var(--orange);
  border-color: var(--orange);
}

.badge {
  position: absolute;
  top: -4px;
  right: -4px;
  min-width: 17px;
  height: 17px;
  padding: 0 4px;
  border-radius: 9px;
  background: var(--orange);
  color: #fff;
  font-size: 11px;
  font-style: normal;
  line-height: 17px;
  text-align: center;
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 38px;
  padding: 0 14px 0 4px;
  border-radius: 999px;
  background: #fff;
  border: 1px solid var(--line);
  cursor: pointer;
  font-size: 13px;
  max-width: 150px;
  transition: border-color 0.2s;
}

.user-chip:hover {
  border-color: var(--orange);
}

.user-chip img {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  object-fit: cover;
  flex: 0 0 30px;
}
</style>
