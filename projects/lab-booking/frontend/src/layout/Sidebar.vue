<template>
  <aside
    class="sidebar"
    :class="{ 'is-collapsed': collapse, 'is-mobile': mobile, 'is-open': mobileOpen }"
  >
    <div class="brand">
      <div class="brand-mark">
        <i></i><i></i>
      </div>
      <div v-show="!collapse" class="brand-text">
        <div class="brand-name">智约</div>
        <div class="brand-sub">实验室设备预约平台</div>
      </div>
    </div>

    <el-scrollbar class="menu-scroll">
      <el-menu
        :default-active="activeMenu"
        :collapse="collapse"
        :collapse-transition="false"
        unique-opened
        router
        class="side-menu"
        @select="onSelect"
      >
        <template v-for="item in menus" :key="item.path || item.name">
          <el-sub-menu v-if="item.children && item.children.length" :index="item.path || item.name">
            <template #title>
              <el-icon><component :is="iconOf(item.icon)" /></el-icon>
              <span>{{ item.title }}</span>
            </template>
            <el-menu-item
              v-for="child in item.children"
              :key="child.path || child.name"
              :index="child.path"
            >
              <el-icon><component :is="iconOf(child.icon)" /></el-icon>
              <template #title>{{ child.title }}</template>
            </el-menu-item>
          </el-sub-menu>
          <el-menu-item v-else :index="item.path">
            <el-icon><component :is="iconOf(item.icon)" /></el-icon>
            <template #title>{{ item.title }}</template>
          </el-menu-item>
        </template>
      </el-menu>
    </el-scrollbar>

    <div v-if="!collapse" class="side-foot">
      <div class="side-tip">
        <div class="tip-title">
          <span class="dot"></span>实验室开放时间
        </div>
        <div class="tip-text">每日 08:00 - 20:00</div>
        <div class="tip-text">请提前预约后再前往实验室</div>
      </div>
    </div>
  </aside>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import * as Icons from '@element-plus/icons-vue'

defineProps({
  collapse: { type: Boolean, default: false },
  mobile: { type: Boolean, default: false },
  mobileOpen: { type: Boolean, default: false }
})

const emit = defineEmits(['close'])

const route = useRoute()
const userStore = useUserStore()

const menus = computed(() => userStore.menus || [])
const activeMenu = computed(() => route.path)

function iconOf(name) {
  if (name && Icons[name]) return Icons[name]
  return Icons.Menu
}

function onSelect() {
  emit('close')
}
</script>

<style scoped>
.sidebar {
  display: flex;
  flex-direction: column;
  width: 232px;
  flex: 0 0 232px;
  height: 100vh;
  position: sticky;
  top: 0;
  background: #ffffff;
  border-right: 1px solid var(--border);
  transition: width 0.22s ease, flex-basis 0.22s ease, transform 0.25s ease;
  z-index: 20;
}

.sidebar.is-collapsed {
  width: 64px;
  flex-basis: 64px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 64px;
  padding: 0 18px;
  border-bottom: 1px solid var(--border-light);
  overflow: hidden;
  flex-shrink: 0;
}

.brand-mark {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  background: linear-gradient(135deg, #2f6bff 0%, #6b96ff 100%);
  box-shadow: 0 6px 14px rgba(47, 107, 255, 0.32);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 3px;
  flex-shrink: 0;
}

.brand-mark i {
  display: block;
  width: 4px;
  height: 16px;
  border-radius: 2px;
  background: rgba(255, 255, 255, 0.92);
}

.brand-text {
  min-width: 0;
  white-space: nowrap;
}

.brand-name {
  font-size: 17px;
  font-weight: 800;
  letter-spacing: 2px;
  color: #12213a;
  line-height: 1.2;
}

.brand-sub {
  font-size: 10px;
  color: var(--text-muted);
  letter-spacing: 0.6px;
  margin-top: 2px;
}

.menu-scroll {
  flex: 1;
  min-height: 0;
  padding: 10px 8px;
}

.side-menu {
  border-right: none;
  background: transparent;
}

.side-menu:not(.el-menu--collapse) {
  width: 100%;
}

.side-menu :deep(.el-menu-item),
.side-menu :deep(.el-sub-menu__title) {
  height: 44px;
  line-height: 44px;
  margin-bottom: 4px;
  border-radius: 8px;
  color: #55637a;
  font-size: 14px;
}

.side-menu :deep(.el-menu-item:hover),
.side-menu :deep(.el-sub-menu__title:hover) {
  background: #f3f7ff;
  color: var(--brand);
}

.side-menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, #eaf1ff 0%, #f4f8ff 100%);
  color: var(--brand);
  font-weight: 600;
  position: relative;
}

.side-menu :deep(.el-menu-item.is-active)::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 3px;
  height: 18px;
  border-radius: 0 3px 3px 0;
  background: var(--brand);
}

.side-menu :deep(.el-menu-item .el-icon),
.side-menu :deep(.el-sub-menu__title .el-icon) {
  font-size: 17px;
}

.side-foot {
  padding: 12px;
  border-top: 1px solid var(--border-light);
}

.side-tip {
  background: linear-gradient(135deg, #f4f8ff 0%, #eef4ff 100%);
  border: 1px solid #e2ecff;
  border-radius: 8px;
  padding: 12px;
}

.tip-title {
  font-size: 12px;
  font-weight: 600;
  color: #2b4a7f;
  display: flex;
  align-items: center;
}

.tip-text {
  font-size: 11px;
  color: #7a8ca8;
  margin-top: 6px;
  line-height: 1.5;
}

.sidebar.is-mobile {
  position: fixed;
  left: 0;
  top: 0;
  bottom: 0;
  transform: translateX(-100%);
  box-shadow: 0 12px 40px rgba(15, 30, 55, 0.18);
}

.sidebar.is-mobile.is-open {
  transform: translateX(0);
}

.sidebar.is-mobile.is-collapsed {
  width: 232px;
  flex-basis: 232px;
}
</style>
