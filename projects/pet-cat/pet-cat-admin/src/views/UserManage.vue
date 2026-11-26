<template>
  <div class="user-manage">
    <div class="page-head">
      <h2>用户管理</h2>
      <p>查看平台注册用户，管理账号的启用与禁用状态</p>
    </div>

    <div class="panel">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索账号 / 昵称 / 手机号"
          clearable
          style="width: 240px"
          :prefix-icon="Search"
          @keyup.enter="search"
          @clear="search"
        />
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 132px">
          <el-option label="正常使用" :value="1" />
          <el-option label="已禁用" :value="0" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
        <div class="grow"></div>
        <span class="toolbar-hint">共 {{ total }} 位注册用户</span>
      </div>

      <el-table v-loading="loading" :data="list" style="width: 100%">
        <el-table-column label="用户" min-width="200">
          <template #default="{ row }">
            <div class="user-cell">
              <img v-if="row.avatar" :src="row.avatar" class="avatar" alt="" />
              <div v-else class="avatar avatar-text">{{ (row.nickname || row.username || '用').slice(0, 1) }}</div>
              <div>
                <div class="cell-title">{{ row.nickname || '未设置昵称' }}</div>
                <div class="cell-sub">账号 {{ row.username }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="编号" width="80">
          <template #default="{ row }">
            <span class="mono">#{{ row.id }}</span>
          </template>
        </el-table-column>
        <el-table-column label="手机号" width="136">
          <template #default="{ row }">
            <span class="mono">{{ row.phone || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="性别" width="80">
          <template #default="{ row }">{{ genderText(row.gender) }}</template>
        </el-table-column>
        <el-table-column label="注册时间" width="160">
          <template #default="{ row }">
            <span class="time-text">{{ row.createTime || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="最后登录" width="160">
          <template #default="{ row }">
            <span class="time-text">{{ row.lastLoginTime || '从未登录' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="账号状态" width="150">
          <template #default="{ row }">
            <div class="status-cell">
              <el-switch
                :model-value="row.status === 1"
                :loading="switchingId === row.id"
                @change="(val) => toggleStatus(row, val)"
              />
              <span>{{ row.status === 1 ? '正常' : '已禁用' }}</span>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.page"
          background
          layout="total, prev, pager, next"
          :page-size="query.size"
          :total="total"
          @current-change="load"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { getUsers, setUserStatus } from '../api'

defineOptions({ name: 'UserManage' })

const list = ref([])
const total = ref(0)
const loading = ref(false)
const switchingId = ref(null)
const query = reactive({ page: 1, size: 10, keyword: '', status: null })

function genderText(gender) {
  if (gender === 1) return '男'
  if (gender === 2) return '女'
  return '未设置'
}

async function load() {
  loading.value = true
  try {
    const res = await getUsers({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined,
      status: query.status === null ? undefined : query.status
    })
    list.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (e) {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

function resetQuery() {
  query.keyword = ''
  query.status = null
  query.page = 1
  load()
}

async function toggleStatus(row, checked) {
  if (!checked) {
    try {
      await ElMessageBox.confirm(
        `禁用后「${row.nickname || row.username}」将无法登录平台，确定继续吗？`,
        '禁用账号',
        { confirmButtonText: '确认禁用', cancelButtonText: '取消', type: 'warning' }
      )
    } catch (e) {
      return
    }
  }
  switchingId.value = row.id
  try {
    await setUserStatus(row.id, checked ? 1 : 0)
    row.status = checked ? 1 : 0
    ElMessage.success(checked ? '已启用该用户' : '已禁用该用户')
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  } finally {
    switchingId.value = null
  }
}

onMounted(load)
</script>

<style scoped>
.toolbar-hint {
  color: var(--ink-4);
  font-size: 12px;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 11px;
}

.avatar {
  width: 38px;
  height: 38px;
  flex: 0 0 38px;
  border-radius: 50%;
  object-fit: cover;
  background: var(--orange-l);
  font-size: 12px;
}

.avatar-text {
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--orange-d);
  font-weight: 700;
}

.mono {
  color: var(--ink-3);
  font-family: "Times New Roman", Georgia, serif;
  font-size: 13.5px;
}

.time-text {
  color: var(--ink-3);
  font-size: 12.5px;
}

.status-cell {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--ink-3);
  font-size: 12px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  padding: 14px 20px;
  border-top: 1px solid var(--line);
}
</style>
