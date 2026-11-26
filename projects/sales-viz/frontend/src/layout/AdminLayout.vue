<template>
  <div class="admin">
    <aside class="sidebar">
      <div class="brand">
        <div class="brand-mark">惠</div>
        <div>
          <div class="brand-name">惠邻生活</div>
          <div class="brand-sub">销售数据管理平台</div>
        </div>
      </div>

      <el-menu
        :default-active="$route.path"
        router
        background-color="transparent"
        text-color="#a9b6c9"
        active-text-color="#ffffff"
        class="menu"
      >
        <el-menu-item index="/admin/dashboard">
          <el-icon><DataLine /></el-icon>
          <span>数据看板</span>
        </el-menu-item>
        <el-menu-item index="/admin/analysis">
          <el-icon><TrendCharts /></el-icon>
          <span>销售分析</span>
        </el-menu-item>
        <el-menu-item index="/admin/product">
          <el-icon><Goods /></el-icon>
          <span>商品管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/category">
          <el-icon><Files /></el-icon>
          <span>分类管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/order">
          <el-icon><Tickets /></el-icon>
          <span>订单管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/member">
          <el-icon><User /></el-icon>
          <span>会员管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/stock">
          <el-icon><Box /></el-icon>
          <span>库存流水</span>
        </el-menu-item>
        <el-menu-item index="/admin/notice">
          <el-icon><Bell /></el-icon>
          <span>公告管理</span>
        </el-menu-item>
      </el-menu>

      <div class="sidebar-foot">
        <div class="foot-line">门店：南开白堤路店</div>
        <div class="foot-line">数据更新：{{ updateTime }}</div>
      </div>
    </aside>

    <div class="body">
      <header class="topbar">
        <div class="crumb">
          <el-icon><Location /></el-icon>
          <span>管理端</span>
          <span class="sep">/</span>
          <span class="current">{{ $route.meta.title }}</span>
        </div>
        <div class="topbar-right">
          <el-button text @click="$router.push('/')">
            <el-icon><Monitor /></el-icon>
            <span style="margin-left: 4px">前台商城</span>
          </el-button>
          <el-dropdown @command="onCommand">
            <div class="user">
              <el-avatar :size="30" style="background: #2f9e44">管</el-avatar>
              <span>{{ userStore.user?.realName || '管理员' }}</span>
              <el-icon><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>{{ userStore.user?.username }}</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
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
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../stores/user'

const router = useRouter()
const userStore = useUserStore()
const updateTime = ref('')

function onCommand(cmd) {
  if (cmd === 'logout') {
    userStore.logout()
    ElMessage.success('已退出登录')
    router.push('/login')
  }
}

onMounted(() => {
  const now = new Date()
  updateTime.value =
    ('0' + now.getHours()).slice(-2) + ':' + ('0' + now.getMinutes()).slice(-2)
})
</script>

<style scoped>
.admin {
  display: flex;
  height: 100vh;
  overflow: hidden;
}

.sidebar {
  width: 226px;
  background: #101b2d;
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 20px 18px;
  border-bottom: 1px solid #1c2b42;
}

.brand-mark {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  background: linear-gradient(135deg, #2f9e44, #4caf50);
  color: #fff;
  font-weight: 700;
  font-size: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.brand-name {
  color: #fff;
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 1px;
}

.brand-sub {
  color: #6b7f99;
  font-size: 11px;
  margin-top: 2px;
}

.menu {
  border-right: none;
  flex: 1;
  padding: 8px 10px;
  overflow-y: auto;
}

.menu :deep(.el-menu-item) {
  height: 44px;
  border-radius: 8px;
  margin-bottom: 4px;
  font-size: 14px;
}

.menu :deep(.el-menu-item:hover) {
  background: #17253b !important;
}

.menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, #2f9e44, #3aa64b);
}

.sidebar-foot {
  padding: 14px 18px;
  border-top: 1px solid #1c2b42;
  color: #5d708a;
  font-size: 12px;
  line-height: 1.8;
}

.body {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.topbar {
  height: 58px;
  background: #fff;
  border-bottom: 1px solid #e8edf3;
  display: flex;
  align-items: center;
  padding: 0 22px;
  flex-shrink: 0;
}

.crumb {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #7b8794;
  font-size: 13px;
}

.crumb .current {
  color: #1f2937;
  font-weight: 600;
  font-size: 14px;
}

.crumb .sep {
  color: #cbd5e1;
}

.topbar-right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 16px;
}

.user {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  cursor: pointer;
  outline: none;
}

.content {
  flex: 1;
  overflow-y: auto;
  padding: 18px 22px 28px;
  background: #f4f6f8;
}
</style>
