<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <div class="page-title">领用审核</div>
        <div class="page-desc">审核学生提交的耗材领用申请，通过时将自动扣减库存</div>
      </div>
      <el-button :loading="loading" @click="loadData">
        <el-icon><Refresh /></el-icon>刷新
      </el-button>
    </div>

    <PageCard>
      <div class="filter-bar">
        <el-input
          v-model="filters.keyword"
          placeholder="搜索耗材 / 申请人"
          clearable
          :prefix-icon="Search"
          style="width: 230px"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select v-model="filters.status" placeholder="全部状态" clearable style="width: 150px" @change="handleSearch">
          <el-option
            v-for="item in RECORD_STATUS_OPTIONS"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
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
        <el-table-column label="耗材名称" min-width="150">
          <template #default="{ row }">
            <div class="consumable-cell">
              <span class="record-icon"><el-icon><Box /></el-icon></span>
              <div class="cell-main">
                <b>{{ row.consumableName || '-' }}</b>
                <small>记录编号 #{{ row.id }}</small>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="申请人" width="110">
          <template #default="{ row }">
            <div class="cell-main">
              <b>{{ row.userName || '-' }}</b>
              <small>{{ row.userNo || '未填写学号' }}</small>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="数量 / 类型" width="110" align="center">
          <template #default="{ row }">
            <div class="qty-cell">
              <div>
                <span class="qty">{{ row.quantity }}</span>
                <span class="text-muted"> {{ row.unit || '' }}</span>
              </div>
              <el-tag
                v-if="row.type"
                :type="getDict(RECORD_TYPE_MAP, row.type).type"
                effect="plain"
                size="small"
              >
                {{ getDict(RECORD_TYPE_MAP, row.type).label }}
              </el-tag>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="remark" label="申领说明" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">{{ row.remark || '-' }}</template>
        </el-table-column>

        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="getDict(RECORD_STATUS_MAP, row.status).type" effect="light">
              {{ getDict(RECORD_STATUS_MAP, row.status).label }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="审批意见" min-width="120" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.reason || row.rejectReason" class="text-danger">
              {{ row.reason || row.rejectReason }}
            </span>
            <span v-else class="text-muted">-</span>
          </template>
        </el-table-column>

        <el-table-column label="申请时间" width="105">
          <template #default="{ row }">{{ formatShortTime(row.createTime) }}</template>
        </el-table-column>

        <el-table-column label="操作" width="130" align="center" fixed="right">
          <template #default="{ row }">
            <div class="row-actions">
              <template v-if="row.status === 'PENDING'">
                <el-button type="success" link size="small" @click="handleApprove(row)">通过</el-button>
                <el-button type="danger" link size="small" @click="openReject(row)">驳回</el-button>
              </template>
              <span v-else class="text-muted">已处理</span>
            </div>
          </template>
        </el-table-column>

        <template #empty>
          <EmptyState description="暂无领用申请记录" />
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

    <!-- 驳回弹窗 -->
    <el-dialog v-model="rejectVisible" title="驳回领用申请" width="460px" :close-on-click-modal="false">
      <div v-if="currentRow" class="reject-summary">
        申请人：<b>{{ currentRow.userName }}</b> · 耗材：<b>{{ currentRow.consumableName }}</b> ·
        {{ currentRow.quantity }} {{ currentRow.unit || '' }}
      </div>
      <el-form ref="rejectFormRef" :model="rejectForm" :rules="rejectRules" label-position="top">
        <el-form-item label="驳回原因" prop="reason">
          <el-input
            v-model="rejectForm.reason"
            type="textarea"
            :rows="4"
            maxlength="200"
            show-word-limit
            placeholder="请填写驳回原因（必填），将通知申请人"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="rejecting" @click="submitReject">确认驳回</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageCard from '@/components/PageCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import {
  getConsumableRecords,
  auditConsumableRecord
} from '@/api/consumable'
import {
  RECORD_STATUS_MAP,
  RECORD_STATUS_OPTIONS,
  RECORD_TYPE_MAP,
  getDict
} from '@/utils/dict'
import { formatShortTime } from '@/utils/format'
import { isMobile as isMobileRef } from '@/utils/device'
import { Search } from '@element-plus/icons-vue'

const isMobile = computed(() => isMobileRef.value)

const filters = reactive({ keyword: '', status: '' })
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)

const rejectVisible = ref(false)
const rejecting = ref(false)
const currentRow = ref(null)
const rejectFormRef = ref(null)
const rejectForm = reactive({ reason: '' })

const rejectRules = {
  reason: [
    { required: true, message: '请填写驳回原因', trigger: 'blur' },
    { min: 2, max: 200, message: '驳回原因需 2 - 200 字', trigger: 'blur' }
  ]
}

async function loadData() {
  loading.value = true
  try {
    const data = await getConsumableRecords({
      page: page.value,
      size: size.value,
      keyword: filters.keyword || undefined,
      status: filters.status || undefined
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
  filters.status = ''
  page.value = 1
  loadData()
}

function handleSizeChange() {
  page.value = 1
  loadData()
}

async function handleApprove(row) {
  try {
    await ElMessageBox.confirm(
      `确认通过「${row.userName || '该学生'}」领用 ${row.quantity} ${row.unit || ''}「${row.consumableName}」吗？通过后将扣减库存。`,
      '通过领用申请',
      { confirmButtonText: '确认通过', cancelButtonText: '取消', type: 'success' }
    )
  } catch (e) {
    return
  }
  try {
    await auditConsumableRecord(row.id, { approve: true, reason: '' })
    ElMessage.success('已通过该领用申请')
    loadData()
  } catch (e) {
    // 统一错误提示
  }
}

function openReject(row) {
  currentRow.value = row
  rejectForm.reason = ''
  rejectVisible.value = true
  rejectFormRef.value?.clearValidate()
}

async function submitReject() {
  if (!rejectFormRef.value) return
  try {
    await rejectFormRef.value.validate()
  } catch (e) {
    return
  }
  rejecting.value = true
  try {
    await auditConsumableRecord(currentRow.value.id, {
      approve: false,
      reason: rejectForm.reason.trim()
    })
    ElMessage.success('已驳回该领用申请')
    rejectVisible.value = false
    loadData()
  } catch (e) {
    // 统一错误提示
  } finally {
    rejecting.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.consumable-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.record-icon {
  width: 34px;
  height: 34px;
  border-radius: 8px;
  background: #eef4ff;
  color: #6f96e0;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.cell-main b {
  display: block;
  font-size: 13px;
  color: #22314a;
  font-weight: 600;
}

.cell-main small {
  display: block;
  font-size: 11px;
  color: var(--text-muted);
  margin-top: 2px;
}

.qty {
  font-weight: 600;
  color: #2c3e57;
}

.qty-cell {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.row-actions {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 2px;
}

.pagination-inner {
  display: flex;
  justify-content: flex-end;
  padding: 16px 20px 20px;
}

.reject-summary {
  padding: 10px 12px;
  background: #f8fafd;
  border: 1px solid var(--border-light);
  border-radius: 8px;
  margin-bottom: 16px;
  font-size: 12px;
  color: var(--text-sub);
  line-height: 1.7;
}

.reject-summary b {
  color: #24334b;
}

@media (max-width: 768px) {
  .pagination-inner {
    justify-content: center;
    padding: 14px 12px 16px;
  }
}
</style>
