<template>
  <div class="layout">
    <Sidebar
      :collapse="collapse"
      :mobile="isMobile"
      :mobile-open="mobileOpen"
      @close="mobileOpen = false"
    />

    <div class="layout-main">
      <Navbar :collapse="collapse" :is-mobile="isMobile" @toggle="toggleSidebar" />

      <main class="layout-content">
        <router-view v-slot="{ Component, route }">
          <transition name="fade-slide" mode="out-in">
            <component :is="Component" :key="route.path" />
          </transition>
        </router-view>
      </main>

      <footer class="layout-footer">
        <span>智约 · 实验室设备预约平台</span>
        <span class="sep">|</span>
        <span>开放时间 08:00 - 20:00</span>
        <span class="sep">|</span>
        <span>© 2026 实验室管理中心</span>
      </footer>
    </div>

    <div v-if="isMobile && mobileOpen" class="sidebar-mask" @click="mobileOpen = false"></div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import Sidebar from './Sidebar.vue'
import Navbar from './Navbar.vue'

const collapse = ref(false)
const mobileOpen = ref(false)
const isMobile = ref(typeof window !== 'undefined' ? window.innerWidth <= 992 : false)

function handleResize() {
  const next = window.innerWidth <= 992
  if (next !== isMobile.value) {
    isMobile.value = next
    mobileOpen.value = false
    if (next) collapse.value = false
  }
}

function toggleSidebar() {
  if (isMobile.value) {
    mobileOpen.value = !mobileOpen.value
  } else {
    collapse.value = !collapse.value
  }
}

onMounted(() => {
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped>
.layout {
  display: flex;
  min-height: 100vh;
  background: var(--bg);
}

.layout-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

.layout-content {
  flex: 1;
  padding: 22px 24px 8px;
  min-width: 0;
}

.layout-footer {
  padding: 16px 24px 20px;
  text-align: center;
  font-size: 12px;
  color: var(--text-muted);
}

.layout-footer .sep {
  margin: 0 8px;
  color: #d5dde8;
}

.sidebar-mask {
  position: fixed;
  inset: 0;
  background: rgba(15, 30, 55, 0.4);
  z-index: 1000;
  backdrop-filter: blur(1px);
}

@media (max-width: 992px) {
  .layout-content {
    padding: 16px 14px 8px;
  }
}
</style>
