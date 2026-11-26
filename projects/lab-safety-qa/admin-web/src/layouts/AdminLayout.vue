<template>
  <div class="admin-shell">
    <aside class="sidebar">
      <div class="brand">
        <div class="brand-mark">
          <svg viewBox="0 0 32 32" aria-hidden="true">
            <path d="M12 4h8v3h-2v6l6.2 10.1A3 3 0 0 1 21.6 28H10.4a3 3 0 0 1-2.6-4.9L14 13V7h-2V4z" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round" />
            <path d="M11 21h10" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
            <circle cx="14.5" cy="18" r="1.2" fill="currentColor" />
            <circle cx="18" cy="23" r="0.9" fill="currentColor" />
          </svg>
        </div>
        <div>
          <div class="brand-name">实验室安全</div>
          <div class="brand-sub">知识库管理后台</div>
        </div>
      </div>

      <nav class="nav">
        <router-link v-for="item in navItems" :key="item.path" :to="item.path" class="nav-item"
          :class="{ active: isActive(item.path) }">
          <el-icon :size="18"><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </router-link>
      </nav>

      <div class="sidebar-foot">
        <div class="rag-dot"></div>
        <div>
          <div class="foot-title">本地向量索引</div>
          <div class="foot-sub">Lucene HNSW · 未写入 MySQL</div>
        </div>
      </div>
    </aside>

    <div class="main">
      <header class="topbar">
        <div class="crumb">
          <span>管理后台</span>
          <span class="slash">/</span>
          <strong>{{ route.meta.title || '工作台' }}</strong>
        </div>
        <div class="top-actions">
          <div class="system-state"><span class="state-dot"></span>系统运行正常</div>
          <el-dropdown trigger="click" @command="onCommand">
            <div class="user-chip">
              <div class="avatar">{{ userInitial }}</div>
              <div class="user-meta">
                <strong>{{ auth.user?.nickname || '管理员' }}</strong>
                <span>超级管理员</span>
              </div>
              <el-icon><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">
                  <el-icon><SwitchButton /></el-icon>退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const navItems = [
  { path: '/dashboard', label: '工作台', icon: 'DataBoard' },
  { path: '/categories', label: '分类管理', icon: 'Files' },
  { path: '/documents', label: '文档管理', icon: 'Document' },
  { path: '/qa', label: '问答记录', icon: 'ChatDotRound' },
  { path: '/users', label: '用户管理', icon: 'User' }
]

const userInitial = computed(() => (auth.user?.nickname || '管').slice(0, 1))

function isActive(path) {
  return route.path === path || (path === '/documents' && route.path.startsWith('/documents'))
}

async function onCommand(command) {
  if (command !== 'logout') return
  try {
    await ElMessageBox.confirm('退出后需重新登录，是否继续？', '退出登录', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await auth.logout()
    ElMessage.success('已退出登录')
    router.replace('/login')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.message || '退出失败')
    }
  }
}
</script>

<style scoped>
.admin-shell {
  display: flex;
  min-height: 100vh;
  background: var(--lab-bg);
}

.sidebar {
  position: fixed;
  inset: 0 auto 0 0;
  z-index: 20;
  display: flex;
  flex-direction: column;
  width: 230px;
  padding: 24px 16px 18px;
  color: #e9f4ef;
  background:
    radial-gradient(circle at 10% 0%, rgba(95, 176, 149, 0.24), transparent 38%),
    linear-gradient(175deg, #123f3c 0%, #0d2d2c 72%, #0a2423 100%);
}

.brand {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 0 7px 24px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.09);
}

.brand-mark {
  display: grid;
  width: 42px;
  height: 42px;
  color: #99d6c3;
  place-items: center;
  border: 1px solid rgba(153, 214, 195, 0.42);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.05);
}

.brand-mark svg {
  width: 27px;
  height: 27px;
}

.brand-name {
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0.6px;
}

.brand-sub {
  margin-top: 3px;
  color: #94b9ac;
  font-size: 11px;
  letter-spacing: 0.5px;
}

.nav {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding-top: 20px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 12px 13px;
  color: #b7d1c8;
  font-size: 14px;
  border-radius: 9px;
  transition: 0.18s ease;
}

.nav-item:hover {
  color: #fff;
  background: rgba(255, 255, 255, 0.07);
}

.nav-item.active {
  color: #0d2d2c;
  font-weight: 600;
  background: linear-gradient(90deg, #b9e5d5, #8fd2bd);
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.16);
}

.sidebar-foot {
  display: flex;
  gap: 9px;
  align-items: flex-start;
  margin-top: auto;
  padding: 15px 11px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.04);
}

.rag-dot {
  width: 8px;
  height: 8px;
  margin-top: 4px;
  background: #79d7a9;
  border-radius: 50%;
  box-shadow: 0 0 0 4px rgba(121, 215, 169, 0.13);
}

.foot-title {
  font-size: 11px;
  font-weight: 600;
}

.foot-sub {
  margin-top: 3px;
  color: #87aa9e;
  font-size: 10px;
  line-height: 1.5;
}

.main {
  width: calc(100% - 230px);
  margin-left: 230px;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 10;
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 66px;
  padding: 0 26px;
  background: rgba(255, 255, 255, 0.92);
  border-bottom: 1px solid var(--lab-line);
  backdrop-filter: blur(12px);
}

.crumb {
  display: flex;
  align-items: center;
  gap: 9px;
  color: #7b8b84;
  font-size: 13px;
}

.crumb strong {
  color: #293a34;
  font-weight: 600;
}

.slash {
  color: #c4d0ca;
}

.top-actions {
  display: flex;
  align-items: center;
  gap: 22px;
}

.system-state {
  display: flex;
  align-items: center;
  gap: 7px;
  color: #71837b;
  font-size: 12px;
}

.state-dot {
  width: 7px;
  height: 7px;
  background: #38a169;
  border-radius: 50%;
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 9px;
  cursor: pointer;
  outline: none;
}

.avatar {
  display: grid;
  width: 34px;
  height: 34px;
  color: #eafff8;
  font-size: 13px;
  font-weight: 600;
  background: linear-gradient(140deg, #276f61, #123f3c);
  border-radius: 10px;
  place-items: center;
}

.user-meta {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.user-meta strong {
  font-size: 13px;
  font-weight: 600;
}

.user-meta span {
  margin-top: 2px;
  color: #8b9b94;
  font-size: 10px;
}

.content {
  min-height: calc(100vh - 66px);
}

@media (max-width: 900px) {
  .sidebar {
    width: 76px;
    padding-inline: 10px;
  }

  .brand > div:last-child,
  .nav-item span,
  .sidebar-foot > div:last-child,
  .crumb span:first-child,
  .system-state,
  .user-meta {
    display: none;
  }

  .brand {
    justify-content: center;
    padding-inline: 0;
  }

  .nav-item {
    justify-content: center;
  }

  .main {
    width: calc(100% - 76px);
    margin-left: 76px;
  }
}
</style>
