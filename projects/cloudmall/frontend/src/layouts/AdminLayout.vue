<template>
  <el-container class="admin-shell">
    <el-aside width="220px" class="aside">
      <div class="brand">
        <span class="brand-mark">云</span>
        <span>云选商城后台</span>
      </div>
      <el-menu :default-active="route.path" router background-color="#1f2d3d" text-color="#bfcbd9"
               active-text-color="#ffd04b" class="menu">
        <el-menu-item index="/admin/dashboard">
          <el-icon><DataLine /></el-icon><span>数据看板</span>
        </el-menu-item>
        <el-menu-item index="/admin/products">
          <el-icon><Goods /></el-icon><span>商品管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/categories">
          <el-icon><Menu /></el-icon><span>分类管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/orders">
          <el-icon><List /></el-icon><span>订单管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/marketing">
          <el-icon><Present /></el-icon><span>营销运营</span>
        </el-menu-item>
        <el-menu-item v-if="userStore.isAdmin" index="/admin/users">
          <el-icon><UserFilled /></el-icon><span>会员与权限</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="admin-header">
        <div class="page-title">{{ pageTitle }}</div>
        <div class="header-right">
          <el-tag size="small" effect="plain">{{ roleText }}</el-tag>
          <el-dropdown @command="onCommand">
            <span class="user-entry">
              <el-avatar :size="28" :src="userStore.user?.avatar || ''">{{ userStore.displayName.slice(0, 1) }}</el-avatar>
              <span>{{ userStore.displayName }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="mall">返回商城前台</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      <el-main class="admin-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../stores/user'
import { ROLE_TEXT } from '../utils/constants'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const titles = {
  '/admin/dashboard': '数据看板',
  '/admin/products': '商品管理',
  '/admin/categories': '分类管理',
  '/admin/orders': '订单管理',
  '/admin/marketing': '营销运营',
  '/admin/users': '会员与权限'
}

const pageTitle = computed(() => titles[route.path] || '管理后台')
const roleText = computed(() => ROLE_TEXT[userStore.user?.role] || '')

function onCommand(command) {
  if (command === 'logout') {
    userStore.logout()
    ElMessage.success('已退出登录')
    router.push('/admin/login')
  } else if (command === 'mall') {
    router.push('/')
  }
}
</script>

<style scoped>
.admin-shell {
  min-height: 100vh;
}

.aside {
  background: #1f2d3d;
  min-height: 100vh;
}

.brand {
  height: 64px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 18px;
  color: #fff;
  font-weight: 700;
  font-size: 16px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.brand-mark {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  background: linear-gradient(135deg, #ff6a3d, #e4393c);
  display: flex;
  align-items: center;
  justify-content: center;
}

.menu {
  border-right: none;
}

.admin-header {
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 1px 8px rgba(31, 45, 61, 0.06);
  z-index: 5;
}

.page-title {
  font-size: 17px;
  font-weight: 600;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 14px;
}

.user-entry {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  font-size: 14px;
}

.admin-main {
  background: #f5f6f8;
  padding: 18px;
}
</style>
