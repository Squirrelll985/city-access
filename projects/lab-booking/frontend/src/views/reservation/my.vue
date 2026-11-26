<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <div class="page-title">我的预约</div>
        <div class="page-desc">查看预约进度，支持取消、签到、归还操作，逾期未还会影响信用分</div>
      </div>
      <div class="header-extra">
        <el-button :loading="loading" @click="loadData">
          <el-icon><Refresh /></el-icon>刷新
        </el-button>
        <el-button type="primary" @click="router.push('/devices')">
          <el-icon><Plus /></el-icon>新建预约
        </el-button>
      </div>
    </div>

    <PageCard :padding="false">
      <div class="tabs-wrap">
        <el-tabs v-model="activeStatus" @tab-change="handleTabChange">
          <el-tab-pane label="全部" name="" />
          <el-tab-pane v-for="item in RESERVATION_STATUS_OPTIONS" :key="item.value" :label="item.label" :name="item.value" />
        </el-tabs>
      </div>

      <el-table v-loading="loading" :data="records" :fit="true" style="width: 100%">
        <el-table-column prop="orderNo" label="预约单号" width="120">
          <template #default="{ row }">
            <span class="order-no">{{ row.orderNo || '-' }}</span>
          </template>
        </el-table-column>

        <el-table-column label="设备信息" min-width="150">
          <template #default="{ row }">
            <div class="cell-main">
              <b>{{ row.deviceName || '-' }}</b>
              <small>{{ row.deviceCode || '' }}<span v-if="row.location"> · {{ row.location }}</span></small>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="预约时间" min-width="135">
          <template #default="{ row }">
            <div class="cell-main">
              <b>{{ row.reserveDate || '-' }}</b>
              <small>{{ row.startTime }} - {{ row.endTime }}</small>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="purpose" label="使用用途" min-width="140" show-overflow-tooltip>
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

        <el-table-column prop="createTime" label="提交时间" width="105">
          <template #default="{ row }">{{ formatShortTime(row.createTime) }}</template>
        </el-table-column>

        <el-table-column label="操作" width="180" align="center" fixed="right">
          <template #default="{ row }">
            <div class="row-actions">
              <el-button type="primary" link size="small" @click="openDetail(row)">详情</el-button>
              <el-button
                v-if="['PENDING', 'APPROVED'].includes(row.status)"
                type="warning"
                link
                size="small"
                @click="handleCancel(row)"
              >
                取消
              </el-button>
              <el-button
                v-if="row.status === 'APPROVED'"
                type="success"
                link
                size="small"
                @click="handleCheckin(row)"
              >
                签到
              </el-button>
              <el-button
                v-if="['USING', 'OVERDUE'].includes(row.status)"
                type="success"
                link
                size="small"
                @click="handleReturn(row)"
              >
                归还
              </el-button>
              <span
                v-if="!['PENDING', 'APPROVED', 'USING', 'OVERDUE'].includes(row.status)"
                class="text-muted"
              >
                已完成
              </span>
            </div>
          </template>
        </el-table-column>

        <template #empty>
          <EmptyState description="暂无预约记录，去预约一台设备吧">
            <el-button type="primary" plain @click="router.push('/devices')">前往设备预约</el-button>
          </EmptyState>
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

    <!-- 详情抽屉 -->
    <el-drawer v-model="detailVisible" title="预约详情" size="480px" :destroy-on-close="false">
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

          <el-alert
            v-if="detail.status === 'OVERDUE'"
            type="warning"
            :closable="false"
            show-icon
            class="mb-16"
            title="该预约已逾期，请尽快归还设备，逾期将扣除信用分"
          />

          <el-descriptions :column="1" border class="detail-desc">
            <el-descriptions-item label="预约单号">{{ detail.orderNo || '-' }}</el-descriptions-item>
            <el-descriptions-item label="申请人">
              {{ detail.userName || userStore.displayName }}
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
            <div v-else class="attach-empty">未上传附件</div>
          </div>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageCard from '@/components/PageCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import {
  getMyReservations,
  getReservation,
  cancelReservation,
  checkinReservation,
  returnReservation
} from '@/api/reservation'
import { useUserStore } from '@/stores/user'
import { RESERVATION_STATUS_MAP, RESERVATION_STATUS_OPTIONS, getDict } from '@/utils/dict'
import { formatDateTimeFull, formatShortTime, resolveFileUrl } from '@/utils/format'
import { isMobile as isMobileRef } from '@/utils/device'

const router = useRouter()
const userStore = useUserStore()

const isMobile = computed(() => isMobileRef.value)
const activeStatus = ref('')
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref(null)

async function loadData() {
  loading.value = true
  try {
    const data = await getMyReservations({
      page: page.value,
      size: size.value,
      status: activeStatus.value || undefined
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

function handleTabChange() {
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
    // 详情接口失败时仍展示列表中的数据
  } finally {
    detailLoading.value = false
  }
}

async function handleCancel(row) {
  try {
    await ElMessageBox.confirm(
      '距离开始不足 2 小时取消将扣除 5 点信用分，确定要取消该预约吗？',
      '取消预约',
      { confirmButtonText: '确定取消', cancelButtonText: '再想想', type: 'warning' }
    )
  } catch (e) {
    return
  }
  try {
    await cancelReservation(row.id)
    ElMessage.success('预约已取消')
    loadData()
  } catch (e) {
    // 统一错误提示
  }
}

async function handleCheckin(row) {
  try {
    await ElMessageBox.confirm(
      `确认已到达实验室并开始使用「${row.deviceName}」吗？签到后状态将变为使用中。`,
      '签到确认',
      { confirmButtonText: '确认签到', cancelButtonText: '取消', type: 'info' }
    )
  } catch (e) {
    return
  }
  try {
    await checkinReservation(row.id)
    ElMessage.success('签到成功，祝实验顺利')
    loadData()
  } catch (e) {
    // 统一错误提示
  }
}

async function handleReturn(row) {
  try {
    await ElMessageBox.confirm(
      `确认归还「${row.deviceName}」吗？请确保设备完好并放回原位。`,
      '归还确认',
      { confirmButtonText: '确认归还', cancelButtonText: '取消', type: 'warning' }
    )
  } catch (e) {
    return
  }
  try {
    await returnReservation(row.id)
    ElMessage.success('设备已归还')
    loadData()
  } catch (e) {
    // 统一错误提示
  }
}

onMounted(loadData)
</script>

<style scoped>
.header-extra {
  display: flex;
  align-items: center;
  gap: 10px;
}

.tabs-wrap {
  padding: 6px 20px 0;
  border-bottom: 1px solid var(--border-light);
}

.tabs-wrap :deep(.el-tabs__header) {
  margin-bottom: 0;
}

.tabs-wrap :deep(.el-tabs__nav-wrap::after) {
  display: none;
}

.order-no {
  font-family: Consolas, Monaco, monospace;
  font-size: 12px;
  color: #3a5a8c;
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

@media (max-width: 768px) {
  .tabs-wrap {
    padding: 6px 12px 0;
  }
  .pagination-inner {
    justify-content: center;
    padding: 14px 12px 16px;
  }
}
</style>
