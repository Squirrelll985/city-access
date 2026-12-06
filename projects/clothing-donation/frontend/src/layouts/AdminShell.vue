<template>
  <div class="admin-layout">
    <aside class="admin-sidebar" aria-label="管理员导航">
      <div class="sidebar-brand" @click="go('/admin/dashboard')" title="返回首页">
        <span class="brand-logo">衣</span>
        <span class="brand-text">衣物捐赠管理系统</span>
      </div>

      <nav class="sidebar-nav">
        <router-link
          v-for="item in menuItems"
          :key="item.to"
          class="sidebar-item"
          :to="item.to"
          active-class="active"
        >
          <el-icon class="item-icon"><component :is="item.icon" /></el-icon>
          <span class="item-text">{{ item.label }}</span>
        </router-link>
      </nav>

      <div class="sidebar-footer">
        <button type="button" class="logout-item" @click="logout">
          <el-icon class="item-icon"><SwitchButton /></el-icon>
          <span class="item-text">退出登录</span>
        </button>
      </div>
    </aside>

    <section class="admin-main">
      <header class="admin-topbar">
        <div class="topbar-title">{{ pageTitle }}</div>
        <div class="admin-user">
          <el-avatar class="user-avatar" :size="42" :src="avatarSrc">
            {{ userInitial }}
          </el-avatar>
          <div class="user-meta">
            <div class="user-name">{{ nick }}</div>
            <div class="user-role">管理员</div>
          </div>
        </div>
      </header>

      <main class="admin-content">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </section>
  </div>
</template>

<script setup>
import { computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import {
  HomeFilled,
  Picture,
  User,
  UserFilled,
  OfficeBuilding,
  Setting,
  Goods,
  Location,
  Document,
  Van,
  Tickets,
  Connection,
  ChatDotRound,
  Present,
  Coin,
  Bell,
  SwitchButton,
} from '@element-plus/icons-vue';
import { useAuthStore } from '../stores/auth';

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();

const menuItems = [
  { to: '/admin/dashboard', label: '首页', icon: HomeFilled },
  { to: '/admin/center', label: '捐赠中心', icon: Picture },
  { to: '/admin/users', label: '用户管理', icon: UserFilled },
  { to: '/admin/recipients', label: '受赠方管理', icon: OfficeBuilding },
  { to: '/admin/sys-settings', label: '系统设置', icon: Setting },
  { to: '/admin/clothing-types', label: '衣物类型管理', icon: Goods },
  { to: '/admin/points', label: '捐赠点位管理', icon: Location },
  { to: '/admin/donations', label: '捐赠记录管理', icon: Document },
  { to: '/admin/dest', label: '衣物流转管理', icon: Van },
  { to: '/admin/demands', label: '需求管理', icon: Tickets },
  { to: '/admin/match', label: '供需匹配管理', icon: Connection },
  { to: '/admin/feedback', label: '捐赠反馈管理', icon: ChatDotRound },
  { to: '/admin/redeem-items', label: '积分礼品管理', icon: Present },
  { to: '/admin/redeem-records', label: '积分兑换记录', icon: Coin },
  { to: '/admin/notices', label: '信息公示', icon: Bell },
  { to: '/admin/profile', label: '个人中心', icon: User },
];

const nick = computed(
  () => auth.user?.nickname || auth.user?.realName || auth.user?.username || '管理员'
);

const avatarSrc = computed(() => {
  const u = auth.user?.avatarUrl;
  if (!u) return undefined;
  return u;
});

const userInitial = computed(() => {
  const n = nick.value;
  if (!n) return '管';
  return String(n).slice(0, 1).toUpperCase();
});

const pageTitle = computed(() => route.meta?.title || '首页');

function go(path) {
  router.push(path);
}

function logout() {
  auth.logout();
  router.push('/login');
}
</script>

<style scoped>
.admin-layout {
  width: 100%;
  min-height: 100vh;
  display: flex;
  overflow: hidden;
  background: #f5f7fb;
}

.admin-sidebar {
  position: fixed;
  left: 0;
  top: 0;
  z-index: 100;
  width: 238px;
  min-width: 238px;
  height: 100vh;
  display: flex;
  flex-direction: column;
  color: #fff;
  background: linear-gradient(
    180deg,
    #10264b 0%,
    #173b6d 60%,
    #1c477d 100%
  );
  box-shadow: 6px 0 24px rgba(16, 38, 75, 0.16);
}

.sidebar-brand {
  height: 78px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 18px;
  cursor: pointer;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.brand-logo {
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

.brand-text {
  font-size: 17px;
  font-weight: 700;
  white-space: nowrap;
  letter-spacing: 0.01em;
}

.sidebar-nav {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 12px 10px;
  scrollbar-width: none;
}

.sidebar-nav::-webkit-scrollbar {
  display: none;
}

.sidebar-item {
  display: flex;
  align-items: center;
  gap: 12px;
  height: 44px;
  margin: 3px 4px;
  padding: 0 14px;
  border-radius: 9px;
  color: rgba(255, 255, 255, 0.82);
  font-size: 14px;
  text-decoration: none;
  transition: background 0.2s ease, color 0.2s ease, box-shadow 0.2s ease;
}

.sidebar-item,
.sidebar-item:visited {
  color: rgba(255, 255, 255, 0.82);
}

.sidebar-item:hover {
  background: rgba(255, 255, 255, 0.08);
  color: #fff;
}

.sidebar-item.active,
.sidebar-item.router-link-active {
  background: linear-gradient(90deg, #367dea, #2867d8);
  color: #fff;
  box-shadow: 0 6px 18px rgba(29, 103, 218, 0.28);
}

.item-icon {
  width: 19px;
  height: 19px;
  flex-shrink: 0;
  font-size: 19px;
}

.item-text {
  white-space: nowrap;
}

.sidebar-footer {
  flex-shrink: 0;
  padding: 14px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.logout-item {
  width: 100%;
  height: 44px;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 14px;
  border: 0;
  border-radius: 9px;
  background: transparent;
  color: rgba(255, 255, 255, 0.85);
  font-size: 14px;
  cursor: pointer;
  transition: background 0.2s ease, color 0.2s ease;
}

.logout-item:hover {
  background: rgba(255, 80, 80, 0.1);
  color: #ffbcbc;
}

.admin-main {
  width: calc(100% - 238px);
  min-height: 100vh;
  margin-left: 238px;
  display: flex;
  flex-direction: column;
  background: #f5f7fb;
  box-sizing: border-box;
}

.admin-topbar {
  height: 72px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 26px;
  box-sizing: border-box;
  position: sticky;
  top: 0;
  z-index: 50;
  background: #fff;
  border-bottom: 1px solid #edf1f6;
}

.topbar-title {
  font-size: 24px;
  font-weight: 700;
  color: #17233d;
}

.admin-user {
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
  color: #8a97aa;
}

.admin-content {
  flex: 1;
  min-width: 0;
  padding: 18px 22px 28px;
  overflow-x: hidden;
  overflow-y: auto;
  background: linear-gradient(135deg, #f7f9fd 0%, #eef4fb 100%);
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.15s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

@media (max-width: 1199px) {
  .admin-sidebar {
    width: 210px;
    min-width: 210px;
  }

  .admin-main {
    width: calc(100% - 210px);
    margin-left: 210px;
  }
}

@media (max-width: 767px) {
  .admin-sidebar {
    width: 72px;
    min-width: 72px;
  }

  .admin-main {
    width: calc(100% - 72px);
    margin-left: 72px;
  }

  .sidebar-brand {
    justify-content: center;
    padding: 0;
  }

  .brand-text,
  .item-text,
  .user-meta {
    display: none;
  }

  .sidebar-nav {
    padding: 12px 6px;
  }

  .sidebar-item,
  .logout-item {
    justify-content: center;
    gap: 0;
    margin-left: 8px;
    margin-right: 8px;
    padding: 0;
  }

  .admin-topbar {
    height: 64px;
    padding: 0 16px;
  }

  .topbar-title {
    font-size: 20px;
  }

  .admin-content {
    padding: 16px 14px 24px;
  }
}
</style>
