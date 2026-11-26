<template>
  <div class="admin-layout">
    <el-container>
      <el-aside width="200px" class="aside">
        <div class="admin-logo">后台管理</div>
        <el-menu :default-active="$route.path" router background-color="#1f2d3d"
                 text-color="#c0c4cc" active-text-color="#ffffff">
          <el-menu-item index="/admin/users"><i class="el-icon-user"></i>用户管理</el-menu-item>
          <el-menu-item index="/admin/audit"><i class="el-icon-s-check"></i>信息审核</el-menu-item>
          <el-menu-item index="/admin/notices"><i class="el-icon-notebook-2"></i>公告管理</el-menu-item>
          <el-menu-item index="/admin/stats"><i class="el-icon-data-line"></i>数据统计</el-menu-item>
        </el-menu>
      </el-aside>
      <el-container>
        <el-header class="admin-header">
          <span class="title">校园失物招领管理系统 - 管理后台</span>
          <el-button type="text" icon="el-icon-back" @click="$router.push('/')">返回前台</el-button>
        </el-header>
        <el-main class="admin-main">
          <router-view/>
        </el-main>
      </el-container>
    </el-container>
  </div>
</template>

<script>
export default {
  name: 'AdminLayout'
}
</script>

<style scoped>
.admin-layout {
  min-height: 100vh;
}

.aside {
  background: #1f2d3d;
  min-height: 100vh;
}

.admin-logo {
  height: 60px;
  line-height: 60px;
  text-align: center;
  color: #fff;
  font-size: 17px;
  font-weight: 600;
  letter-spacing: 2px;
}

.admin-header {
  background: #fff;
  border-bottom: 1px solid #ebeef5;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.admin-header .title {
  font-size: 16px;
  font-weight: 600;
}

.admin-main {
  background: #f5f7fa;
}
</style>
