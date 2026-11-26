<template>
  <header class="navbar">
    <div class="nav-left">
      <button class="icon-btn" type="button" :title="isMobile ? '菜单' : '折叠菜单'" @click="emit('toggle')">
        <el-icon>
          <Expand v-if="collapse" />
          <Fold v-else />
        </el-icon>
      </button>

      <el-breadcrumb separator="/" class="crumb">
        <el-breadcrumb-item :to="{ path: '/dashboard' }">首页</el-breadcrumb-item>
        <el-breadcrumb-item v-if="currentTitle">{{ currentTitle }}</el-breadcrumb-item>
      </el-breadcrumb>
    </div>

    <div class="nav-right">
      <el-tooltip content="消息中心" placement="bottom">
        <button class="icon-btn" type="button" @click="goNotices">
          <el-badge :value="unread" :hidden="!unread" :max="99" class="bell-badge">
            <el-icon><Bell /></el-icon>
          </el-badge>
        </button>
      </el-tooltip>

      <div class="divider"></div>

      <el-dropdown trigger="click" @command="onCommand">
        <div class="user-chip">
          <el-avatar :size="34" :src="userStore.avatar || undefined" class="avatar">
            {{ avatarText(userStore.displayName) }}
          </el-avatar>
          <div class="user-meta">
            <div class="user-name">{{ userStore.displayName }}</div>
            <div class="user-role">{{ roleLabel(userStore.role) }}</div>
          </div>
          <el-icon class="caret"><ArrowDown /></el-icon>
        </div>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="profile">
              <el-icon><User /></el-icon>个人中心
            </el-dropdown-item>
            <el-dropdown-item command="notices">
              <el-icon><Bell /></el-icon>我的消息
            </el-dropdown-item>
            <el-dropdown-item divided command="logout">
              <el-icon><SwitchButton /></el-icon>退出登录
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </header>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getUnreadCount } from '@/api/notice'
import { resetRouter } from '@/router'
import { avatarText } from '@/utils/format'
import { roleLabel } from '@/utils/dict'

defineProps({
  collapse: { type: Boolean, default: false },
  isMobile: { type: Boolean, default: false }
})

const emit = defineEmits(['toggle'])

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const unread = ref(0)
let timer = null

const currentTitle = computed(() => route.meta?.title || '')

async function loadUnread() {
  if (!userStore.token) return
  try {
    const data = await getUnreadCount()
    unread.value = typeof data === 'number' ? data : data?.count || 0
  } catch (e) {
    unread.value = 0
  }
}

function handleNoticesChanged() {
  loadUnread()
}

function goNotices() {
  router.push('/notices')
}

async function onCommand(command) {
  if (command === 'profile') {
    router.push('/profile')
    return
  }
  if (command === 'notices') {
    router.push('/notices')
    return
  }
  if (command === 'logout') {
    try {
      await ElMessageBox.confirm('确定要退出当前账号吗？', '退出登录', {
        confirmButtonText: '退出',
        cancelButtonText: '取消',
        type: 'warning'
      })
    } catch (e) {
      return
    }
    userStore.logout()
    resetRouter()
    ElMessage.success('已安全退出')
    router.replace('/login')
  }
}

onMounted(() => {
  loadUnread()
  timer = setInterval(loadUnread, 30000)
  window.addEventListener('notices:changed', handleNoticesChanged)
})

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
  window.removeEventListener('notices:changed', handleNoticesChanged)
})
</script>

<style scoped>
.navbar {
  height: 64px;
  flex-shrink: 0;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(8px);
  border-bottom: 1px solid var(--border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 0 22px;
  position: sticky;
  top: 0;
  z-index: 15;
}

.nav-left {
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 0;
}

.icon-btn {
  width: 36px;
  height: 36px;
  border-radius: 8px;
  border: 1px solid transparent;
  background: transparent;
  color: #55637a;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  transition: all 0.18s ease;
}

.icon-btn:hover {
  background: #f3f7ff;
  color: var(--brand);
  border-color: #e2ecff;
}

.crumb {
  font-size: 13px;
}

.crumb :deep(.el-breadcrumb__inner) {
  color: var(--text-muted);
  font-weight: 400;
}

.crumb :deep(.el-breadcrumb__item:last-child .el-breadcrumb__inner) {
  color: var(--text);
  font-weight: 600;
}

.nav-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.bell-badge :deep(.el-badge__content) {
  border: 2px solid #fff;
  top: 2px;
  right: 6px;
}

.divider {
  width: 1px;
  height: 22px;
  background: var(--border);
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 4px 8px 4px 4px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.18s ease;
}

.user-chip:hover {
  background: #f4f8ff;
}

.avatar {
  background: linear-gradient(135deg, #2f6bff, #6b96ff);
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  flex-shrink: 0;
}

.user-meta {
  line-height: 1.25;
  min-width: 0;
}

.user-name {
  font-size: 13px;
  font-weight: 600;
  color: #22314a;
  max-width: 110px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.user-role {
  font-size: 11px;
  color: var(--text-muted);
}

.caret {
  color: #9aa7b8;
  font-size: 12px;
}

@media (max-width: 768px) {
  .navbar {
    padding: 0 12px;
  }
  .user-meta,
  .divider {
    display: none;
  }
  .crumb :deep(.el-breadcrumb__item:first-child) {
    display: none;
  }
}
</style>
