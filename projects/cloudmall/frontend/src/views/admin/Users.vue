<template>
  <div class="admin-card">
    <div class="toolbar">
      <el-input v-model="query.keyword" placeholder="账号 / 昵称" clearable style="width: 200px"
                @keyup.enter="reload" @clear="reload" />
      <el-select v-model="query.role" placeholder="全部角色" clearable style="width: 140px">
        <el-option label="消费者" :value="0" />
        <el-option label="商家" :value="1" />
        <el-option label="管理员" :value="2" />
      </el-select>
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
        <el-option label="正常" :value="1" />
        <el-option label="禁用" :value="0" />
      </el-select>
      <el-button type="primary" @click="reload">查询</el-button>
      <el-button @click="resetQuery">重置</el-button>
      <div class="spacer" />
      <span class="text-muted">共 {{ total }} 位用户</span>
    </div>

    <el-table v-loading="loading" :data="rows">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column label="用户" min-width="220">
        <template #default="{ row }">
          <div class="user-cell">
            <el-avatar :size="34" :src="row.avatar || ''">{{ (row.nickname || row.username).slice(0, 1) }}</el-avatar>
            <div>
              <div class="name">{{ row.nickname || row.username }}</div>
              <div class="text-muted">@{{ row.username }}</div>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="phone" label="手机号" width="140" />
      <el-table-column label="角色" width="150">
        <template #default="{ row }">
          <el-select :model-value="row.role" size="small" style="width: 110px"
                     @change="(value) => changeRole(row, value)">
            <el-option label="消费者" :value="0" />
            <el-option label="商家" :value="1" />
            <el-option label="管理员" :value="2" />
          </el-select>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-switch :model-value="row.status === 1" @change="(value) => changeStatus(row, value)" />
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="注册时间" width="170" />
      <el-table-column label="操作" width="130" align="center">
        <template #default="{ row }">
          <el-button link type="danger" @click="resetPassword(row)">重置密码</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination v-model:current-page="query.pageNum" background layout="prev, pager, next, total"
                     :page-size="query.pageSize" :total="total" @current-change="load" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { userApi } from '../../api'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ pageNum: 1, pageSize: 10, keyword: '', role: null, status: null })

async function load() {
  loading.value = true
  try {
    const data = await userApi.page({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      keyword: query.keyword || undefined,
      role: query.role === '' || query.role === null ? undefined : query.role,
      status: query.status === '' || query.status === null ? undefined : query.status
    })
    rows.value = data.list
    total.value = data.total
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

function reload() {
  query.pageNum = 1
  load()
}

function resetQuery() {
  query.keyword = ''
  query.role = null
  query.status = null
  reload()
}

async function changeRole(row, role) {
  try {
    await userApi.setRole(row.id, role)
    row.role = role
    ElMessage.success('角色已更新')
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function changeStatus(row, value) {
  try {
    await userApi.setStatus(row.id, value ? 1 : 0)
    row.status = value ? 1 : 0
    ElMessage.success('状态已更新')
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function resetPassword(row) {
  try {
    await ElMessageBox.confirm(`确定将「${row.nickname || row.username}」的密码重置为 123456 吗？`, '重置密码', {
      type: 'warning'
    })
    await userApi.resetPassword(row.id)
    ElMessage.success('密码已重置为 123456')
  } catch (e) {
    if (e instanceof Error) ElMessage.error(e.message)
  }
}

onMounted(load)
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
  flex-wrap: wrap;
}

.spacer {
  flex: 1;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.name {
  font-size: 13px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
