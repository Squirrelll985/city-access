<template>
  <div class="admin-shell" :class="{ 'is-collapsed': collapsed }">
    <aside class="admin-sidebar" :class="{ 'is-open': mobileOpen }">
      <router-link to="/admin/dashboard" class="sidebar-brand">
        <span class="brand-mark">博</span>
        <span class="sidebar-brand__text">
          <strong>个人博客</strong>
          <small>ADMIN CONSOLE</small>
        </span>
      </router-link>

      <el-menu
        :default-active="activeMenu"
        class="admin-menu"
        @select="handleMenuSelect"
      >
        <el-menu-item index="/admin/dashboard" title="数据概览">
          <el-icon><Odometer /></el-icon>
          <span>数据概览</span>
        </el-menu-item>
        <el-menu-item index="/admin/articles" title="文章管理">
          <el-icon><Document /></el-icon>
          <span>文章管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/comments" title="评论审核">
          <el-icon><ChatDotRound /></el-icon>
          <span>评论审核</span>
        </el-menu-item>
        <el-menu-item index="/admin/categories" title="分类管理">
          <el-icon><Folder /></el-icon>
          <span>分类管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/tags" title="标签管理">
          <el-icon><PriceTag /></el-icon>
          <span>标签管理</span>
        </el-menu-item>
      </el-menu>

      <div class="sidebar-footer">
        <router-link to="/" class="sidebar-site-link" title="返回博客前台">
          <el-icon><HomeFilled /></el-icon>
          <span>返回博客前台</span>
        </router-link>
        <span class="sidebar-version">v1.0.0</span>
      </div>
    </aside>

    <div v-if="mobileOpen" class="sidebar-mask" @click="mobileOpen = false"></div>

    <div class="admin-main">
      <header class="admin-header">
        <div class="admin-header__left">
          <button
            type="button"
            class="collapse-btn"
            :aria-label="collapsed ? '展开菜单' : '收起菜单'"
            @click="toggleSidebar"
          >
            <el-icon><Expand v-if="collapsed" /><Fold v-else /></el-icon>
          </button>
          <el-breadcrumb class="admin-breadcrumb" separator="/">
            <el-breadcrumb-item :to="{ path: '/admin/dashboard' }">控制台</el-breadcrumb-item>
            <el-breadcrumb-item v-for="(item, index) in breadcrumbs" :key="index">
              {{ item }}
            </el-breadcrumb-item>
          </el-breadcrumb>
        </div>

        <div class="admin-header__right">
          <a href="/" target="_blank" rel="noopener" class="header-site-link">
            <el-icon><Monitor /></el-icon>查看站点
          </a>
          <el-dropdown trigger="click" @command="handleCommand">
            <button type="button" class="admin-user">
              <span class="admin-user__avatar">
                <img v-if="userStore.user?.avatar" :src="userStore.user.avatar" :alt="userStore.displayName" />
                <template v-else>{{ userStore.avatarText }}</template>
              </span>
              <span class="admin-user__info">
                <strong>{{ userStore.displayName }}</strong>
                <small>{{ userStore.isAdmin ? '超级管理员' : '注册用户' }}</small>
              </span>
              <el-icon><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="home">
                  <el-icon><House /></el-icon>博客首页
                </el-dropdown-item>
                <el-dropdown-item command="profile" disabled>
                  <el-icon><User /></el-icon>{{ userStore.user?.username || '未登录' }}
                </el-dropdown-item>
                <el-dropdown-item command="logout" divided>
                  <el-icon><SwitchButton /></el-icon>退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="admin-content">
        <router-view v-slot="{ Component }">
          <transition name="fade-slide" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const collapsed = ref(false)
const mobileOpen = ref(false)
const isMobile = ref(false)

const mediaQuery = window.matchMedia('(max-width: 860px)')
isMobile.value = mediaQuery.matches

function handleMediaChange(event) {
  isMobile.value = event.matches
  if (!event.matches) mobileOpen.value = false
}

if (mediaQuery.addEventListener) {
  mediaQuery.addEventListener('change', handleMediaChange)
} else {
  mediaQuery.addListener(handleMediaChange)
}

onBeforeUnmount(() => {
  if (mediaQuery.removeEventListener) {
    mediaQuery.removeEventListener('change', handleMediaChange)
  } else {
    mediaQuery.removeListener(handleMediaChange)
  }
})

const activeMenu = computed(() => route.meta?.activeMenu || route.path)

const breadcrumbs = computed(() => {
  const meta = route.meta?.breadcrumb
  let items = Array.isArray(meta) ? [...meta] : route.meta?.title ? [route.meta.title] : []
  if (route.name === 'AdminArticleEdit') {
    const isEdit = Boolean(route.params.id)
    items = ['内容管理', '文章管理', isEdit ? '编辑文章' : '新增文章']
  }
  return items
})

function toggleSidebar() {
  if (isMobile.value) {
    mobileOpen.value = !mobileOpen.value
  } else {
    collapsed.value = !collapsed.value
  }
}

function handleMenuSelect() {
  mobileOpen.value = false
}

async function handleCommand(command) {
  if (command === 'home') {
    router.push('/')
    return
  }
  if (command === 'logout') {
    try {
      await ElMessageBox.confirm('确定要退出登录吗？', '退出登录', {
        confirmButtonText: '退出登录',
        cancelButtonText: '取消',
        type: 'warning'
      })
    } catch (error) {
      return
    }
    await userStore.logout()
    ElMessage.success('已退出登录')
    router.replace('/login')
  }
}
</script>

<style scoped>
.admin-shell {
  min-height: 100vh;
  background: var(--bg);
}

/* ---------- 侧边栏 ---------- */
.admin-sidebar {
  position: fixed;
  top: 0;
  bottom: 0;
  left: 0;
  z-index: 200;
  display: flex;
  flex-direction: column;
  width: 224px;
  overflow: hidden;
  background: linear-gradient(180deg, #1e2a44 0%, #172133 100%);
  transition: width 0.22s ease, transform 0.24s ease;
}

.sidebar-brand {
  display: flex;
  flex: none;
  align-items: center;
  gap: 10px;
  height: 68px;
  padding: 0 19px;
  overflow: hidden;
  border-bottom: 1px solid rgba(255, 255, 255, 0.07);
}

.sidebar-brand .brand-mark {
  width: 34px;
  height: 34px;
  font-size: 17px;
  background: rgba(255, 255, 255, 0.12);
  box-shadow: none;
}

.sidebar-brand__text {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
  white-space: nowrap;
}

.sidebar-brand__text strong {
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.5px;
  color: #fff;
}

.sidebar-brand__text small {
  margin-top: 2px;
  font-size: 8.5px;
  letter-spacing: 1.5px;
  color: #8493ab;
}

.admin-menu {
  flex: 1;
  padding: 14px 10px;
  overflow-x: hidden;
  overflow-y: auto;
  border-right: 0;
  background: transparent;
}

.admin-menu :deep(.el-menu-item) {
  height: 44px;
  margin-bottom: 4px;
  padding: 0 12px !important;
  border-radius: 8px;
  font-size: 13.5px;
  color: #a7b4ca;
  transition: all 0.18s ease;
}

.admin-menu :deep(.el-menu-item .el-icon) {
  margin-right: 10px;
  font-size: 17px;
}

.admin-menu :deep(.el-menu-item:hover) {
  color: #fff;
  background: rgba(255, 255, 255, 0.06);
}

.admin-menu :deep(.el-menu-item.is-active) {
  color: #fff;
  background: linear-gradient(90deg, #2f5597, #3d66a7);
  box-shadow: 0 4px 12px rgba(16, 32, 64, 0.32);
}

.sidebar-footer {
  flex: none;
  padding: 14px 18px 18px;
  border-top: 1px solid rgba(255, 255, 255, 0.07);
}

.sidebar-site-link {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px 0;
  font-size: 12.5px;
  white-space: nowrap;
  color: #93a2ba;
  transition: color 0.18s ease;
}

.sidebar-site-link:hover {
  color: #fff;
}

.sidebar-version {
  display: block;
  margin-top: 6px;
  font-size: 10.5px;
  letter-spacing: 0.5px;
  color: #5d6d86;
  white-space: nowrap;
}

/* ---------- 主区域 ---------- */
.admin-main {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  margin-left: 224px;
  transition: margin-left 0.22s ease;
}

.admin-header {
  position: sticky;
  top: 0;
  z-index: 100;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  height: 64px;
  padding: 0 24px;
  background: rgba(255, 255, 255, 0.95);
  border-bottom: 1px solid var(--border);
  backdrop-filter: blur(10px);
}

.admin-header__left {
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 0;
}

.collapse-btn {
  display: grid;
  flex: none;
  width: 34px;
  height: 34px;
  place-items: center;
  border-radius: 7px;
  font-size: 17px;
  color: var(--text-2);
  transition: all 0.18s ease;
}

.collapse-btn:hover {
  color: var(--brand);
  background: var(--brand-50);
}

.admin-breadcrumb {
  min-width: 0;
  font-size: 12.5px;
}

.admin-breadcrumb :deep(.el-breadcrumb__inner) {
  font-size: 12.5px;
}

.admin-breadcrumb :deep(.el-breadcrumb__item:last-child .el-breadcrumb__inner) {
  font-weight: 600 !important;
  color: var(--text-2);
}

.admin-header__right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.header-site-link {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 6px 10px;
  border-radius: 6px;
  font-size: 12.5px;
  color: var(--text-3);
  transition: all 0.18s ease;
}

.header-site-link:hover {
  color: var(--brand);
  background: var(--brand-50);
}

.admin-user {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 4px 8px 4px 4px;
  border: 1px solid transparent;
  border-radius: 999px;
  transition: all 0.18s ease;
}

.admin-user:hover {
  border-color: var(--border);
  background: #fafbfd;
}

.admin-user__avatar {
  display: grid;
  flex: none;
  width: 32px;
  height: 32px;
  overflow: hidden;
  place-items: center;
  border-radius: 50%;
  font-size: 12.5px;
  font-weight: 600;
  color: #fff;
  background: linear-gradient(135deg, #2f5597, #537fc4);
}

.admin-user__avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.admin-user__info {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  line-height: 1.25;
}

.admin-user__info strong {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--text);
}

.admin-user__info small {
  margin-top: 1px;
  font-size: 10px;
  color: var(--text-3);
}

.admin-user > .el-icon {
  font-size: 11px;
  color: var(--text-3);
}

.admin-content {
  flex: 1;
  width: 100%;
  max-width: 1500px;
  margin: 0 auto;
  padding: 24px 26px 42px;
}

/* ---------- 折叠（桌面端） ---------- */
@media (min-width: 861px) {
  .admin-shell.is-collapsed .admin-sidebar {
    width: 76px;
  }

  .admin-shell.is-collapsed .admin-main {
    margin-left: 76px;
  }

  .admin-shell.is-collapsed .sidebar-brand {
    padding: 0 21px;
  }

  .admin-shell.is-collapsed .sidebar-brand__text,
  .admin-shell.is-collapsed .sidebar-site-link span,
  .admin-shell.is-collapsed .sidebar-version,
  .admin-shell.is-collapsed .admin-menu :deep(.el-menu-item span) {
    display: none;
  }

  .admin-shell.is-collapsed .admin-menu :deep(.el-menu-item) {
    justify-content: center;
    padding: 0 !important;
  }

  .admin-shell.is-collapsed .admin-menu :deep(.el-menu-item .el-icon) {
    margin-right: 0;
  }

  .admin-shell.is-collapsed .sidebar-site-link {
    justify-content: center;
  }
}

/* ---------- 移动端抽屉 ---------- */
.sidebar-mask {
  position: fixed;
  inset: 0;
  z-index: 150;
  background: rgba(15, 23, 42, 0.46);
  backdrop-filter: blur(2px);
}

@media (max-width: 860px) {
  .admin-sidebar {
    width: 244px;
    transform: translateX(-100%);
    box-shadow: 0 0 40px rgba(9, 18, 34, 0.3);
  }

  .admin-sidebar.is-open {
    transform: translateX(0);
  }

  .admin-main {
    margin-left: 0;
  }

  .admin-header {
    height: 58px;
    padding: 0 14px;
  }

  .admin-content {
    padding: 18px 14px 34px;
  }

  .admin-user__info {
    display: none;
  }

  .header-site-link {
    display: none;
  }
}

@media (max-width: 640px) {
  .admin-breadcrumb :deep(.el-breadcrumb__item:not(:last-child)) {
    display: none;
  }

  .admin-breadcrumb :deep(.el-breadcrumb__separator) {
    display: none;
  }

  .admin-header__left {
    gap: 6px;
  }
}
</style>
