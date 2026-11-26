<template>
  <div class="page-card">
    <div class="toolbar">
      <span class="toolbar-title">用户管理</span>
      <el-select v-model="query.role" placeholder="角色" clearable style="width: 140px" @change="search">
        <el-option label="考生" value="STUDENT" />
        <el-option label="家长" value="PARENT" />
        <el-option label="教师" value="TEACHER" />
        <el-option label="管理员" value="ADMIN" />
      </el-select>
      <el-input v-model="query.keyword" placeholder="手机号 / 姓名" clearable style="width: 200px"
                @keyup.enter="search" />
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="phone" label="手机号" width="130" />
      <el-table-column prop="realName" label="姓名" width="110" />
      <el-table-column label="角色" width="120">
        <template #default="{ row }">
          <el-tag size="small" effect="plain">{{ roleLabel(row.role) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="province" label="省份" width="90" />
      <el-table-column prop="score" label="分数" width="80" />
      <el-table-column prop="rankNo" label="位次" width="100" />
      <el-table-column prop="subjects" label="选科" min-width="140" show-overflow-tooltip />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
            {{ row.status === 1 ? '正常' : '已禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="注册时间" width="170" />
    </el-table>

    <div class="pager">
      <el-pagination background layout="total, sizes, prev, pager, next" :total="total"
                     v-model:current-page="query.current" v-model:page-size="query.size"
                     :page-sizes="[10, 20, 50]" @current-change="load" @size-change="search" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'

import { pageUser } from '../api'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const query = reactive({ current: 1, size: 10, role: '', keyword: '' })

async function load() {
  loading.value = true
  try {
    const res = await pageUser({ ...query })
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

function reset() {
  query.role = ''
  query.keyword = ''
  search()
}




function roleLabel(role) {
  return { STUDENT: '学生', PARENT: '家长', TEACHER: '教师', ADMIN: '管理员' }[role] || role
}

onMounted(load)
</script>

<style scoped>
.pager {
  margin-top: 14px;
  display: flex;
  justify-content: flex-end;
}
</style>
