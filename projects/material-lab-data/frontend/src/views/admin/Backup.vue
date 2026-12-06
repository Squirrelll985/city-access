<template>
  <el-card>
    <template #header>数据库备份</template>
    <p>依赖本机已安装 MySQL 客户端，且 <code>mysqldump</code> 在系统 PATH 中。</p>
    <el-button type="primary" @click="run" :loading="loading">执行备份</el-button>
    <el-table :data="rows" border style="margin-top:16px">
      <el-table-column prop="backupName" label="文件名" />
      <el-table-column prop="backupTime" label="时间" width="180" />
      <el-table-column prop="fileSize" label="大小" width="100" />
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button link type="primary" @click="dl(row)">下载</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import http from '@/api/http'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const rows = ref([])

async function load() {
  const data = await http.get('/admin/backup', { params: { current: 1, size: 50 } })
  rows.value = data.records
}

async function run() {
  loading.value = true
  try {
    await http.post('/admin/backup/run')
    ElMessage.success('备份完成')
    load()
  } finally {
    loading.value = false
  }
}

async function dl(row) {
  const res = await fetch('/api/admin/backup/' + row.id + '/download', {
    headers: { Authorization: 'Bearer ' + localStorage.getItem('token') }
  })
  const blob = await res.blob()
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = row.backupName || 'backup.sql'
  a.click()
}

onMounted(load)
</script>
