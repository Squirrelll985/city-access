<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <div class="page-title">预约审核</div>
        <div class="page-desc">审核学生提交的设备预约申请，驳回时需填写原因并通知申请人</div>
      </div>
      <el-button :loading="loading" @click="loadData">
        <el-icon><Refresh /></el-icon>刷新
      </el-button>
    </div>

    <PageCard>
      <div class="filter-bar">
        <el-input
          v-model="filters.keyword"
          placeholder="搜索设备名 / 预约人 / 单号"
          clearable
          :prefix-icon="Search"
          style="width: 230px"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select v-model="filters.status" placeholder="全部状态" clearable style="width: 150px" @change="handleSearch">
          <el-option
            v-for="item in RESERVATION_STATUS_OPTIONS"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
        <el-date-picker
          v-model="filters.date"
          type="date"
          placeholder="预约日期"
          value-format="YYYY-MM-DD"
          format="YYYY-MM-DD"
          clearable
          style="width: 160px"
          @change="handleSearch"
        />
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
        <el-table-column prop="orderNo" label="预约单号" width="125">
          <template #default="{ row }">
            <span class="order-no">{{ row.orderNo || '-' }}</span>
            <el-tooltip v-if="row.attachment" content="含说明附件，点击查看详情" placement="top">
              <el-icon class="attach-icon" @click.stop="openDetail(row)"><Paperclip /></el-icon>
            </el-tooltip>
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

        <el-table-column label="设备" min-width="150">
          <template #default="{ row }">
            <div class="cell-main">
              <b>{{ row.deviceName || '-' }}</b>
              <small>{{ row.deviceCode || '' }}<span v-if="row.location"> · {{ row.location }}</span></small>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="预约时段" width="135">
          <template #default="{ row }">
            <div class="cell-main">
              <b>{{ row.reserveDate || '-' }}</b>
              <small>{{ row.startTime }} - {{ row.endTime }}</small>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="purpose" label="用途" min-width="120" show-overflow-tooltip>
          <template #default="{ row }">{{ row.purpose || '-' }}</template>
        </el-table-column>

        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag
              :type="getDict(RESERVATION_STATUS_MAP, row.status).type"
              :class="getDict(RESERVATION_STATUS_MAP, row.status).className"
              effect="light"
            >
              {{ getDict(RESERVATION_STATUS_MAP, row.status).label }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="createTime" label="提交" width="100">
          <template #default="{ row }">{{ formatShortTime(row.createTime) }}</template>
        </el-table-column>

        <el-table-column label="操作" width="160" align="center" fixed="right">
          <template #default="{ row }">
            <div class="row-actions">
              <el-button type="primary" link size="small" @click="openDetail(row)">详情</el-button>
              <el-button
                v-if="row.status === 'PENDING'"
                type="success"
                link
                size="small"
                @click="handleApprove(row)"
              >
                通过
              </el-button>
              <el-button
                v-if="row.status === 'PENDING'"
                type="danger"
                link
                size="small"
                @click="openReject(row)"
              >
                驳回
              </el-button>
              <span v-if="row.status !== 'PENDING'" class="text-muted">已处理</span>
            </div>
          </template>
        </el-table-column>

        <template #empty>
          <EmptyState description="没有符合条件的预约申请" />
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
    <el-dialog v-model="rejectVisible" title="驳回预约申请" width="480px" :close-on-click-modal="false">
      <div v-if="currentRow" class="reject-summary">
        <span>申请人：<b>{{ currentRow.userName }}</b></span>
        <span>设备：<b>{{ currentRow.deviceName }}</b></span>
        <span>{{ currentRow.reserveDate }} {{ currentRow.startTime }} - {{ currentRow.endTime }}</span>
      </div>
      <el-form ref="rejectFormRef" :model="rejectForm" :rules="rejectRules" label-position="top">
        <el-form-item label="驳回原因" prop="reason">
          <el-input
            v-model="rejectForm.reason"
            type="textarea"
            :rows="4"
            maxlength="200"
            show-word-limit
            placeholder="请填写驳回原因，将展示给申请人（必填）"
          />
        </el-form-item>
      </el-form>
      <el-alert type="warning" :closable="false" show-icon title="驳回后将向申请人发送站内通知" />
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="rejecting" @click="submitReject">确认驳回</el-button>
      </template>
    </el-dialog>

    <!-- 详情抽屉 -->
    <el-drawer v-model="detailVisible" title="预约详情" size="480px">
      <div v-loading="detailLoading" class="detail-body">
        <template v-if="detail">
          <div class="detail-head">
            <div>
              <div class="detail-device">{{ detail.deviceName || '-' }}</div>
              <div class="detail-code">{{ detail.deviceCode || '' }} · {{ detail.orderNo || '' }}</div>
            </div>
            <el-tag
              :type="getDict(RESERVATION_STATUS_MAP, detail.status).type"
              :class="getDict(RESERVATION_STATUS_MAP, detail.status).className"
              effect="light"
              size="large"
            >
              {{ getDict(RESERVATION_STATUS_MAP, detail.status).label }}
            </el-tag>
          </div>

          <el-alert
            v-if="detail.status === 'REJECTED'"
            type="error"
            :closable="false"
            show-icon
            class="mb-16"
            title="该预约已被驳回"
            :description="detail.rejectReason || '未填写驳回原因'"
          />

          <el-descriptions :column="1" border class="detail-desc">
            <el-descriptions-item label="预约单号">{{ detail.orderNo || '-' }}</el-descriptions-item>
            <el-descriptions-item label="申请人">
              {{ detail.userName || '-' }}
              <span class="text-muted" v-if="detail.userNo">（{{ detail.userNo }}）</span>
            </el-descriptions-item>
            <el-descriptions-item label="设备名称">{{ detail.deviceName || '-' }}</el-descriptions-item>
            <el-descriptions-item label="设备编号">{{ detail.deviceCode || '-' }}</el-descriptions-item>
            <el-descriptions-item label="存放位置">{{ detail.location || '-' }}</el-descriptions-item>
            <el-descriptions-item label="预约日期">{{ detail.reserveDate || '-' }}</el-descriptions-item>
            <el-descriptions-item label="预约时段">
              {{ detail.startTime || '-' }} - {{ detail.endTime || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="使用用途">{{ detail.purpose || '-' }}</el-descriptions-item>
            <el-descriptions-item label="提交时间">{{ formatDateTimeFull(detail.createTime) }}</el-descriptions-item>
            <el-descriptions-item label="审批时间">{{ formatDateTimeFull(detail.approveTime) }}</el-descriptions-item>
            <el-descriptions-item label="签到时间">{{ formatDateTimeFull(detail.checkinTime) }}</el-descriptions-item>
            <el-descriptions-item label="归还时间">{{ formatDateTimeFull(detail.returnTime) }}</el-descriptions-item>
            <el-descriptions-item v-if="detail.rejectReason" label="驳回原因">
              <span class="text-danger">{{ detail.rejectReason }}</span>
            </el-descriptions-item>
          </el-descriptions>

          <div class="detail-attach">
            <div class="attach-title">说明附件</div>
            <el-image
              v-if="detail.attachment"
              class="attach-img"
              :src="resolveFileUrl(detail.attachment)"
              :preview-src-list="[resolveFileUrl(detail.attachment)]"
              preview-teleported
              fit="cover"
            >
              <template #error>
                <div class="attach-error"><el-icon><Picture /></el-icon>图片加载失败</div>
              </template>
            </el-image>
            <div v-else class="attach-empty">申请人未上传附件</div>
          </div>

          <div v-if="detail.status === 'PENDING'" class="drawer-actions">
            <el-button type="success" @click="handleApprove(detail)">通过申请</el-button>
            <el-button type="danger" plain @click="openReject(detail)">驳回申请</el-button>
          </div>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageCard from '@/components/PageCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import {
  getReservations,
  getReservation,
  auditReservation
} from '@/api/reservation'
import { RESERVATION_STATUS_MAP, RESERVATION_STATUS_OPTIONS, getDict } from '@/utils/dict'
import { formatDateTimeFull, formatShortTime, resolveFileUrl } from '@/utils/format'
import { isMobile as isMobileRef } from '@/utils/device'
import { Search } from '@element-plus/icons-vue'

const isMobile = computed(() => isMobileRef.value)

const filters = reactive({
  keyword: '',
  status: '',
  date: ''
})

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

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref(null)

async function loadData() {
  loading.value = true
  try {
    const data = await getReservations({
      page: page.value,
      size: size.value,
      keyword: filters.keyword || undefined,
      status: filters.status || undefined,
      date: filters.date || undefined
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
  filters.date = ''
  page.value = 1
  loadData()
}

function handleSizeChange() {
  page.value = 1
  loadData()
}

async function openDetail(row) {
  detail.value = row
  detailVisible.value = true
  detailLoading.value = true
  try {
    const data = await getReservation(row.id)
    if (data) detail.value = { ...row, ...data }
  } catch (e) {
    // 使用列表数据兜底
  } finally {
    detailLoading.value = false
  }
}

async function handleApprove(row) {
  try {
    await ElMessageBox.confirm(
      `确认通过「${row.userName || '该学生'}」对「${row.deviceName}」的预约申请吗？`,
      '通过预约',
      { confirmButtonText: '确认通过', cancelButtonText: '取消', type: 'success' }
    )
  } catch (e) {
    return
  }
  try {
    await auditReservation(row.id, { approve: true, reason: '' })
    ElMessage.success('已通过该预约申请')
    detailVisible.value = false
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
    await auditReservation(currentRow.value.id, {
      approve: false,
      reason: rejectForm.reason.trim()
    })
    ElMessage.success('已驳回该预约申请')
    rejectVisible.value = false
    detailVisible.value = false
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
.order-no {
  font-family: Consolas, Monaco, monospace;
  font-size: 12px;
  color: #3a5a8c;
}

.attach-icon {
  margin-left: 5px;
  color: var(--brand);
  font-size: 13px;
  vertical-align: -1px;
  cursor: pointer;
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

.row-actions {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 2px;
  flex-wrap: wrap;
}

.mini-img {
  width: 34px;
  height: 34px;
  border-radius: 6px;
  border: 1px solid var(--border);
}

.mini-img-error {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #c0ccdb;
  background: #f6f8fc;
}

.pagination-inner {
  display: flex;
  justify-content: flex-end;
  padding: 16px 20px 20px;
}

.reject-summary {
  display: flex;
  flex-direction: column;
  gap: 5px;
  padding: 10px 12px;
  background: #f8fafd;
  border: 1px solid var(--border-light);
  border-radius: 8px;
  margin-bottom: 16px;
  font-size: 12px;
  color: var(--text-sub);
}

.reject-summary b {
  color: #24334b;
}

.detail-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 16px;
  margin-bottom: 16px;
  border-bottom: 1px dashed var(--border);
}

.detail-device {
  font-size: 17px;
  font-weight: 700;
  color: #1b2a42;
}

.detail-code {
  margin-top: 5px;
  font-size: 12px;
  color: var(--text-muted);
  font-family: Consolas, Monaco, monospace;
}

.detail-desc :deep(.el-descriptions__cell) {
  font-size: 12px;
}

.detail-attach {
  margin-top: 18px;
}

.attach-title {
  font-size: 13px;
  font-weight: 600;
  color: #2c3e57;
  margin-bottom: 10px;
}

.attach-img {
  width: 100%;
  max-height: 220px;
  border-radius: 8px;
  border: 1px solid var(--border);
  overflow: hidden;
}

.attach-error {
  width: 100%;
  height: 120px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  background: #f7f9fc;
  color: var(--text-muted);
  font-size: 12px;
}

.attach-empty {
  font-size: 12px;
  color: var(--text-muted);
  background: #f8fafd;
  border: 1px dashed var(--border);
  border-radius: 8px;
  padding: 22px;
  text-align: center;
}

.drawer-actions {
  display: flex;
  gap: 10px;
  margin-top: 22px;
  padding-top: 18px;
  border-top: 1px dashed var(--border);
}

@media (max-width: 768px) {
  .pagination-inner {
    justify-content: center;
    padding: 14px 12px 16px;
  }
}
</style>
