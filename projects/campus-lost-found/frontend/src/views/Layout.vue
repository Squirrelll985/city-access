<template>
  <div class="layout">
    <el-header class="header">
      <div class="logo" @click="$router.push('/')">
        <i class="el-icon-search"></i>
        <span>校园失物招领</span>
      </div>
      <el-menu :default-active="activeMenu" mode="horizontal" router class="menu">
        <el-menu-item index="/">首页</el-menu-item>
        <el-menu-item index="/publish?type=lost">发布失物</el-menu-item>
        <el-menu-item index="/publish?type=found">发布招领</el-menu-item>
        <el-menu-item index="/claims">认领管理</el-menu-item>
        <el-menu-item index="/notices">公告</el-menu-item>
      </el-menu>
      <div class="right">
        <el-dropdown trigger="click" @command="handleCommand">
          <span class="user">
            <i class="el-icon-user-solid"></i>
            {{ user.realName || user.username }}
            <i class="el-icon-arrow-down el-icon--right"></i>
          </span>
          <el-dropdown-menu slot="dropdown">
            <el-dropdown-item command="profile">个人中心</el-dropdown-item>
            <el-dropdown-item v-if="isAdmin" command="admin">后台管理</el-dropdown-item>
            <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
          </el-dropdown-menu>
        </el-dropdown>
      </div>
    </el-header>
    <el-main class="main">
      <router-view/>
    </el-main>
    <el-footer class="footer">校园失物招领管理系统 · 毕业设计</el-footer>
  </div>
</template>

<script>
export default {
  name: 'Layout',
  data() {
    return {
      user: JSON.parse(localStorage.getItem('user') || '{}')
    }
  },
  computed: {
    isAdmin() {
      return this.user.role === 'ADMIN'
    },
    activeMenu() {
      if (this.$route.path === '/publish') {
        return '/publish?type=' + (this.$route.query.type || 'lost')
      }
      return this.$route.path
    }
  },
  methods: {
    handleCommand(command) {
      if (command === 'profile') {
        this.$router.push('/profile')
      } else if (command === 'admin') {
        this.$router.push('/admin')
      } else if (command === 'logout') {
        this.$confirm('确定要退出登录吗？', '提示', { type: 'warning' }).then(() => {
          localStorage.removeItem('token')
          localStorage.removeItem('user')
          this.$router.push('/login')
        }).catch(() => {})
      }
    }
  }
}
</script>

<style scoped>
.layout {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;
}

.header {
  display: flex;
  align-items: center;
  background: #fff;
  border-bottom: 1px solid #ebeef5;
  padding: 0 24px;
  height: 60px;
}

.logo {
  font-size: 18px;
  font-weight: 700;
  color: #1f6feb;
  cursor: pointer;
  white-space: nowrap;
  margin-right: 24px;
}

.menu {
  flex: 1;
  border-bottom: none;
}

.right {
  margin-left: 16px;
}

.user {
  cursor: pointer;
  color: #303133;
  font-size: 14px;
}

.main {
  flex: 1;
  padding: 0;
}

.footer {
  text-align: center;
  color: #a8abb2;
  font-size: 12px;
  line-height: 60px;
  height: 60px;
}
</style>
