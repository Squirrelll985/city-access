<template>
  <div class="layout">
    <aside class="sidebar">
      <div class="sidebar-brand">
        <div class="sidebar-logo">教</div>
        <div>
          <strong>教务综合管理</strong>
          <small>ACADEMIC ADMIN</small>
        </div>
      </div>

      <div class="sidebar-menu">
        <template v-for="group in menuGroups" :key="group.caption">
          <div class="menu-caption">{{ group.caption }}</div>
          <el-menu :default-active="activePath" router class="side-menu">
            <el-menu-item v-for="item in group.items" :key="item.path" :index="item.path">
              <el-icon><component :is="item.icon" /></el-icon>
              <span>{{ item.title }}</span>
            </el-menu-item>
          </el-menu>
        </template>
      </div>

      <div class="sidebar-foot">
        <div class="sidebar-user">
          <div class="avatar">{{ initials }}</div>
          <div>
            <b>{{ user?.displayName || user?.username || '未登录' }}</b>
            <span>@{{ user?.username }}</span>
          </div>
          <el-icon class="logout" title="退出登录" @click="handleLogout"><SwitchButton /></el-icon>
        </div>
      </div>
    </aside>

    <div class="main">
      <header class="topbar">
        <div class="topbar-left">
          <span class="page-crumb">教务管理 / <b>{{ route.meta.title }}</b></span>
        </div>
        <div class="topbar-right">
          <span class="topbar-tip">{{ today }}</span>
          <el-tooltip content="刷新数据" placement="bottom">
            <div class="topbar-icon" @click="refresh">
              <el-icon><Refresh /></el-icon>
            </div>
          </el-tooltip>
          <el-dropdown trigger="click" @command="onCommand">
            <div class="user-chip">
              <el-avatar :size="30">{{ initials }}</el-avatar>
              <div>
                <div class="name">{{ user?.displayName || user?.username }}</div>
                <div class="role">{{ roleText }}</div>
              </div>
              <el-icon><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">
                  <el-icon><User /></el-icon> 个人中心
                </el-dropdown-item>
                <el-dropdown-item command="logout" divided>
                  <el-icon><SwitchButton /></el-icon> 退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="page">
        <router-view :key="route.path + '-' + refreshTick" />
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { authApi } from '../api'
import { authState, clearAuth, roleLabel } from '../store/auth'

const route = useRoute()
const router = useRouter()
const user = computed(() => authState.user)
const activePath = computed(() => route.path)

const menuGroups = [
  {
    caption: '概览',
    items: [{ path: '/dashboard', title: '数据看板', icon: 'DataBoard' }]
  },
  {
    caption: '教务管理',
    items: [
      { path: '/students', title: '学生管理', icon: 'User' },
      { path: '/classes', title: '班级管理', icon: 'OfficeBuilding' },
      { path: '/courses', title: '课程管理', icon: 'Reading' },
      { path: '/scores', title: '成绩管理', icon: 'TrendCharts' }
    ]
  },
  {
    caption: '系统',
    items: [
      { path: '/logs', title: '操作日志', icon: 'Document' },
      { path: '/profile', title: '个人中心', icon: 'Setting' }
    ]
  }
]

const initials = computed(() => (user.value?.displayName || user.value?.username || 'U').slice(0, 1))
const roleText = computed(() => roleLabel(user.value?.role))
const today = computed(() => {
  const now = new Date()
  const week = ['日', '一', '二', '三', '四', '五', '六'][now.getDay()]
  return `${now.getFullYear()}年${now.getMonth() + 1}月${now.getDate()}日 星期${week}`
})

const refreshTick = ref(0)

function refresh() {
  refreshTick.value += 1
  ElMessage.success('已刷新数据')
}

function onCommand(command) {
  if (command === 'profile') router.push('/profile')
  if (command === 'logout') handleLogout()
}

async function handleLogout() {
  try {
    await ElMessageBox.confirm('确定要退出当前账号吗？', '退出登录', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    await authApi.logout()
  } catch {
    /* 即使接口失败也允许本地退出 */
  }
  clearAuth()
  ElMessage.success('已退出登录')
  router.replace('/login')
}
</script>
