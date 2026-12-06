<template>
  <el-container class="layout">
    <el-aside width="232px" class="aside">
      <div class="brand">
        <span class="brand-icon">◈</span>
        <div class="brand-text">
          <span class="brand-title">材料实验平台</span>
          <span class="brand-sub">数据 · 分析 · 审核</span>
        </div>
      </div>
      <el-scrollbar class="menu-scroll">
        <el-menu
          :default-active="route.path"
          router
          class="side-menu"
          background-color="transparent"
          text-color="rgba(226, 232, 240, 0.88)"
          active-text-color="#5eead4"
        >
          <el-menu-item index="/dashboard">
            <el-icon><House /></el-icon>
            <span>工作台</span>
          </el-menu-item>
          <el-menu-item index="/profile">
            <el-icon><User /></el-icon>
            <span>个人中心</span>
          </el-menu-item>
          <template v-if="store.hasRole('EXPERIMENTER')">
            <div class="menu-group">实验人员</div>
            <el-menu-item index="/projects">
              <el-icon><FolderOpened /></el-icon>
              <span>实验项目</span>
            </el-menu-item>
            <el-menu-item index="/reports">
              <el-icon><Document /></el-icon>
              <span>实验报告</span>
            </el-menu-item>
          </template>
          <template v-if="store.hasRole('AUDITOR')">
            <div class="menu-group">审核</div>
            <el-menu-item index="/audit/projects">
              <el-icon><CircleCheck /></el-icon>
              <span>待审项目</span>
            </el-menu-item>
            <el-menu-item index="/audit/reports">
              <el-icon><Reading /></el-icon>
              <span>待审报告</span>
            </el-menu-item>
            <el-menu-item index="/audit/stats">
              <el-icon><DataAnalysis /></el-icon>
              <span>审核统计</span>
            </el-menu-item>
          </template>
          <template v-if="store.hasRole('ADMIN')">
            <div class="menu-group">系统管理</div>
            <el-menu-item index="/admin/dashboard">
              <el-icon><PieChart /></el-icon>
              <span>数据看板</span>
            </el-menu-item>
            <el-menu-item index="/admin/users">
              <el-icon><UserFilled /></el-icon>
              <span>用户管理</span>
            </el-menu-item>
            <el-menu-item index="/admin/types">
              <el-icon><Setting /></el-icon>
              <span>实验类型</span>
            </el-menu-item>
            <el-menu-item index="/admin/backup">
              <el-icon><FolderAdd /></el-icon>
              <span>数据备份</span>
            </el-menu-item>
            <el-menu-item index="/admin/logs">
              <el-icon><List /></el-icon>
              <span>系统日志</span>
            </el-menu-item>
          </template>
        </el-menu>
      </el-scrollbar>
      <div class="aside-foot">
        <span class="ver">v1.0</span>
      </div>
    </el-aside>
    <el-container class="right">
      <el-header class="header">
        <div class="header-left">
          <span class="page-crumb">{{ crumb }}</span>
        </div>
        <div class="header-user">
          <el-tag size="small" effect="plain" type="info" class="role-tag">{{ roleLabel }}</el-tag>
          <span class="name">{{ store.profile?.realName || store.profile?.username }}</span>
          <el-button type="primary" link @click="logout">
            <el-icon class="logout-ic"><SwitchButton /></el-icon>
            退出
          </el-button>
        </div>
      </el-header>
      <el-main class="main">
        <div class="main-inner">
          <router-view v-slot="{ Component }">
            <transition name="fade" mode="out-in">
              <component :is="Component" />
            </transition>
          </router-view>
        </div>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import {
  House,
  User,
  FolderOpened,
  Document,
  CircleCheck,
  Reading,
  DataAnalysis,
  UserFilled,
  Setting,
  FolderAdd,
  List,
  SwitchButton,
  PieChart
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const crumb = computed(() => {
  const m = {
    '/dashboard': '工作台',
    '/profile': '个人中心',
    '/projects': '实验项目',
    '/reports': '实验报告',
    '/audit/projects': '待审项目',
    '/audit/reports': '待审报告',
    '/audit/stats': '审核统计',
    '/admin/dashboard': '数据看板',
    '/admin/users': '用户管理',
    '/admin/types': '实验类型',
    '/admin/backup': '数据备份',
    '/admin/logs': '系统日志'
  }
  return m[route.path] || '材料实验数据平台'
})

const roleLabel = computed(() => {
  const r = store.roles || []
  if (r.includes('ADMIN')) return '管理员'
  if (r.includes('AUDITOR')) return '审核员'
  if (r.includes('EXPERIMENTER')) return '实验人员'
  return '用户'
})

function logout() {
  store.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout {
  height: 100vh;
  overflow: hidden;
}

.aside {
  display: flex;
  flex-direction: column;
  background: linear-gradient(180deg, #0f172a 0%, #134e4a 55%, #0f766e 100%);
  box-shadow: 4px 0 24px rgba(15, 23, 42, 0.15);
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 20px 16px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.brand-icon {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(94, 234, 212, 0.2);
  border-radius: 10px;
  color: #5eead4;
  font-size: 18px;
}

.brand-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.brand-title {
  font-weight: 700;
  font-size: 15px;
  color: #f8fafc;
  letter-spacing: 0.02em;
}

.brand-sub {
  font-size: 11px;
  color: rgba(148, 163, 184, 0.95);
}

.menu-scroll {
  flex: 1;
  padding: 8px 0 12px;
}

.menu-scroll :deep(.el-scrollbar__view) {
  padding: 0 8px;
}

.side-menu {
  border-right: none !important;
}

.menu-group {
  font-size: 11px;
  text-transform: uppercase;
  letter-spacing: 0.12em;
  color: rgba(148, 163, 184, 0.65);
  padding: 16px 12px 8px 12px;
}

.side-menu .el-menu-item {
  border-radius: 8px;
  margin: 2px 0;
  height: 44px;
}

.side-menu .el-menu-item:hover {
  background: rgba(255, 255, 255, 0.06) !important;
}

.aside-foot {
  padding: 12px 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
}

.ver {
  font-size: 11px;
  color: rgba(148, 163, 184, 0.5);
}

.right {
  flex: 1;
  min-width: 0;
  background: linear-gradient(165deg, #ecfdf5 0%, #f0f9ff 35%, #f8fafc 70%);
}

.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 56px !important;
  padding: 0 24px !important;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid rgba(15, 23, 42, 0.06);
}

.page-crumb {
  font-weight: 600;
  font-size: 16px;
  color: #0f172a;
}

.header-user {
  display: flex;
  align-items: center;
  gap: 12px;
}

.role-tag {
  border-color: rgba(13, 148, 136, 0.35);
  color: var(--mp-primary-dark) !important;
}

.name {
  font-size: 14px;
  color: #475569;
}

.logout-ic {
  margin-right: 4px;
  vertical-align: middle;
}

.main {
  padding: 20px 24px 28px !important;
  overflow: auto;
  min-height: calc(100vh - 56px);
}

.main-inner {
  max-width: 1320px;
  margin: 0 auto;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.15s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
