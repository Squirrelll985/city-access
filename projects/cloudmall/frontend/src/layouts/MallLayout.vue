<template>
  <div class="mall-layout">
    <header class="mall-header">
      <div class="header-inner">
        <router-link to="/" class="logo">
          <span class="logo-mark">云</span>
          <span class="logo-text">云选商城</span>
        </router-link>

        <nav class="nav">
          <router-link to="/" class="nav-link">首页</router-link>
          <router-link to="/coupons" class="nav-link">领券中心</router-link>
          <router-link to="/orders" class="nav-link">我的订单</router-link>
        </nav>

        <div class="search">
          <el-input v-model="keyword" placeholder="搜索商品，如：耳机、咖啡" clearable @keyup.enter="doSearch" @clear="doSearch">
            <template #append>
              <el-button @click="doSearch"><el-icon><Search /></el-icon></el-button>
            </template>
          </el-input>
        </div>

        <div class="actions">
          <router-link to="/cart" class="cart-link">
            <el-badge :value="cartStore.count" :hidden="cartStore.count === 0" :max="99">
              <el-icon :size="22"><ShoppingCart /></el-icon>
            </el-badge>
            <span>购物车</span>
          </router-link>

          <el-dropdown v-if="userStore.isLogin" @command="onCommand">
            <span class="user-entry">
              <el-avatar :size="28" :src="userStore.user?.avatar || ''">{{ displayName.slice(0, 1) }}</el-avatar>
              <span>{{ displayName }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="user">个人中心</el-dropdown-item>
                <el-dropdown-item command="orders">我的订单</el-dropdown-item>
                <el-dropdown-item v-if="userStore.isMerchant" command="admin" divided>进入管理后台</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <el-button v-else type="danger" round size="small" @click="$router.push('/login')">登录 / 注册</el-button>
        </div>
      </div>
    </header>

    <main class="mall-main">
      <router-view />
    </main>

    <footer class="mall-footer">
      <div>云选商城 —— 电商管理平台</div>
      <div class="footer-sub">WEB 应用开发综合实践 · 前后端分离课程项目</div>
    </footer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../stores/user'
import { useCartStore } from '../stores/cart'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const cartStore = useCartStore()
const keyword = ref(route.query.keyword || '')
const displayName = computed(() => userStore.displayName)

function doSearch() {
  router.push({ path: '/', query: keyword.value ? { keyword: keyword.value } : {} })
}

function onCommand(command) {
  if (command === 'logout') {
    userStore.logout()
    ElMessage.success('已退出登录')
    router.push('/')
  } else if (command === 'user') {
    router.push('/user')
  } else if (command === 'orders') {
    router.push('/orders')
  } else if (command === 'admin') {
    router.push('/admin')
  }
}

watch(
  () => route.fullPath,
  () => {
    keyword.value = route.query.keyword || ''
    if (userStore.token) cartStore.refresh()
  }
)

onMounted(() => {
  if (userStore.token) cartStore.refresh()
})
</script>

<style scoped>
.mall-layout {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.mall-header {
  position: sticky;
  top: 0;
  z-index: 20;
  background: #fff;
  border-bottom: 1px solid #f0f0f0;
  box-shadow: 0 2px 14px rgba(31, 45, 61, 0.06);
}

.header-inner {
  max-width: 1220px;
  margin: 0 auto;
  height: 68px;
  padding: 0 16px;
  display: flex;
  align-items: center;
  gap: 26px;
}

.logo {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 21px;
  font-weight: 800;
  letter-spacing: 1px;
  color: #1f2d3d;
}

.logo-mark {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  background: linear-gradient(135deg, #ff6a3d, #e4393c);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
}

.nav {
  display: flex;
  gap: 20px;
}

.nav-link {
  font-size: 15px;
  color: #4b5563;
  padding: 6px 2px;
  border-bottom: 2px solid transparent;
}

.nav-link.router-link-exact-active,
.nav-link.router-link-active {
  color: #e4393c;
  border-bottom-color: #e4393c;
  font-weight: 600;
}

.search {
  margin-left: auto;
  width: 300px;
}

.actions {
  display: flex;
  align-items: center;
  gap: 18px;
}

.cart-link {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #4b5563;
  font-size: 14px;
}

.user-entry {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  font-size: 14px;
  color: #303133;
}

.mall-main {
  flex: 1;
}

.mall-footer {
  background: #1f2d3d;
  color: #d7dce2;
  text-align: center;
  padding: 26px 16px;
  font-size: 14px;
}

.footer-sub {
  margin-top: 6px;
  color: #8b95a5;
  font-size: 12px;
}
</style>
