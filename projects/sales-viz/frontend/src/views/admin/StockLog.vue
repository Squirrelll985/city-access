<template>
  <div class="page-card">
    <div class="toolbar">
      <el-input
        v-model="query.keyword"
        placeholder="商品名称"
        style="width: 220px"
        clearable
        @keyup.enter="search"
      />
      <el-select v-model="query.type" placeholder="全部类型" clearable style="width: 140px" @change="search">
        <el-option label="入库" :value="1" />
        <el-option label="出库" :value="2" />
        <el-option label="盘点" :value="3" />
        <el-option label="退货入库" :value="4" />
      </el-select>
      <el-button type="primary" :icon="Search" @click="search">查询</el-button>
      <div class="spacer"></div>
      <span class="text-muted">库存变动记录由下单、发货、盘点等业务自动生成</span>
    </div>

    <el-table :data="list" v-loading="loading" style="width: 100%">
      <el-table-column prop="id" label="编号" width="80" />
      <el-table-column prop="productName" label="商品名称" min-width="200" />
      <el-table-column label="类型" width="110">
        <template #default="{ row }">
          <el-tag :type="typeTag(row.type)" effect="plain" size="small">{{ typeText(row.type) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="变动数量" width="110" align="right">
        <template #default="{ row }">
          <span :class="row.type === 2 ? 'out' : 'in'">
            {{ row.type === 2 ? '-' : '+' }}{{ row.quantity }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="beforeStock" label="变动前" width="100" align="right" />
      <el-table-column prop="afterStock" label="变动后" width="100" align="right" />
      <el-table-column prop="operator" label="操作人" width="110" />
      <el-table-column prop="remark" label="备注" min-width="200" show-overflow-tooltip />
      <el-table-column prop="createTime" label="操作时间" width="170" />
    </el-table>

    <div class="pager">
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        background
        @current-change="load"
        @size-change="load"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { getStockLogPage } from '../../api'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ pageNum: 1, pageSize: 10, keyword: '', type: null })

function typeText(t) {
  return { 1: '入库', 2: '出库', 3: '盘点', 4: '退货入库' }[t] || '其他'
}

function typeTag(t) {
  return { 1: 'success', 2: 'warning', 3: 'primary', 4: 'info' }[t] || 'info'
}

async function load() {
  loading.value = true
  try {
    const res = await getStockLogPage(query)
    list.value = res.data.records
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

function search() {
  query.pageNum = 1
  load()
}

onMounted(load)
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}

.spacer {
  flex: 1;
}

.in {
  color: #2f9e44;
  font-weight: 600;
}

.out {
  color: #e5484d;
  font-weight: 600;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
