<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">用户管理</h1>
        <p class="page-desc">查看移动端注册用户、活跃情况与累计提问量。本期不提供禁用或解封操作。</p>
      </div>
      <el-button @click="load"><el-icon><Refresh /></el-icon>刷新</el-button>
    </div>

    <section class="panel">
      <div class="filter-bar">
        <el-input v-model="keyword" placeholder="按昵称或用户名搜索" clearable style="width: 260px" @keyup.enter="search">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button type="primary" plain @click="search">查询</el-button>
        <el-button text @click="reset">重置</el-button>
        <span class="filter-summary">共 {{ total }} 位注册用户</span>
      </div>

      <div class="table-wrap">
        <el-table :data="records" v-loading="loading" row-key="id">
          <el-table-column label="用户" min-width="210">
            <template #default="{ row }">
              <div class="user-cell">
                <div class="avatar">{{ (row.nickname || row.username || '用').slice(0, 1) }}</div>
                <div>
                  <div class="nickname">{{ row.nickname }}</div>
                  <div class="username">@{{ row.username }}</div>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="注册时间" width="170">
            <template #default="{ row }"><span class="time">{{ formatTime(row.createdAt) }}</span></template>
          </el-table-column>
          <el-table-column label="最近登录" width="170">
            <template #default="{ row }"><span class="time">{{ formatTime(row.lastLoginAt) || '从未登录' }}</span></template>
          </el-table-column>
          <el-table-column label="问答会话" width="110" align="center">
            <template #default="{ row }"><span class="num">{{ row.sessionCount }}</span></template>
          </el-table-column>
          <el-table-column label="累计提问" width="110" align="center">
            <template #default="{ row }"><span class="num">{{ row.questionCount }}</span></template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'" effect="light" size="small">
                {{ row.status === 'ACTIVE' ? '正常' : '停用' }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
        <div v-if="!records.length" class="empty-hint">暂无注册用户。</div>
      </div>
      <div class="pager">
        <el-pagination v-model:current-page="page" v-model:page-size="size" :total="total"
          :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background
          @current-change="load" @size-change="onSizeChange" />
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { opApi } from '../api'

const records = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const keyword = ref('')
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await opApi.userPage({
      page: page.value,
      size: size.value,
      keyword: keyword.value.trim() || undefined
    })
    records.value = data.records
    total.value = data.total
  } catch (error) {
    ElMessage.error(error.message || '用户列表加载失败')
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function reset() {
  keyword.value = ''
  page.value = 1
  load()
}

function onSizeChange() {
  page.value = 1
  load()
}

function formatTime(value) {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 16)
}

onMounted(load)
</script>

<style scoped>
.filter-summary {
  margin-left: auto;
  color: #85968e;
  font-size: 12px;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.avatar {
  display: grid;
  width: 34px;
  height: 34px;
  color: #2b6f5d;
  font-size: 12px;
  font-weight: 600;
  background: #eaf5f0;
  border-radius: 9px;
  place-items: center;
}

.nickname {
  font-size: 13px;
  font-weight: 500;
}

.username {
  margin-top: 2px;
  color: #96a39d;
  font-family: "Times New Roman", serif;
  font-size: 10px;
}

.time {
  color: #6f8179;
  font-family: "Times New Roman", serif;
  font-size: 12px;
}

.num {
  color: #2d443a;
  font-family: "Times New Roman", serif;
  font-size: 15px;
}

@media (max-width: 1000px) {
  .filter-summary {
    display: none;
  }
}
</style>
