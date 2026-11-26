<template>
  <div>
    <el-card shadow="never">
      <div class="card-head">
        <span class="card-title">信息审核</span>
        <el-radio-group v-model="type" size="small" @change="fetchData">
          <el-radio-button label="lost">失物信息</el-radio-button>
          <el-radio-button label="found">招领信息</el-radio-button>
        </el-radio-group>
      </div>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="itemId" label="ID" width="70"/>
        <el-table-column prop="title" label="标题" min-width="160"/>
        <el-table-column prop="category" label="类别" width="100"/>
        <el-table-column label="地点" min-width="140">
          <template slot-scope="{ row }">
            {{ type === 'lost' ? row.lostLocation : row.foundLocation }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template slot-scope="{ row }">
            <el-tag :type="row.status === '已下架' ? 'info' : (row.status === '已认领' ? 'success' : 'warning')"
                    size="small">
              {{ row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="发布时间" width="160"/>
        <el-table-column label="操作" width="200">
          <template slot-scope="{ row }">
            <el-button v-if="row.status !== '已下架'" type="text" @click="changeStatus(row, '已下架')">下架</el-button>
            <el-button v-else type="text" @click="changeStatus(row, '待认领')">恢复上架</el-button>
            <el-button type="text" @click="$router.push(`/item/${type}/${row.itemId}`)">查看</el-button>
            <el-button type="text" style="color: #f56c6c" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script>
import { listLost, listFound, updateLostStatus, updateFoundStatus, deleteLost, deleteFound } from '../../api'

export default {
  name: 'AdminAudit',
  data() {
    return {
      type: 'lost',
      loading: false,
      list: []
    }
  },
  mounted() {
    this.fetchData()
  },
  methods: {
    fetchData() {
      this.loading = true
      const request = this.type === 'lost' ? listLost({ page: 1, size: 100 }) : listFound({ page: 1, size: 100 })
      request.then(res => {
        this.list = res.data.records || []
      }).finally(() => {
        this.loading = false
      })
    },
    changeStatus(row, status) {
      const request = this.type === 'lost'
        ? updateLostStatus(row.itemId, status)
        : updateFoundStatus(row.itemId, status)
      request.then(() => {
        this.$message.success('状态已更新')
        this.fetchData()
      })
    },
    remove(row) {
      this.$confirm(`确定删除「${row.title}」吗？`, '提示', { type: 'warning' }).then(() => {
        const request = this.type === 'lost' ? deleteLost(row.itemId) : deleteFound(row.itemId)
        request.then(() => {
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
</style>
