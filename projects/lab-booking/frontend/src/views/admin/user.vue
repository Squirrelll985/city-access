<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <div class="page-title">用户管理</div>
        <div class="page-desc">管理学生与管理员账号，可启用 / 禁用账号或重置密码为 123456</div>
      </div>
      <el-button :loading="loading" @click="loadData">
        <el-icon><Refresh /></el-icon>刷新
      </el-button>
    </div>

    <PageCard>
      <div class="filter-bar">
        <el-input
          v-model="filters.keyword"
          placeholder="搜索用户名 / 姓名 / 学号"
          clearable
          :prefix-icon="Search"
          style="width: 250px"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select v-model="filters.role" placeholder="全部角色" clearable style="width: 150px" @change="handleSearch">
          <el-option v-for="item in ROLE_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" @click="handleSearch">
          <el-icon><Search /></el-icon>查询
        </el-button>
        <el-button @click="handleReset">
          <el-icon><RefreshLeft /></el-icon>重置
        </el-button>
      </div>
    </PageCard>

    <PageCard :padding="false">
      <el-table v-loading="loading" :data="records" :fit="true" style="width: 100%">
        <el-table-column label="用户" min-width="180">
          <template #default="{ row }">
            <div class="user-cell">
              <el-avatar :size="36" :src="row.avatar ? resolveFileUrl(row.avatar) : undefined" class="user-avatar">
                {{ avatarText(row.realName || row.username) }}
              </el-avatar>
              <div class="user-main">
                <b>
                  {{ row.realName || '-' }}
                  <el-tag
                    :type="getDict(ROLE_MAP, row.role).type"
                    effect="plain"
                    size="small"
                    class="role-tag"
                  >
                    {{ getDict(ROLE_MAP, row.role).label }}
                  </el-tag>
                </b>
                <small>@{{ row.username }}</small>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="studentNo" label="学号 / 工号" width="115">
          <template #default="{ row }">{{ row.studentNo || '-' }}</template>
        </el-table-column>

        <el-table-column prop="phone" label="手机号" width="120">
          <template #default="{ row }">{{ row.phone || '-' }}</template>
        </el-table-column>

        <el-table-column prop="email" label="邮箱" min-width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ row.email || '-' }}</template>
        </el-table-column>

        <el-table-column label="信用分" width="90" align="center">
          <template #default="{ row }">
            <span class="credit" :class="{ 'is-low': Number(row.creditScore) < 60 }">
              {{ row.creditScore ?? 100 }}
            </span>
          </template>
        </el-table-column>

        <el-table-column label="账号状态" width="110" align="center">
          <template #default="{ row }">
            <el-switch
              :model-value="row.status"
              :active-value="1"
              :inactive-value="0"
              :disabled="row.id === userStore.user?.id"
              inline-prompt
              active-text="启用"
              inactive-text="禁用"
              @change="(value) => handleStatusChange(row, value)"
            />
          </template>
        </el-table-column>

        <el-table-column label="注册时间" width="105">
          <template #default="{ row }">{{ formatShortTime(row.createTime) }}</template>
        </el-table-column>

        <el-table-column label="操作" width="110" align="center" fixed="right">
          <template #default="{ row }">
            <el-button type="warning" link size="small" @click="handleResetPassword(row)">
              重置密码
            </el-button>
          </template>
        </el-table-column>

        <template #empty>
          <EmptyState description="没有符合条件的用户" />
        </template>
      </el-table>

      <div class="pagination-inner">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          :layout="isMobile ? 'prev, pager, next' : 'total, sizes, prev, pager, next, jumper'"
          background
          @current-change="loadData"
          @size-change="handleSizeChange"
        />
      </div>
    </PageCard>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageCard from '@/components/PageCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import {
  getUsers,
  updateUserStatus,
  resetUserPassword
} from '@/api/user'
import { useUserStore } from '@/stores/user'
import { ROLE_MAP, ROLE_OPTIONS, getDict } from '@/utils/dict'
import { avatarText, formatShortTime, resolveFileUrl } from '@/utils/format'
import { isMobile as isMobileRef } from '@/utils/device'
import { Search } from '@element-plus/icons-vue'

const userStore = useUserStore()
const isMobile = computed(() => isMobileRef.value)

const filters = reactive({ keyword: '', role: '' })
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)

async function loadData() {
  loading.value = true
  try {
    const data = await getUsers({
      page: page.value,
      size: size.value,
      keyword: filters.keyword || undefined,
      role: filters.role || undefined
    })
    records.value = data?.records || []
    total.value = data?.total || 0
  } catch (e) {
    records.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.value = 1
  loadData()
}

function handleReset() {
  filters.keyword = ''
  filters.role = ''
  page.value = 1
  loadData()
}

function handleSizeChange() {
  page.value = 1
  loadData()
}

async function handleStatusChange(row, value) {
  const action = value === 1 ? '启用' : '禁用'
  try {
    await ElMessageBox.confirm(
      `确定要${action}用户「${row.realName || row.username}」吗？${
        value === 0 ? '禁用后该账号将无法登录系统。' : ''
      }`,
      `${action}账号`,
      { confirmButtonText: `确定${action}`, cancelButtonText: '取消', type: 'warning' }
    )
  } catch (e) {
    return
  }
  try {
    await updateUserStatus(row.id, value)
    row.status = value
    ElMessage.success(`已${action}该账号`)
  } catch (e) {
    // 统一错误提示
  }
}

async function handleResetPassword(row) {
  try {
    await ElMessageBox.confirm(
      `确定要重置「${row.realName || row.username}」的登录密码吗？重置后密码为 123456，请及时通知本人修改。`,
      '重置密码',
      { confirmButtonText: '确定重置', cancelButtonText: '取消', type: 'warning' }
    )
  } catch (e) {
    return
  }
  try {
    await resetUserPassword(row.id)
    ElMessage.success('密码已重置为 123456')
  } catch (e) {
    // 统一错误提示
  }
}

onMounted(loadData)
</script>

<style scoped>
.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-avatar {
  background: linear-gradient(135deg, #2f6bff, #6b96ff);
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  flex-shrink: 0;
}

.user-main b {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #22314a;
  font-weight: 600;
}

.role-tag {
  transform: scale(0.92);
}

.user-main small {
  display: block;
  font-size: 11px;
  color: var(--text-muted);
  margin-top: 3px;
}

.credit {
  font-size: 13px;
  font-weight: 600;
  color: #21a675;
}

.credit.is-low {
  color: #f56c6c;
}

.pagination-inner {
  display: flex;
  justify-content: flex-end;
  padding: 16px 20px 20px;
}

@media (max-width: 768px) {
  .pagination-inner {
    justify-content: center;
    padding: 14px 12px 16px;
  }
}
</style>
