<template>
  <el-card>
    <div style="margin-bottom:12px">
      <el-button v-if="tab==='login'" size="small" @click="exportLogin">导出登录日志 CSV</el-button>
      <el-button v-if="tab==='oper'" size="small" @click="exportOper">导出操作日志 CSV</el-button>
    </div>
    <el-tabs v-model="tab">
      <el-tab-pane label="登录日志" name="login">
        <el-table :data="loginRows" border v-loading="loading">
          <el-table-column prop="username" label="用户" width="120" />
          <el-table-column prop="loginTime" label="时间" width="180" />
          <el-table-column prop="ip" label="IP" width="140" />
          <el-table-column prop="status" label="结果" width="100" />
          <el-table-column prop="message" label="说明" />
        </el-table>
      </el-tab-pane>
      <el-tab-pane label="操作日志" name="oper">
        <el-table :data="operRows" border>
          <el-table-column prop="moduleName" label="模块" width="120" />
          <el-table-column prop="operationDesc" label="描述" />
          <el-table-column prop="createTime" label="时间" width="180" />
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </el-card>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import http from '@/api/http'

const tab = ref('login')
const loading = ref(false)
const loginRows = ref([])
const operRows = ref([])

async function loadLogin() {
  loading.value = true
  try {
    const data = await http.get('/admin/logs/login', { params: { current: 1, size: 50 } })
    loginRows.value = data.records
  } finally {
    loading.value = false
  }
}

async function loadOper() {
  const data = await http.get('/admin/logs/oper', { params: { current: 1, size: 50 } })
  operRows.value = data.records
}

watch(tab, (v) => { if (v === 'login') loadLogin(); else loadOper() })
onMounted(loadLogin)

async function exportLogin() {
  const token = localStorage.getItem('token')
  const res = await fetch('/api/admin/logs/login/export', {
    headers: { Authorization: 'Bearer ' + token }
  })
  const blob = await res.blob()
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = 'login_logs.csv'
  a.click()
}

async function exportOper() {
  const token = localStorage.getItem('token')
  const res = await fetch('/api/admin/logs/oper/export', {
    headers: { Authorization: 'Bearer ' + token }
  })
  const blob = await res.blob()
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = 'oper_logs.csv'
  a.click()
}
</script>
