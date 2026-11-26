<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <div class="page-title">耗材领用</div>
        <div class="page-desc">在线申领实验耗材，提交后由管理员审批，审批通过后到实验室领取</div>
      </div>
      <el-button :loading="loading" @click="loadConsumables">
        <el-icon><Refresh /></el-icon>刷新
      </el-button>
    </div>

    <PageCard :padding="false">
      <div class="tabs-wrap">
        <el-tabs v-model="activeTab" @tab-change="handleTabChange">
          <el-tab-pane label="耗材申领" name="apply" />
          <el-tab-pane label="我的领用记录" name="records" />
        </el-tabs>
      </div>

      <!-- 耗材申领 -->
      <div v-if="activeTab === 'apply'">
        <div class="tab-toolbar">
          <div class="filter-bar">
            <el-input
              v-model="keyword"
              placeholder="搜索耗材名称 / 规格"
              clearable
              :prefix-icon="Search"
              style="width: 260px"
              @keyup.enter="handleSearch"
              @clear="handleSearch"
            />
            <el-button type="primary" @click="handleSearch">
              <el-icon><Search /></el-icon>查询
            </el-button>
          </div>
          <div class="tip-inline">
            <el-icon><InfoFilled /></el-icon>
            库存低于预警线时标记为「低库存」，请提前联系管理员补货
          </div>
        </div>

        <el-table v-loading="loading" :data="records" :fit="true" style="width: 100%">
          <el-table-column label="耗材名称" min-width="170">
            <template #default="{ row }">
              <div class="consumable-cell">
                <span class="consumable-icon"><el-icon><Box /></el-icon></span>
                <div class="consumable-name">
                  <b>{{ row.name }}</b>
                  <small>{{ row.remark || '暂无备注' }}</small>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="spec" label="规格" min-width="120" show-overflow-tooltip>
            <template #default="{ row }">{{ row.spec || '-' }}</template>
          </el-table-column>
          <el-table-column prop="unit" label="单位" width="90" align="center">
            <template #default="{ row }">{{ row.unit || '-' }}</template>
          </el-table-column>
          <el-table-column label="当前库存" width="150" align="center">
            <template #default="{ row }">
              <div class="stock-cell" :class="{ 'is-low': isLowStock(row) }">
                <span class="stock-num">{{ row.stock ?? 0 }}</span>
                <span class="stock-unit">{{ row.unit || '' }}</span>
                <el-tag v-if="isLowStock(row)" type="danger" size="small" effect="light">低库存</el-tag>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="预警线" width="100" align="center">
            <template #default="{ row }">{{ row.warnStock ?? '-' }}</template>
          </el-table-column>
          <el-table-column label="操作" width="110" align="center" fixed="right">
            <template #default="{ row }">
              <el-button type="primary" link :disabled="row.stock <= 0" @click="openApply(row)">
                申领
              </el-button>
            </template>
          </el-table-column>
          <template #empty>
            <EmptyState description="暂无可申领的耗材" />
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
            @current-change="loadConsumables"
            @size-change="handleSizeChange"
          />
        </div>
      </div>

      <!-- 我的领用记录 -->
      <div v-if="activeTab === 'records'">
        <div class="tab-toolbar">
          <div class="filter-bar">
            <el-select v-model="recordStatus" placeholder="全部状态" clearable style="width: 160px" @change="handleRecordSearch">
              <el-option
                v-for="item in RECORD_STATUS_OPTIONS"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
            <el-button type="primary" @click="handleRecordSearch">查询</el-button>
          </div>
          <span class="text-muted">共 {{ recordTotal }} 条领用记录</span>
        </div>

        <el-table v-loading="recordLoading" :data="recordList" :fit="true" style="width: 100%">
          <el-table-column label="耗材名称" min-width="150">
            <template #default="{ row }">
              <b class="record-name">{{ row.consumableName || '-' }}</b>
            </template>
          </el-table-column>
          <el-table-column label="数量" width="100" align="center">
            <template #default="{ row }">
              <span class="qty">{{ row.quantity }}</span>
              <span class="text-muted"> {{ row.unit || '' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="getDict(RECORD_STATUS_MAP, row.status).type" effect="light">
                {{ getDict(RECORD_STATUS_MAP, row.status).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="remark" label="申领说明" min-width="150" show-overflow-tooltip>
            <template #default="{ row }">{{ row.remark || '-' }}</template>
          </el-table-column>
          <el-table-column label="审批意见" min-width="130" show-overflow-tooltip>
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
          <template #empty>
            <EmptyState description="还没有领用记录，去申领耗材吧" />
          </template>
        </el-table>

        <div class="pagination-inner">
          <el-pagination
            v-model:current-page="recordPage"
            v-model:page-size="recordSize"
            :total="recordTotal"
            :page-sizes="[10, 20, 50]"
            :layout="isMobile ? 'prev, pager, next' : 'total, sizes, prev, pager, next, jumper'"
            background
            @current-change="loadRecords"
            @size-change="handleRecordSizeChange"
          />
        </div>
      </div>
    </PageCard>

    <!-- 申领弹窗 -->
    <el-dialog v-model="applyVisible" title="耗材领用申请" width="480px" :close-on-click-modal="false">
      <div v-if="currentConsumable" class="apply-summary">
        <div class="apply-icon"><el-icon><Box /></el-icon></div>
        <div class="apply-info">
          <div class="apply-name">{{ currentConsumable.name }}</div>
          <div class="apply-meta">
            {{ currentConsumable.spec || '暂无规格' }} · 剩余 {{ currentConsumable.stock }}
            {{ currentConsumable.unit || '' }}
          </div>
        </div>
        <el-tag v-if="isLowStock(currentConsumable)" type="danger" effect="light">低库存</el-tag>
      </div>

      <el-form ref="applyFormRef" :model="applyForm" :rules="applyRules" label-width="86px">
        <el-form-item label="领用数量" prop="quantity">
          <el-input-number
            v-model="applyForm.quantity"
            :min="1"
            :max="currentConsumable?.stock || 1"
            style="width: 100%"
          />
          <div class="field-tip">最多可申领 {{ currentConsumable?.stock || 0 }} {{ currentConsumable?.unit || '' }}</div>
        </el-form-item>
        <el-form-item label="领用说明" prop="remark">
          <el-input
            v-model="applyForm.remark"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="请说明用途，如：用于传感器课程实验"
          />
        </el-form-item>
        <el-alert type="info" :closable="false" show-icon title="提交后需管理员审批，请在「我的领用记录」中查看结果" />
      </el-form>

      <template #footer>
        <el-button @click="applyVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitApply">提交申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageCard from '@/components/PageCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import {
  getConsumables,
  applyConsumable,
  getMyConsumableRecords
} from '@/api/consumable'
import {
  RECORD_STATUS_MAP,
  RECORD_STATUS_OPTIONS,
  getDict
} from '@/utils/dict'
import { formatShortTime } from '@/utils/format'
import { isMobile as isMobileRef } from '@/utils/device'
import { Search } from '@element-plus/icons-vue'

const isMobile = computed(() => isMobileRef.value)

const activeTab = ref('apply')
const loading = ref(false)
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const keyword = ref('')

const recordLoading = ref(false)
const recordList = ref([])
const recordTotal = ref(0)
const recordPage = ref(1)
const recordSize = ref(10)
const recordStatus = ref('')
const recordsLoaded = ref(false)

const applyVisible = ref(false)
const submitting = ref(false)
const currentConsumable = ref(null)
const applyFormRef = ref(null)
const applyForm = reactive({ quantity: 1, remark: '' })

const applyRules = {
  quantity: [{ required: true, message: '请输入领用数量', trigger: 'change' }],
  remark: [
    { required: true, message: '请填写领用说明', trigger: 'blur' },
    { min: 2, max: 200, message: '领用说明需 2 - 200 字', trigger: 'blur' }
  ]
}

function isLowStock(row) {
  if (!row) return false
  return Number(row.stock ?? 0) <= Number(row.warnStock ?? 0)
}

async function loadConsumables() {
  loading.value = true
  try {
    const data = await getConsumables({
      page: page.value,
      size: size.value,
      keyword: keyword.value || undefined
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
  loadConsumables()
}

function handleSizeChange() {
  page.value = 1
  loadConsumables()
}

async function loadRecords() {
  recordLoading.value = true
  try {
    const data = await getMyConsumableRecords({
      page: recordPage.value,
      size: recordSize.value,
      status: recordStatus.value || undefined
    })
    recordList.value = data?.records || []
    recordTotal.value = data?.total || 0
    recordsLoaded.value = true
  } catch (e) {
    recordList.value = []
    recordTotal.value = 0
  } finally {
    recordLoading.value = false
  }
}

function loadRecordsIfNeeded() {
  if (!recordsLoaded.value) loadRecords()
}

function handleTabChange(name) {
  if (name === 'records') loadRecordsIfNeeded()
}

function handleRecordSearch() {
  recordPage.value = 1
  loadRecords()
}

function handleRecordSizeChange() {
  recordPage.value = 1
  loadRecords()
}

function openApply(row) {
  if (!row.stock || row.stock <= 0) {
    ElMessage.warning('该耗材库存不足，暂不能申领')
    return
  }
  currentConsumable.value = row
  applyForm.quantity = 1
  applyForm.remark = ''
  applyVisible.value = true
  applyFormRef.value?.clearValidate()
}

async function submitApply() {
  if (!applyFormRef.value) return
  try {
    await applyFormRef.value.validate()
  } catch (e) {
    return
  }
  submitting.value = true
  try {
    await applyConsumable({
      consumableId: currentConsumable.value.id,
      quantity: applyForm.quantity,
      remark: applyForm.remark.trim()
    })
    ElMessage.success('领用申请已提交，请等待管理员审批')
    applyVisible.value = false
    activeTab.value = 'records'
    recordsLoaded.value = false
    await loadRecords()
  } catch (e) {
    // 统一错误提示
  } finally {
    submitting.value = false
  }
}

onMounted(loadConsumables)
</script>

<style scoped>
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

.tab-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding: 16px 20px;
}

.tip-inline {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--text-muted);
}

.tip-inline .el-icon {
  color: #e6a23c;
}

.consumable-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.consumable-icon {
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

.consumable-name b {
  display: block;
  font-size: 13px;
  color: #22314a;
}

.consumable-name small {
  display: block;
  font-size: 11px;
  color: var(--text-muted);
  margin-top: 2px;
  max-width: 260px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.stock-cell {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  color: #2c3e57;
  font-size: 13px;
}

.stock-cell.is-low .stock-num {
  color: #f56c6c;
  font-weight: 700;
}

.stock-num {
  font-weight: 600;
}

.stock-unit {
  font-size: 11px;
  color: var(--text-muted);
}

.stock-cell .el-tag {
  margin-left: 4px;
}

.record-name {
  font-size: 13px;
  color: #22314a;
}

.qty {
  font-weight: 600;
  color: #2c3e57;
  font-size: 14px;
}

.pagination-inner {
  display: flex;
  justify-content: flex-end;
  padding: 16px 20px 20px;
}

.apply-summary {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background: #f7faff;
  border: 1px solid #e6efff;
  border-radius: 9px;
  margin-bottom: 18px;
}

.apply-icon {
  width: 42px;
  height: 42px;
  border-radius: 9px;
  background: #e8f0ff;
  color: #7fa3e0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  flex-shrink: 0;
}

.apply-info {
  flex: 1;
  min-width: 0;
}

.apply-name {
  font-size: 14px;
  font-weight: 600;
  color: #1d2b42;
}

.apply-meta {
  margin-top: 3px;
  font-size: 11px;
  color: var(--text-muted);
}

.field-tip {
  font-size: 11px;
  color: var(--text-muted);
  margin-top: 2px;
}

@media (max-width: 768px) {
  .tab-toolbar {
    padding: 12px;
  }
  .pagination-inner {
    justify-content: center;
    padding: 14px 12px 16px;
  }
  .filter-bar :deep(.el-input) {
    width: 100% !important;
  }
}
</style>
