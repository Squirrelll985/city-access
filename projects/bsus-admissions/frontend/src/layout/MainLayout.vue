<template>
  <!-- 首页 / 404 等全宽页面 -->
  <div v-if="plain" class="plain-shell">
    <router-view />
    <LoginDrawer v-model="drawer" />
  </div>

  <el-container v-else class="layout">
    <el-aside width="220px" class="aside">
      <div class="logo" @click="$router.push('/')">
        <span class="logo-mark">志</span>
        <span class="logo-name">BSUS 志愿填报</span>
      </div>
      <el-menu :default-active="activeMenu" router class="menu" background-color="transparent"
               text-color="#c0c4cc" active-text-color="#ffd04b">
        <template v-for="(items, group) in menus" :key="group">
          <div v-if="group !== '默认'" class="menu-group">{{ group }}</div>
          <el-menu-item v-for="item in items" :key="item.path" :index="item.path">
            <el-icon><component :is="item.meta.icon" /></el-icon>
            <span>{{ item.meta.title }}</span>
          </el-menu-item>
        </template>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-title">{{ currentTitle }}</div>
        <div class="header-right">
          <el-tooltip :content="theme === 'dark' ? '切换亮色' : '切换暗色'">
            <el-button circle text @click="toggleTheme">
              <el-icon :size="17"><Sunny v-if="theme === 'dark'" /><Moon v-else /></el-icon>
            </el-button>
          </el-tooltip>

          <template v-if="logged">
            <el-tag :type="isAdmin ? 'danger' : 'success'" effect="plain">{{ roleText }}</el-tag>
            <el-dropdown @command="onCommand">
              <span class="user-name">
                {{ userStore.user?.realName || userStore.user?.username }}
                <el-icon><ArrowDown /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="home">返回首页</el-dropdown-item>
                  <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                  <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button text @click="openLogin('login')">登录</el-button>
            <el-button type="primary" round size="small" @click="openLogin('register')">注册</el-button>
          </template>
        </div>
      </el-header>

      <el-main class="main">
        <router-view v-slot="{ Component }">
          <component :is="Component" />
        </router-view>
      </el-main>
    </el-container>

    <LoginDrawer v-model="drawer" :initial-tab="drawerTab" />
  </el-container>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { clearAuth, isAdmin, roleText, userStore } from '../store/user'
import { theme, toggleTheme } from '../store/theme'
import LoginDrawer from '../components/LoginDrawer.vue'

const route = useRoute()
const router = useRouter()

const drawer = ref(false)
const drawerTab = ref('login')

const plain = computed(() => !!route.meta.plain)
const logged = computed(() => !!userStore.token)
const activeMenu = computed(() => route.path)
const currentTitle = computed(() => route.meta.title || '')

const menus = computed(() => {
  const children = router.options.routes.find((r) => r.path === '/')?.children || []
  const result = {}
  children.forEach((item) => {
    if (item.meta?.hidden || item.meta?.plain) return
    if (item.meta?.admin && !isAdmin.value) return
    // 游客只看公开页面
    if (!logged.value && !item.meta?.public) return
    const group = item.meta?.group || '默认'
    result[group] = result[group] || []
    result[group].push({ path: `/${item.path.replace(/^\//, '')}`, meta: item.meta })
  })
  return result
})

function openLogin(tab) {
  drawerTab.value = tab
  drawer.value = true
}

function onCommand(cmd) {
  if (cmd === 'profile') router.push('/profile')
  else if (cmd === 'home') router.push('/')
  else if (cmd === 'logout') {
    clearAuth()
    router.push('/')
  }
}

// 首页带 ?login=1 时自动打开登录抽屉
watch(
  () => route.query.login,
  (v) => {
    if (v && !logged.value) {
      drawerTab.value = 'login'
      drawer.value = true
    }
  },
  { immediate: true }
)
</script>

<style scoped>
.plain-shell {
  min-height: 100vh;
}

.layout {
  height: 100vh;
}

.aside {
  background: #1f2d3d;
  overflow-y: auto;
}

html[data-theme='dark'] .aside {
  background: #0e1117;
}

.logo {
  height: 56px;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 16px;
  color: #fff;
  font-weight: 600;
  font-size: 15px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
  cursor: pointer;
}

.logo-mark {
  width: 26px;
  height: 26px;
  border-radius: 8px;
  background: linear-gradient(135deg, #4f6ef7, #7c5cff);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
}

.menu {
  border-right: none;
}

.menu-group {
  padding: 14px 16px 6px;
  font-size: 12px;
  color: #6b7785;
  letter-spacing: 1px;
}

.header {
  background: var(--panel);
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
  height: 56px;
}

.header-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--text);
}

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-name {
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 4px;
  color: var(--text);
}

.main {
  padding: 16px;
  overflow-y: auto;
}
</style>
