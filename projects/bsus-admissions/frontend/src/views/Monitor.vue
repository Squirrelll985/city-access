<template>
  <div>
    <el-row :gutter="14">
      <el-col :span="6" v-for="item in stats" :key="item.label">
        <div class="stat-card">
          <div class="stat-label">{{ item.label }}</div>
          <div class="stat-value" :style="{ color: item.color }">{{ item.value }}</div>
        </div>
      </el-col>
    </el-row>

    <div class="page-card" style="margin-top: 14px">
      <div class="toolbar">
        <span class="toolbar-title">接口访问日志</span>
        <el-input v-model="query.path" placeholder="接口路径" clearable style="width: 220px"
                  @keyup.enter="search" />
        <el-select v-model="query.statusCode" placeholder="状态码" clearable style="width: 130px">
          <el-option label="200 正常" :value="200" />
          <el-option label="401 未登录" :value="401" />
          <el-option label="403 无权限" :value="403" />
          <el-option label="500 服务器错误" :value="500" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="refresh">刷新</el-button>
      </div>

      <el-table v-loading="loading" :data="rows" border stripe size="small">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="method" label="方法" width="90" />
        <el-table-column prop="path" label="接口路径" min-width="240" show-overflow-tooltip />
        <el-table-column prop="userId" label="用户ID" width="90" />
        <el-table-column prop="ip" label="IP" width="140" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.statusCode >= 400 ? 'danger' : 'success'" size="small">
              {{ row.statusCode }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="costMs" label="耗时(ms)" width="100" />
        <el-table-column prop="createdAt" label="访问时间" width="170" />
      </el-table>

      <div class="pager">
        <el-pagination background layout="total, prev, pager, next" :total="total"
                       v-model:current-page="query.current" v-model:page-size="query.size"
                       @current-change="load" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { monitorLogs, monitorStats } from '../api'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const data = ref({})
const query = reactive({ current: 1, size: 10, path: '', statusCode: null })

const stats = computed(() => [
  { label: '累计请求数', value: data.value.totalRequests ?? 0, color: '#409eff' },
  { label: '今日请求数', value: data.value.todayRequests ?? 0, color: '#67c23a' },
  { label: '今日错误数', value: data.value.todayErrors ?? 0, color: '#f56c6c' },
  { label: '平均耗时(ms)', value: data.value.avgCostMs ?? 0, color: '#e6a23c' }
])

async function load() {
  loading.value = true
  try {
    const res = await monitorLogs({ ...query })
    rows.value = res.data.records || []
    total.value = Number(res.data.total || 0)
  } finally {
    loading.value = false
  }
}

function search() {
  query.current = 1
  load()
}

async function refresh() {
  const res = await monitorStats()
  data.value = res.data || {}
  search()
}

onMounted(async () => {
  await refresh()
  load()
})
</script>

<style scoped>
.stat-card {
  background: #fff;
  border-radius: 8px;
  padding: 18px;
}

.stat-label {
  font-size: 12px;
  color: #909399;
}

.stat-value {
  font-size: 24px;
  font-weight: 600;
  margin-top: 6px;
}

.pager {
  margin-top: 14px;
  display: flex;
  justify-content: flex-end;
}
</style>
