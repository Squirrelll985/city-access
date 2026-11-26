<template>
  <div class="page">
    <div class="card-box">
      <el-tabs v-model="activeTab" @tab-click="handleTabChange">
        <el-tab-pane label="我发起的认领" name="mine"></el-tab-pane>
        <el-tab-pane label="待我审核的申请" name="audit"></el-tab-pane>
      </el-tabs>

      <el-table v-loading="loading" :data="list" stripe style="width: 100%">
        <el-table-column prop="itemTitle" label="物品标题" min-width="160" show-overflow-tooltip>
          <template slot-scope="{ row }">
            <el-link type="primary" :underline="false" @click="goItem(row)">{{ row.itemTitle }}</el-link>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="90">
          <template slot-scope="{ row }">
            {{ row.itemType === 'lost' ? '失物' : '招领' }}
          </template>
        </el-table-column>
        <el-table-column prop="applicantName" label="申请人" width="110"/>
        <el-table-column prop="claimDesc" label="认领说明" min-width="200" show-overflow-tooltip/>
        <el-table-column prop="applyTime" label="申请时间" width="160"/>
        <el-table-column label="状态" width="100">
          <template slot-scope="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column v-if="activeTab === 'audit'" label="操作" width="150">
          <template slot-scope="{ row }">
            <template v-if="row.status === '待审核'">
              <el-button type="text" @click="audit(row, true)">通过</el-button>
              <el-button type="text" style="color: #f56c6c" @click="audit(row, false)">驳回</el-button>
            </template>
            <span v-else class="muted">已处理</span>
          </template>
        </el-table-column>
        <template slot="empty">
          <div style="padding: 30px; color: #909399">暂无认领记录</div>
        </template>
      </el-table>
    </div>
  </div>
</template>

<script>
import { myClaims, auditClaims, auditClaim } from '../api'

export default {
  name: 'Claims',
  data() {
    return {
      activeTab: 'mine',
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
      const request = this.activeTab === 'mine' ? myClaims() : auditClaims()
      request.then(res => {
        this.list = res.data || []
      }).finally(() => {
        this.loading = false
      })
    },
    handleTabChange() {
      this.fetchData()
    },
    statusType(status) {
      if (status === '已认领') return 'success'
      if (status === '已驳回') return 'danger'
      return 'warning'
    },
    goItem(row) {
      this.$router.push(`/item/${row.itemType}/${row.itemId}`)
    },
    audit(row, pass) {
      const action = pass ? '通过' : '驳回'
      this.$confirm(`确定${action}该认领申请吗？`, '提示', { type: 'warning' }).then(() => {
        auditClaim(row.recordId, pass).then(res => {
          this.$message.success(res.msg || '操作成功')
          this.fetchData()
        })
      }).catch(() => {})
    }
  }
}
</script>
