<template>
  <div class="app-layout">
    <aside class="sidebar" aria-label="主导航">
      <div class="sidebar-logo" @click="router.push('/app')" title="返回首页公示">
        <span class="logo-mark">衣</span>
        <span class="logo-text">衣物捐赠管理</span>
      </div>

      <nav class="sidebar-nav">
        <router-link class="nav-item" to="/app" active-class="active">
          <el-icon class="nav-icon"><HomeFilled /></el-icon>
          <span class="nav-text">首页公示</span>
        </router-link>
        <router-link class="nav-item" to="/center" active-class="active">
          <el-icon class="nav-icon"><Present /></el-icon>
          <span class="nav-text">捐赠中心</span>
        </router-link>

        <template v-if="auth.role === 'USER'">
          <router-link class="nav-item" to="/user/donate" active-class="active">
            <el-icon class="nav-icon"><Goods /></el-icon>
            <span class="nav-text">我要捐赠</span>
          </router-link>
          <router-link class="nav-item" to="/user/mine" active-class="active">
            <el-icon class="nav-icon"><Document /></el-icon>
            <span class="nav-text">我的捐赠</span>
          </router-link>
        </template>

        <template v-if="auth.role === 'RECIPIENT'">
          <router-link class="nav-item" to="/recipient/mine" active-class="active">
            <el-icon class="nav-icon"><Document /></el-icon>
            <span class="nav-text">我的需求</span>
          </router-link>
          <router-link class="nav-item" to="/recipient/demand" active-class="active">
            <el-icon class="nav-icon"><EditPen /></el-icon>
            <span class="nav-text">发布需求</span>
          </router-link>
        </template>

        <router-link class="nav-item" to="/feedback" active-class="active">
          <el-icon class="nav-icon"><ChatDotRound /></el-icon>
          <span class="nav-text">反馈管理</span>
        </router-link>
        <router-link class="nav-item" to="/user/profile" active-class="active">
          <el-icon class="nav-icon"><User /></el-icon>
          <span class="nav-text">个人中心</span>
        </router-link>
      </nav>

      <button type="button" class="logout" @click="logout">
        <el-icon class="nav-icon"><SwitchButton /></el-icon>
        <span class="nav-text">退出登录</span>
      </button>
    </aside>

    <div class="main-wrapper">
      <header class="top-header">
        <div class="header-spacer"></div>
        <div class="user-profile">
          <el-avatar class="user-avatar" :size="42" :src="avatarSrc">
            {{ userInitial }}
          </el-avatar>
          <div class="user-meta">
            <div class="user-name">{{ displayName }}</div>
            <div class="user-role">{{ roleLabel }}</div>
          </div>
        </div>
      </header>

      <main class="main-content">
        <h1 class="page-title">{{ pageTitle }}</h1>
        <div class="page-body">
          <router-view v-slot="{ Component }">
            <transition name="fade" mode="out-in">
              <component :is="Component" />
            </transition>
          </router-view>
        </div>
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import {
  HomeFilled,
  Present,
  Goods,
  Document,
  ChatDotRound,
  User,
  SwitchButton,
  EditPen,
} from '@element-plus/icons-vue';
import { useAuthStore } from '../stores/auth';

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();

const displayName = computed(
  () => auth.user?.nickname || auth.user?.realName || auth.user?.username || '用户'
);

const avatarSrc = computed(() => {
  const u = auth.user?.avatarUrl;
  if (!u) return undefined;
  return u;
});

const userInitial = computed(() => {
  const n = displayName.value;
  if (!n) return '?';
  return String(n).slice(0, 1).toUpperCase();
});

const roleLabel = computed(() => {
  const m = { ADMIN: '管理员', USER: '普通用户', RECIPIENT: '受赠机构' };
  return m[auth.role] || auth.role;
});

const pageTitle = computed(() => route.meta?.title || '首页');

function logout() {
  auth.logout();
  router.push('/login');
}
</script>

<style scoped>
.app-layout {
  --sidebar-width: 230px;
  min-height: 100vh;
  background: #f5f8fc;
}

.sidebar {
  position: fixed;
  top: 0;
  left: 0;
  z-index: 100;
  width: var(--sidebar-width);
  height: 100vh;
  display: flex;
  flex-direction: column;
  color: #fff;
  background: linear-gradient(
    180deg,
    #10264a 0%,
    #163867 55%,
    #1b477d 100%
  );
  box-shadow: 6px 0 24px rgba(16, 38, 74, 0.16);
}

.sidebar-logo {
  height: 80px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 20px;
  cursor: pointer;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.logo-mark {
  width: 40px;
  height: 40px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 10px;
  background: linear-gradient(135deg, #409eff, #2468e8);
  box-shadow: 0 8px 18px rgba(36, 104, 232, 0.32);
  font-size: 19px;
  font-weight: 800;
  color: #fff;
}

.logo-text {
  font-size: 18px;
  font-weight: 700;
  white-space: nowrap;
  letter-spacing: 0.01em;
}

.sidebar-nav {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 14px 0;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 14px;
  height: 48px;
  margin: 4px 14px;
  padding: 0 16px;
  border-radius: 8px;
  color: rgba(255, 255, 255, 0.8);
  font-size: 15px;
  text-decoration: none;
  transition: background 0.2s ease, color 0.2s ease, box-shadow 0.2s ease;
}

.nav-item:hover {
  background: rgba(255, 255, 255, 0.08);
  color: #fff;
}

.nav-item.active {
  background: linear-gradient(90deg, rgba(56, 139, 253, 0.95), rgba(48, 117, 220, 0.9));
  color: #fff;
  box-shadow: 0 6px 18px rgba(43, 116, 220, 0.3);
}

.nav-icon {
  width: 20px;
  height: 20px;
  flex-shrink: 0;
  font-size: 20px;
}

.nav-text {
  white-space: nowrap;
}

.logout {
  margin: auto 14px 16px;
  height: 48px;
  padding: 0 16px;
  display: flex;
  align-items: center;
  gap: 14px;
  border: 0;
  border-radius: 8px;
  background: transparent;
  color: rgba(255, 255, 255, 0.85);
  font-size: 15px;
  cursor: pointer;
  transition: background 0.2s ease, color 0.2s ease;
}

.logout:hover {
  background: rgba(255, 80, 80, 0.12);
  color: #ffcccc;
}

.main-wrapper {
  width: calc(100% - var(--sidebar-width));
  min-height: 100vh;
  margin-left: var(--sidebar-width);
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
}

.top-header {
  position: sticky;
  top: 0;
  z-index: 90;
  height: 72px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  padding: 0 32px;
  background: rgba(255, 255, 255, 0.96);
  border-bottom: 1px solid #eef1f6;
}

.user-profile {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-avatar {
  flex-shrink: 0;
  background: #e8f0ff;
  color: #2468e8;
  font-weight: 700;
}

.user-meta {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.user-name {
  max-width: 160px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 14px;
  font-weight: 600;
  line-height: 1.2;
  color: #25324b;
}

.user-role {
  font-size: 12px;
  line-height: 1.2;
  color: #8492a6;
}

.main-content {
  flex: 1;
  min-width: 0;
  padding: 28px 32px 40px;
  background: linear-gradient(135deg, #f6f9ff 0%, #eef5ff 100%);
}

.page-title {
  margin: 0 0 20px;
  font-size: 26px;
  font-weight: 700;
  line-height: 1.25;
  color: #17233d;
}

.page-body {
  min-width: 0;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.14s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

@media (max-width: 1199px) {
  .app-layout {
    --sidebar-width: 200px;
  }
}

@media (max-width: 767px) {
  .app-layout {
    --sidebar-width: 72px;
  }

  .sidebar-logo {
    justify-content: center;
    padding: 0;
  }

  .logo-text,
  .nav-text,
  .logout .nav-text {
    display: none;
  }

  .sidebar-nav {
    padding: 14px 0;
  }

  .nav-item,
  .logout {
    justify-content: center;
    gap: 0;
    margin-left: 10px;
    margin-right: 10px;
    padding: 0;
  }

  .top-header {
    height: 64px;
    padding: 0 14px;
  }

  .user-name {
    max-width: 96px;
  }

  .main-content {
    padding: 20px 16px 28px;
  }

  .page-title {
    font-size: 22px;
  }
}
</style>
