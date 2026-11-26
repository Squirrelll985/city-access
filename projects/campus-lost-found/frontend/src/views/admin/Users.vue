<template>
  <div>
    <el-card shadow="never">
      <div class="card-head">
        <span class="card-title">用户管理</span>
        <div>
          <el-input v-model="keyword" placeholder="搜索用户名 / 姓名 / 手机号" clearable
                    style="width: 240px; margin-right: 8px" @keyup.enter.native="search"/>
          <el-button type="primary" icon="el-icon-search" @click="search">查询</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="userId" label="ID" width="70"/>
        <el-table-column prop="username" label="用户名" min-width="120"/>
        <el-table-column prop="realName" label="真实姓名" width="110"/>
        <el-table-column prop="phone" label="手机号" width="130"/>
        <el-table-column label="角色" width="100">
          <template slot-scope="{ row }">
            <el-tag :type="row.role === 'ADMIN' ? 'danger' : 'success'" size="small">
              {{ row.role === 'ADMIN' ? '管理员' : '普通用户' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template slot-scope="{ row }">
            <el-tag :type="row.disabled === 1 ? 'info' : 'success'" size="small">
              {{ row.disabled === 1 ? '已禁用' : '正常' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="注册时间" width="160"/>
        <el-table-column label="操作" width="150">
          <template slot-scope="{ row }">
            <template v-if="row.role !== 'ADMIN'">
              <el-button type="text" @click="toggle(row)">
                {{ row.disabled === 1 ? '恢复' : '禁用' }}
              </el-button>
              <el-button type="text" style="color: #f56c6c" @click="remove(row)">删除</el-button>
            </template>
            <span v-else class="muted">-</span>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination background class="pager" layout="total, prev, pager, next"
                     :total="total" :page-size="size" :current-page="page"
                     @current-change="handlePageChange"/>
    </el-card>
  </div>
</template>

<script>
import { adminUsers, disableUser, adminDeleteUser } from '../../api'

export default {
  name: 'AdminUsers',
  data() {
    return {
      loading: false,
      list: [],
      total: 0,
      page: 1,
      size: 10,
      keyword: ''
    }
  },
  mounted() {
    this.fetchData()
  },
  methods: {
    fetchData() {
      this.loading = true
      adminUsers({ page: this.page, size: this.size, keyword: this.keyword || undefined }).then(res => {
        this.list = res.data.records || []
        this.total = res.data.total || 0
      }).finally(() => {
        this.loading = false
      })
    },
    search() {
      this.page = 1
      this.fetchData()
    },
    handlePageChange(page) {
      this.page = page
      this.fetchData()
    },
    toggle(row) {
      const disabled = row.disabled === 1
      this.$confirm(`确定${disabled ? '恢复' : '禁用'}用户「${row.username}」吗？`, '提示', { type: 'warning' })
        .then(() => {
          disableUser(row.userId, !disabled).then(() => {
            this.$message.success(disabled ? '已恢复该用户' : '已禁用该用户')
            this.fetchData()
          })
        }).catch(() => {})
    },
    remove(row) {
      this.$confirm(`删除后不可恢复，确定删除用户「${row.username}」吗？`, '提示', { type: 'warning' })
        .then(() => {
          adminDeleteUser(row.userId).then(() => {
            this.$message.success('删除成功')
            this.fetchData()
          })
        }).catch(() => {})
    }
  }
}
</script>

<style scoped>
.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
}

.pager {
  margin-top: 16px;
  text-align: right;
}
</style>
