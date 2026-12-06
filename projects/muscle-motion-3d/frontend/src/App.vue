<script setup lang="ts">
import { RouterView, useRoute } from 'vue-router';
import { computed } from 'vue';
import { useAuthStore } from '@/stores/auth';

const route = useRoute();
const auth = useAuthStore();

const showNav = computed(() => route.name !== 'login');
</script>

<template>
  <div class="app-root">
    <header v-if="showNav" class="top-nav">
      <div class="brand">
        <span class="dot" />
        <span>肌肉运动可视化模拟</span>
      </div>
      <nav class="links">
        <RouterLink to="/home">首页</RouterLink>
        <RouterLink to="/simulation">三维仿真</RouterLink>
        <RouterLink to="/models">模型库</RouterLink>
        <RouterLink to="/motions">动作库</RouterLink>
        <RouterLink to="/logs">操作日志</RouterLink>
      </nav>
      <div class="user">
        <span v-if="auth.username" class="muted">{{ auth.username }}</span>
        <button v-if="auth.token" type="button" class="btn btn-ghost" @click="auth.logout(); $router.push('/login')">
          退出
        </button>
      </div>
    </header>
    <main class="main">
      <RouterView />
    </main>
  </div>
</template>

<style scoped>
.app-root {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}
.top-nav {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 20px;
  border-bottom: 1px solid var(--border);
  background: rgba(10, 14, 23, 0.95);
  backdrop-filter: blur(10px);
  position: sticky;
  top: 0;
  z-index: 20;
}
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  font-weight: 600;
  letter-spacing: 0.04em;
}
.dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--accent), var(--accent2));
  box-shadow: 0 0 12px rgba(56, 189, 248, 0.7);
}
.links {
  display: flex;
  gap: 18px;
  flex-wrap: wrap;
  justify-content: center;
}
.links a {
  color: var(--muted);
  font-size: 14px;
}
.links a.router-link-active {
  color: var(--accent2);
}
.user {
  display: flex;
  align-items: center;
  gap: 12px;
}
.muted {
  color: var(--muted);
  font-size: 13px;
}
.btn-ghost {
  border: 1px solid var(--border);
  background: transparent;
  color: var(--text);
  padding: 6px 12px;
  border-radius: 8px;
  font-size: 13px;
}
.main {
  flex: 1;
}
</style>
