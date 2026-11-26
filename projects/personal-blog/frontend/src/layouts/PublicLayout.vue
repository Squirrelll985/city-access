<template>
  <div class="site">
    <header class="site-header">
      <div class="container header-inner">
        <router-link to="/" class="brand" aria-label="个人博客首页">
          <span class="brand-mark">博</span>
          <span class="brand-text">
            <strong>个人博客</strong>
            <small>Personal Blog</small>
          </span>
        </router-link>

        <nav class="site-nav" aria-label="主导航">
          <router-link
            v-for="item in navs"
            :key="item.path"
            :to="item.path"
            class="nav-link"
            :class="{ 'is-active': activePath === item.path }"
          >
            {{ item.label }}
          </router-link>
        </nav>

        <div class="header-actions">
          <form class="search-box" role="search" @submit.prevent="submitSearch">
            <el-icon><Search /></el-icon>
            <input
              v-model="keyword"
              type="search"
              placeholder="搜索文章…"
              aria-label="搜索文章"
            />
          </form>

          <template v-if="userStore.isLoggedIn">
            <el-dropdown trigger="click" @command="handleCommand">
              <button class="user-chip" type="button">
                <span class="user-chip__avatar">
                  <img
                    v-if="userStore.user?.avatar"
                    :src="userStore.user.avatar"
                    :alt="userStore.displayName"
                  />
                  <template v-else>{{ userStore.avatarText }}</template>
                </span>
                <span>{{ userStore.displayName }}</span>
                <el-icon><ArrowDown /></el-icon>
              </button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item v-if="userStore.isAdmin" command="admin">
                    <el-icon><Setting /></el-icon>进入后台
                  </el-dropdown-item>
                  <el-dropdown-item command="profile" disabled>
                    {{ userStore.isAdmin ? '管理员' : '注册用户' }}
                  </el-dropdown-item>
                  <el-dropdown-item command="logout" divided>
                    <el-icon><SwitchButton /></el-icon>退出登录
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <router-link to="/login" class="login-link">登录</router-link>
            <router-link to="/register" class="btn-primary">注册</router-link>
          </template>
        </div>

        <form class="mobile-search" role="search" @submit.prevent="submitSearch">
          <div class="search-box">
            <el-icon><Search /></el-icon>
            <input
              v-model="keyword"
              type="search"
              placeholder="搜索文章…"
              aria-label="搜索文章"
            />
          </div>
        </form>
      </div>
    </header>

    <main class="site-main">
      <router-view v-slot="{ Component }">
        <transition name="fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>

    <footer class="site-footer">
      <div class="container">
        <div class="footer-inner">
          <div class="footer-brand">
            <div class="footer-brand__top">
              <span class="brand-mark">博</span>
              <strong>个人博客</strong>
            </div>
            <p>
              记录技术实践与日常思考，把零散的知识整理成可以回看的文字。
              基于 Vue 3 与 Spring Boot 构建。
            </p>
          </div>
          <div class="footer-links">
            <div class="footer-col">
              <h4>浏览</h4>
              <router-link to="/">首页</router-link>
              <router-link to="/archive">文章归档</router-link>
              <router-link to="/tags">标签云</router-link>
              <router-link to="/about">关于本站</router-link>
            </div>
            <div class="footer-col">
              <h4>账户</h4>
              <router-link v-if="!userStore.isLoggedIn" to="/login">登录</router-link>
              <router-link v-if="!userStore.isLoggedIn" to="/register">注册</router-link>
              <router-link v-if="userStore.isAdmin" to="/admin/dashboard">管理后台</router-link>
              <router-link to="/about">站点介绍</router-link>
            </div>
          </div>
        </div>
        <div class="footer-bottom">
          <span>© {{ year }} 个人博客 · 保留所有权利</span>
          <span>Vue 3 + Vite + Element Plus</span>
        </div>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const keyword = ref('')
const year = new Date().getFullYear()
const navs = [
  { label: '首页', path: '/' },
  { label: '归档', path: '/archive' },
  { label: '标签', path: '/tags' },
  { label: '关于', path: '/about' }
]

const activePath = computed(() => {
  if (route.path.startsWith('/article/')) return '/'
  return route.path
})

watch(
  () => route.query.keyword,
  (value) => {
    keyword.value = typeof value === 'string' ? value : ''
  },
  { immediate: true }
)

function submitSearch() {
  const value = keyword.value.trim()
  const query = { ...route.query }
  if (value) {
    query.keyword = value
  } else {
    delete query.keyword
  }
  delete query.page
  router.push({ path: '/', query })
}

async function handleCommand(command) {
  if (command === 'admin') {
    router.push('/admin/dashboard')
    return
  }
  if (command === 'logout') {
    try {
      await ElMessageBox.confirm('确定要退出当前账号吗？', '退出登录', {
        confirmButtonText: '退出登录',
        cancelButtonText: '取消',
        type: 'warning'
      })
    } catch (error) {
      return
    }
    await userStore.logout()
    ElMessage.success('已退出登录')
    if (route.path.startsWith('/admin')) {
      router.replace('/login')
    } else {
      router.replace('/')
    }
  }
}
</script>
