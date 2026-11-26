<template>
  <div class="admin-shell">
    <aside class="sidebar" :class="{ collapsed }">
      <div class="brand">
        <div class="brand-mark">🐾</div>
        <div v-show="!collapsed" class="brand-text">
          <strong>喵趣 · 管理后台</strong>
          <span>PET CAT ADMIN</span>
        </div>
      </div>

      <el-menu
        :default-active="activeMenu"
        :collapse="collapsed"
        :collapse-transition="false"
        class="side-menu"
        :class="{ 'is-collapsed': collapsed }"
        router
      >
        <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <template #title>{{ item.title }}</template>
        </el-menu-item>
      </el-menu>

      <div v-show="!collapsed" class="side-foot">
        <p>喵趣宠物猫综合服务平台</p>
        <span>运营管理端 v1.0</span>
      </div>
    </aside>

    <div class="main" :class="{ collapsed }">
      <header class="topbar">
        <div class="topbar-left">
          <button class="icon-btn" :title="collapsed ? '展开菜单' : '收起菜单'" @click="collapsed = !collapsed">
            <el-icon><Expand v-if="collapsed" /><Fold v-else /></el-icon>
          </button>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item>管理后台</el-breadcrumb-item>
            <el-breadcrumb-item>{{ route.meta.title || '数据看板' }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>

        <div class="topbar-right">
          <button class="icon-btn" title="刷新当前页" @click="refreshPage">
            <el-icon><Refresh /></el-icon>
          </button>
          <span class="divider"></span>
          <el-dropdown trigger="click" @command="handleCommand">
            <div class="admin-chip">
              <img v-if="store.admin?.avatar" :src="store.admin.avatar" class="avatar" alt="" />
              <div v-else class="avatar avatar-text">{{ store.initial }}</div>
              <div class="chip-text">
                <strong>{{ store.adminName }}</strong>
                <span>{{ store.admin?.role || '平台管理员' }}</span>
              </div>
              <el-icon class="arrow"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">账号设置</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="content">
        <router-view :key="viewKey" />
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowDown,
  ChatDotRound,
  DataBoard,
  DocumentChecked,
  Expand,
  Fold,
  Goods,
  Picture,
  Refresh,
  Service,
  Setting,
  Sunny,
  Tickets,
  User
} from '@element-plus/icons-vue'
import { getProfile } from '../api'
import { useAdminStore } from '../store/admin'

defineOptions({ name: 'AdminLayout' })

const route = useRoute()
const router = useRouter()
const store = useAdminStore()

const collapsed = ref(false)
const viewKey = ref(0)

const menus = [
  { path: '/dashboard', title: '数据看板', icon: DataBoard },
  { path: '/cats', title: '猫咪档案', icon: Sunny },
  { path: '/adoptions', title: '领养审核', icon: DocumentChecked },
  { path: '/products', title: '商品管理', icon: Goods },
  { path: '/orders', title: '订单管理', icon: Tickets },
  { path: '/services', title: '服务与预约', icon: Service },
  { path: '/community', title: '社区管理', icon: ChatDotRound },
  { path: '/users', title: '用户管理', icon: User },
  { path: '/content', title: '内容维护', icon: Picture },
  { path: '/profile', title: '账号设置', icon: Setting }
]

const activeMenu = computed(() => route.path)

function refreshPage() {
  viewKey.value += 1
}

async function handleCommand(command) {
  if (command === 'profile') {
    router.push('/profile')
    return
  }
  if (command === 'logout') {
    try {
      await ElMessageBox.confirm('退出后需要重新输入账号和密码才能进入后台。', '退出登录', {
        confirmButtonText: '退出登录',
        cancelButtonText: '取消',
        type: 'warning'
      })
      store.logout()
      ElMessage.success('已退出登录')
      router.replace('/login')
    } catch (e) {
      /* 用户取消 */
    }
  }
}

onMounted(async () => {
  try {
    const res = await getProfile()
    if (res.data) {
      store.setAdmin(res.data)
    }
  } catch (e) {
    /* 令牌失效时由拦截器统一处理 */
  }
})
</script>

<style scoped>
.admin-shell {
  display: flex;
  min-height: 100vh;
  background: var(--bg);
}

/* ---------------- 侧栏 ---------------- */
.sidebar {
  position: fixed;
  top: 0;
  left: 0;
  bottom: 0;
  z-index: 20;
  display: flex;
  flex-direction: column;
  width: 232px;
  flex: 0 0 232px;
  background: #201d19;
  transition: width 0.2s ease;
  overflow: hidden;
}

.sidebar.collapsed {
  width: 64px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 20px 18px 18px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.07);
  white-space: nowrap;
}

.brand-mark {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  flex: 0 0 34px;
  border-radius: 10px;
  background: rgba(232, 112, 58, 0.16);
  font-size: 17px;
}

.brand-text {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.brand-text strong {
  color: #f6f1e9;
  font-size: 14.5px;
  font-weight: 700;
  letter-spacing: 0.4px;
}

.brand-text span {
  color: rgba(255, 255, 255, 0.32);
  font-size: 9.5px;
  letter-spacing: 2px;
}

.side-menu {
  flex: 1;
  padding: 12px 10px;
  border-right: none;
  background: transparent;
  overflow-y: auto;
}

.side-menu::-webkit-scrollbar {
  width: 0;
}

.side-menu.is-collapsed {
  padding: 12px 8px;
}

.side-menu :deep(.el-menu-item) {
  position: relative;
  height: 44px;
  line-height: 44px;
  margin-bottom: 4px;
  padding-left: 12px !important;
  border-radius: 9px;
  color: rgba(255, 255, 255, 0.66);
  font-size: 13.5px;
}

.side-menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.05);
  color: #fff;
}

.side-menu :deep(.el-menu-item.is-active) {
  background: rgba(232, 112, 58, 0.14);
  color: var(--orange);
  font-weight: 700;
}

.side-menu :deep(.el-menu-item.is-active::before) {
  content: '';
  position: absolute;
  left: -8px;
  top: 50%;
  width: 3px;
  height: 20px;
  border-radius: 0 3px 3px 0;
  background: var(--orange);
  transform: translateY(-50%);
}

.side-menu :deep(.el-menu-item .el-icon) {
  width: 16px;
  margin-right: 10px;
  font-size: 16px;
}

.side-menu.is-collapsed :deep(.el-menu-item) {
  justify-content: center;
  padding: 0 !important;
}

.side-menu.is-collapsed :deep(.el-menu-item .el-icon) {
  margin-right: 0;
}

.side-menu.is-collapsed :deep(.el-menu-item.is-active::before) {
  left: -8px;
}

.side-foot {
  padding: 14px 20px 18px;
  border-top: 1px solid rgba(255, 255, 255, 0.07);
  white-space: nowrap;
}

.side-foot p {
  margin: 0 0 4px;
  color: rgba(255, 255, 255, 0.42);
  font-size: 11.5px;
}

.side-foot span {
  color: rgba(255, 255, 255, 0.22);
  font-size: 10.5px;
  letter-spacing: 0.6px;
}

/* ---------------- 主区 ---------------- */
.main {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-width: 0;
  min-height: 100vh;
  margin-left: 232px;
  transition: margin-left 0.2s ease;
}

.main.collapsed {
  margin-left: 64px;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 10;
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 64px;
  padding: 0 22px;
  background: #fff;
  border-bottom: 1px solid var(--line);
}

.topbar-left,
.topbar-right {
  display: flex;
  align-items: center;
  gap: 14px;
}

.topbar-left :deep(.el-breadcrumb__inner) {
  color: var(--ink-3);
  font-size: 13px;
}

.topbar-left :deep(.el-breadcrumb__item:last-child .el-breadcrumb__inner) {
  color: var(--ink);
  font-weight: 600;
}

.topbar-left :deep(.el-breadcrumb__separator) {
  color: var(--ink-4);
}

.icon-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border: 1px solid transparent;
  border-radius: 9px;
  background: transparent;
  color: var(--ink-3);
  font-size: 16px;
  cursor: pointer;
  transition: all 0.18s;
}

.icon-btn:hover {
  background: #faf7f2;
  border-color: var(--line);
  color: var(--ink);
}

.divider {
  width: 1px;
  height: 22px;
  background: var(--line);
}

.admin-chip {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 4px 10px 4px 4px;
  border-radius: 22px;
  cursor: pointer;
  outline: none;
  transition: background 0.18s;
}

.admin-chip:hover {
  background: #faf7f2;
}

.avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  object-fit: cover;
  background: var(--orange-l);
  flex: 0 0 32px;
}

.avatar-text {
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--orange-d);
  font-size: 13px;
  font-weight: 700;
}

.chip-text {
  display: flex;
  flex-direction: column;
  gap: 1px;
  line-height: 1.25;
}

.chip-text strong {
  color: var(--ink);
  font-size: 13px;
  font-weight: 600;
}

.chip-text span {
  color: var(--ink-4);
  font-size: 11px;
}

.arrow {
  color: var(--ink-4);
  font-size: 12px;
}

.content {
  flex: 1;
  padding: 22px;
  min-width: 0;
}
</style>
