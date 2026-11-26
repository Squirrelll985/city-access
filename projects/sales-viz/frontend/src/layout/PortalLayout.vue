<template>
  <div class="portal">
    <header class="header">
      <div class="header-inner">
        <div class="logo" @click="$router.push('/')">
          <div class="logo-mark">惠</div>
          <div class="logo-text">
            <div class="logo-name">惠邻生活</div>
            <div class="logo-sub">社区商超 · 线上商城</div>
          </div>
        </div>

        <div class="search">
          <el-input
            v-model="keyword"
            placeholder="搜索商品名称、品牌或条形码"
            size="large"
            clearable
            @keyup.enter="doSearch"
          >
            <template #append>
              <el-button :icon="Search" @click="doSearch">搜索</el-button>
            </template>
          </el-input>
          <div class="hot-words">
            <span>热搜：</span>
            <a v-for="w in hotWords" :key="w" @click="searchWord(w)">{{ w }}</a>
          </div>
        </div>

        <div class="header-right">
          <router-link to="/cart" class="cart-link">
            <el-badge :value="cartCount" :hidden="cartCount === 0" :max="99">
              <el-icon :size="22"><ShoppingCart /></el-icon>
            </el-badge>
            <span>购物车</span>
          </router-link>

          <template v-if="userStore.isLogin">
            <el-dropdown @command="onCommand">
              <div class="user-entry">
                <el-avatar :size="32" :src="userStore.user?.avatar || ''">
                  {{ (userStore.user?.realName || '会').slice(0, 1) }}
                </el-avatar>
                <span>{{ userStore.user?.realName || userStore.user?.username }}</span>
                <el-tag size="small" type="success" effect="plain">{{ levelText }}</el-tag>
                <el-icon><ArrowDown /></el-icon>
              </div>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                  <el-dropdown-item command="orders">我的订单</el-dropdown-item>
                  <el-dropdown-item v-if="userStore.isAdmin" command="admin" divided>进入管理端</el-dropdown-item>
                  <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button text @click="$router.push('/login')">登录</el-button>
            <el-button type="primary" round @click="$router.push('/register')">免费注册</el-button>
          </template>
        </div>
      </div>

      <nav class="nav">
        <div class="nav-inner">
          <router-link to="/" class="nav-item" exact-active-class="active">首页</router-link>
          <router-link to="/products" class="nav-item" active-class="active">全部商品</router-link>
          <router-link to="/notices" class="nav-item" active-class="active">公告活动</router-link>
          <router-link to="/orders" class="nav-item" active-class="active">我的订单</router-link>
          <div class="nav-tip">
            <el-icon><Van /></el-icon>
            满 99 元免运费 · 门店 3 公里内 2 小时达
          </div>
        </div>
      </nav>
    </header>

    <main class="main">
      <router-view :key="$route.fullPath" />
    </main>

    <footer class="footer">
      <div class="footer-inner">
        <div class="footer-col">
          <h4>购物指南</h4>
          <p>购物流程</p>
          <p>会员介绍</p>
          <p>常见问题</p>
        </div>
        <div class="footer-col">
          <h4>配送方式</h4>
          <p>门店自提</p>
          <p>同城配送</p>
          <p>配送范围</p>
        </div>
        <div class="footer-col">
          <h4>售后服务</h4>
          <p>退换货政策</p>
          <p>退款说明</p>
          <p>联系客服</p>
        </div>
        <div class="footer-brand">
          <div class="footer-logo">惠邻生活</div>
          <p>服务热线：022-8888 6666</p>
          <p>营业时间：08:00 - 22:00</p>
          <p>门店地址：天津市南开区白堤路 88 号</p>
        </div>
      </div>
      <div class="copyright">
        天津电子信息职业技术学院 2023 级毕业设计作品 · 商超销售数据可视化管理系统
      </div>
    </footer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { useUserStore } from '../stores/user'
import { getCartCount } from '../api'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const keyword = ref('')
const cartCount = ref(0)
const hotWords = ['牛奶', '大米', '抽纸', '坚果', '电饭煲']

const levelText = computed(() => {
  const level = userStore.user?.memberLevel
  return level && level !== '-' ? level : '会员'
})

function doSearch() {
  router.push({ path: '/products', query: { keyword: keyword.value || undefined } })
}

function searchWord(word) {
  keyword.value = word
  doSearch()
}

async function loadCartCount() {
  if (!userStore.isLogin) {
    cartCount.value = 0
    return
  }
  try {
    const res = await getCartCount()
    cartCount.value = Number(res.data) || 0
  } catch (e) {
    cartCount.value = 0
  }
}

function onCommand(cmd) {
  if (cmd === 'logout') {
    userStore.logout()
    ElMessage.success('已退出登录')
    router.push('/')
    return
  }
  if (cmd === 'admin') {
    router.push('/admin/dashboard')
    return
  }
  router.push('/' + (cmd === 'orders' ? 'orders' : 'profile'))
}

watch(
  () => route.fullPath,
  () => {
    loadCartCount()
  }
)

onMounted(() => {
  loadCartCount()
  window.addEventListener('smv-cart-change', loadCartCount)
})
</script>

<style scoped>
.portal {
  min-height: 100%;
  display: flex;
  flex-direction: column;
}

.header {
  background: #fff;
  box-shadow: 0 1px 6px rgba(15, 23, 42, 0.06);
  position: sticky;
  top: 0;
  z-index: 100;
}

.header-inner {
  max-width: 1240px;
  margin: 0 auto;
  padding: 16px 20px;
  display: flex;
  align-items: center;
  gap: 40px;
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  flex-shrink: 0;
}

.logo-mark {
  width: 46px;
  height: 46px;
  border-radius: 12px;
  background: linear-gradient(135deg, #2f9e44, #69c36b);
  color: #fff;
  font-size: 24px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}

.logo-name {
  font-size: 20px;
  font-weight: 700;
  letter-spacing: 1px;
  color: #14532d;
}

.logo-sub {
  font-size: 12px;
  color: #94a3b8;
  letter-spacing: 0.5px;
}

.search {
  flex: 1;
  max-width: 560px;
}

.hot-words {
  margin-top: 6px;
  font-size: 12px;
  color: #94a3b8;
  display: flex;
  gap: 10px;
}

.hot-words a {
  color: #94a3b8;
  cursor: pointer;
}

.hot-words a:hover {
  color: #2f9e44;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 20px;
  flex-shrink: 0;
}

.cart-link {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #334155;
  font-size: 14px;
  padding: 8px 14px;
  border-radius: 10px;
  background: #f1f5f9;
}

.cart-link:hover {
  background: #e6f4ea;
  color: #2f9e44;
}

.user-entry {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  font-size: 14px;
  outline: none;
}

.nav {
  border-top: 1px solid #eef2f6;
}

.nav-inner {
  max-width: 1240px;
  margin: 0 auto;
  padding: 0 20px;
  display: flex;
  align-items: center;
  gap: 6px;
  height: 46px;
}

.nav-item {
  padding: 6px 18px;
  border-radius: 8px;
  font-size: 15px;
  color: #475569;
}

.nav-item:hover {
  color: #2f9e44;
  background: #f1f9f2;
}

.nav-item.active {
  color: #2f9e44;
  font-weight: 600;
  background: #e9f7ec;
}

.nav-tip {
  margin-left: auto;
  font-size: 13px;
  color: #94a3b8;
  display: flex;
  align-items: center;
  gap: 6px;
}

.main {
  flex: 1;
  width: 100%;
  max-width: 1240px;
  margin: 0 auto;
  padding: 20px;
}

.footer {
  background: #0f2417;
  color: #b9c6bd;
  margin-top: 40px;
}

.footer-inner {
  max-width: 1240px;
  margin: 0 auto;
  padding: 40px 20px 24px;
  display: flex;
  gap: 80px;
}

.footer-col h4 {
  color: #fff;
  margin: 0 0 14px;
  font-size: 15px;
}

.footer-col p {
  margin: 8px 0;
  font-size: 13px;
  color: #9fb0a5;
}

.footer-brand {
  margin-left: auto;
  text-align: right;
}

.footer-logo {
  font-size: 22px;
  font-weight: 700;
  color: #fff;
  margin-bottom: 12px;
  letter-spacing: 2px;
}

.footer-brand p {
  margin: 6px 0;
  font-size: 13px;
}

.copyright {
  border-top: 1px solid #1d3527;
  text-align: center;
  padding: 16px;
  font-size: 12px;
  color: #7d8f84;
}
</style>
