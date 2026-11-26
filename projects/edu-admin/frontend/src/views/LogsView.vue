<template>
  <div>
    <div class="page-head">
      <div>
        <h1>操作日志</h1>
        <p>记录登录、增删改、导入导出等关键操作，便于审计与追溯</p>
      </div>
      <div class="actions">
        <el-button v-if="admin" type="danger" plain :icon="'Delete'" @click="clearAll">清空日志</el-button>
      </div>
    </div>

    <div class="filter-card">
      <div class="filter-row">
        <el-input
          v-model="filter.keyword"
          class="filter-item wide"
          clearable
          placeholder="搜索操作人 / 模块 / 动作 / 详情"
          @keyup.enter="search"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="filter.module" class="filter-item" clearable placeholder="业务模块" style="width: 140px">
          <el-option v-for="item in modules" :key="item" :label="item" :value="item" />
        </el-select>
        <el-date-picker
          v-model="filter.range"
          type="daterange"
          value-format="YYYY-MM-DD"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          style="width: 250px"
        />
        <div class="filter-actions">
          <el-button type="primary" :icon="'Search'" @click="search">查询</el-button>
          <el-button :icon="'RefreshLeft'" @click="reset">重置</el-button>
        </div>
      </div>
    </div>

    <div class="table-card">
      <div class="table-toolbar">
        <el-icon><Document /></el-icon>
        <span style="font-size: 13px; color: #51657c">审计流水</span>
        <span class="count">共 {{ total }} 条记录</span>
      </div>
      <el-table v-loading="loading" :data="rows" stripe empty-text="暂无日志记录">
        <el-table-column label="操作时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column prop="username" label="操作人" width="120" />
        <el-table-column label="模块" width="110">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ row.module }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="action" label="动作" width="140" />
        <el-table-column prop="detail" label="详情" min-width="320" show-overflow-tooltip />
        <el-table-column prop="ip" label="IP" width="130" />
        <el-table-column v-if="admin" label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @current-change="load"
        @size-change="onSizeChange"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { logApi } from '../api'
import { isAdmin } from '../store/auth'
import { formatDateTime } from '../utils'

const admin = isAdmin()
const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const modules = ref([])

const filter = reactive({ keyword: '', module: '', range: [] })

function params() {
  return {
    page: page.value,
    size: size.value,
    keyword: filter.keyword || undefined,
    module: filter.module || undefined,
    dateFrom: filter.range?.[0] || undefined,
    dateTo: filter.range?.[1] || undefined
  }
}

async function load() {
  loading.value = true
  try {
    const result = await logApi.page(params())
    rows.value = result.data.records || []
    total.value = result.data.total || 0
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function reset() {
  Object.assign(filter, { keyword: '', module: '', range: [] })
  page.value = 1
  load()
}

function onSizeChange() {
  page.value = 1
  load()
}

async function remove(row) {
  await logApi.remove(row.id)
  ElMessage.success('删除成功')
  load()
}

async function clearAll() {
  try {
    await ElMessageBox.confirm('确定清空全部操作日志吗？该操作不可恢复。', '清空日志', {
      type: 'warning',
      confirmButtonText: '清空',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  await logApi.clear()
  ElMessage.success('日志已清空')
  load()
}

onMounted(async () => {
  const result = await logApi.modules()
  modules.value = result.data || []
  await load()
})
</script>
