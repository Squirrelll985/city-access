<template>
  <div class="layout" :class="{ dark: isDark }">
    <aside class="sidebar" :class="{ collapsed: collapsed }">
      <div class="logo-area">
        <div class="logo-icon">🎓</div>
        <span v-show="!collapsed" class="logo-text">智慧社区</span>
      </div>
      <el-scrollbar class="menu-scroll">
        <el-menu
          :default-active="activeMenu"
          :collapse="collapsed"
          :background-color="isDark ? '#1e1e2e' : 'transparent'"
          :text-color="isDark ? '#cdd6f4' : '#475569'"
          active-text-color="#818cf8"
          router
        >
          <template v-for="menu in flatMenus" :key="menu.id">
            <el-sub-menu v-if="menu.children?.length" :index="String(menu.id)">
              <template #title>
                <el-icon><component :is="menu.icon" /></el-icon>
                <span>{{ menu.menuName }}</span>
              </template>
              <el-menu-item v-for="child in menu.children" :key="child.id" :index="child.path">
                <el-icon><component :is="child.icon" /></el-icon>
                <span>{{ child.menuName }}</span>
              </el-menu-item>
            </el-sub-menu>
            <el-menu-item v-else-if="menu.path" :index="menu.path">
              <el-icon><component :is="menu.icon" /></el-icon>
              <span>{{ menu.menuName }}</span>
            </el-menu-item>
          </template>
        </el-menu>
      </el-scrollbar>
    </aside>

    <div class="main-area">
      <header class="header glass-card">
        <div class="header-left">
          <el-button :icon="collapsed ? Expand : Fold" circle @click="collapsed = !collapsed" />
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/dashboard' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item v-if="route.meta.title">{{ route.meta.title }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <el-badge :value="unreadCount" :hidden="!unreadCount" :max="99">
            <el-button :icon="Bell" circle @click="router.push('/messages')" />
          </el-badge>
          <el-button :icon="isDark ? Sunny : Moon" circle @click="themeStore.toggle()" />
          <el-dropdown trigger="click" @command="handleCommand">
            <div class="user-info">
              <el-avatar :size="36" :src="authStore.user?.avatar" />
              <span class="username">{{ authStore.user?.nickname }}</span>
              <el-icon><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="content">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Bell, Moon, Sunny, Fold, Expand, ArrowDown } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { useThemeStore } from '@/stores/theme'
import { getUnreadCount } from '@/api/message'
import type { MenuItem } from '@/types'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const themeStore = useThemeStore()

const collapsed = ref(false)
const unreadCount = ref(0)
const isDark = computed(() => themeStore.isDark)
const activeMenu = computed(() => route.path)

const flatMenus = computed(() => {
  const menus = authStore.menus.length ? authStore.menus : defaultMenus
  return menus.filter((m) => m.type !== 0 || (m.children && m.children.length > 0))
})

const defaultMenus: MenuItem[] = [
  { id: 1, parentId: 0, menuName: '工作台', menuCode: 'dashboard', path: '/dashboard', component: '', icon: 'DataAnalysis', sort: 1, type: 1, permission: '' },
  { id: 2, parentId: 0, menuName: '公告中心', menuCode: 'notices', path: '/notices', component: '', icon: 'Bell', sort: 2, type: 1, permission: '' },
  { id: 3, parentId: 0, menuName: '校园论坛', menuCode: 'forum', path: '/forum', component: '', icon: 'ChatDotRound', sort: 3, type: 1, permission: '' },
  { id: 4, parentId: 0, menuName: '建议反馈', menuCode: 'suggestions', path: '/suggestions', component: '', icon: 'EditPen', sort: 4, type: 1, permission: '' },
  { id: 5, parentId: 0, menuName: '私信消息', menuCode: 'messages', path: '/messages', component: '', icon: 'Message', sort: 5, type: 1, permission: '' },
  { id: 6, parentId: 0, menuName: '个人中心', menuCode: 'profile', path: '/profile', component: '', icon: 'User', sort: 6, type: 1, permission: '' },
]

async function loadUnread() {
  try {
    const res = await getUnreadCount()
    unreadCount.value = res.data
  } catch { /* ignore */ }
}

function handleCommand(cmd: string) {
  if (cmd === 'profile') router.push('/profile')
  else if (cmd === 'logout') {
    authStore.logout()
    router.push('/login')
  }
}

onMounted(loadUnread)
</script>

<style scoped lang="scss">
.layout {
  display: flex;
  min-height: 100vh;
  background: linear-gradient(135deg, #f0f4ff 0%, #faf5ff 50%, #fdf2f8 100%);
}

.layout.dark {
  background: linear-gradient(135deg, #0f0f1a 0%, #1a1a2e 50%, #16213e 100%);
}

.sidebar {
  width: var(--sidebar-width);
  background: rgba(255, 255, 255, 0.6);
  backdrop-filter: blur(16px);
  border-right: 1px solid rgba(255, 255, 255, 0.3);
  transition: width 0.3s;
  display: flex;
  flex-direction: column;
  position: fixed;
  top: 0;
  left: 0;
  bottom: 0;
  z-index: 100;
}

.dark .sidebar {
  background: rgba(30, 30, 46, 0.85);
  border-color: rgba(255, 255, 255, 0.06);
}

.sidebar.collapsed {
  width: 64px;
}

.logo-area {
  height: 64px;
  display: flex;
  align-items: center;
  padding: 0 16px;
  gap: 12px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.06);
}

.dark .logo-area {
  border-color: rgba(255, 255, 255, 0.06);
}

.logo-icon {
  font-size: 28px;
  flex-shrink: 0;
}

.logo-text {
  font-size: 18px;
  font-weight: 700;
  background: linear-gradient(135deg, #667eea, #764ba2);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  white-space: nowrap;
}

.menu-scroll {
  flex: 1;
  overflow: hidden;
}

.main-area {
  flex: 1;
  margin-left: var(--sidebar-width);
  display: flex;
  flex-direction: column;
  transition: margin-left 0.3s;
  min-width: 0;
}

.sidebar.collapsed + .main-area,
.layout:has(.sidebar.collapsed) .main-area {
  margin-left: 64px;
}

.header {
  margin: 16px 16px 0;
  padding: 12px 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-radius: 12px;
}

.header-left,
.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 8px;
  transition: background 0.2s;
}

.user-info:hover {
  background: rgba(99, 102, 241, 0.1);
}

.username {
  font-size: 14px;
  font-weight: 500;
}

.content {
  flex: 1;
  overflow: auto;
}

@media (max-width: 768px) {
  .sidebar {
    width: 64px;
  }
  .main-area {
    margin-left: 64px;
  }
  .logo-text,
  .username {
    display: none;
  }
}
</style>
