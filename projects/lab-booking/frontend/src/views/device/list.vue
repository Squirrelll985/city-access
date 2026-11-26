<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <div class="page-title">设备预约</div>
        <div class="page-desc">浏览实验室设备，选择日期与开放时段在线预约，提交后可在「我的预约」跟踪进度</div>
      </div>
      <div class="header-extra">
        <span class="count-chip">共 <b>{{ total }}</b> 台设备</span>
        <el-radio-group v-model="viewMode" size="default">
          <el-radio-button value="card">
            <el-icon><Grid /></el-icon>
          </el-radio-button>
          <el-radio-button value="table">
            <el-icon><List /></el-icon>
          </el-radio-button>
        </el-radio-group>
      </div>
    </div>

    <!-- 筛选 -->
    <PageCard>
      <div class="filter-bar">
        <el-input
          v-model="filters.keyword"
          placeholder="搜索设备名称 / 编号"
          clearable
          :prefix-icon="Search"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select v-model="filters.categoryId" placeholder="全部分类" clearable @change="handleSearch">
          <el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-select v-model="filters.status" placeholder="全部状态" clearable @change="handleSearch">
          <el-option
            v-for="item in DEVICE_STATUS_OPTIONS"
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

    <!-- 卡片视图 -->
    <div v-if="viewMode === 'card'" v-loading="loading" class="device-wrap">
      <div v-if="records.length" class="device-grid">
        <article v-for="device in records" :key="device.id" class="device-card">
          <div class="device-cover">
            <img v-if="device.image" :src="resolveFileUrl(device.image)" :alt="device.name" />
            <div v-else class="cover-placeholder">
              <el-icon><Monitor /></el-icon>
              <span>{{ device.code }}</span>
            </div>
            <el-tag
              class="cover-tag"
              :type="getDict(DEVICE_STATUS_MAP, device.status).type"
              effect="dark"
              size="small"
            >
              {{ getDict(DEVICE_STATUS_MAP, device.status).label }}
            </el-tag>
            <span v-if="device.categoryName" class="cover-category">{{ device.categoryName }}</span>
          </div>

          <div class="device-body">
            <div class="device-title">
              <h3 class="ellipsis">{{ device.name }}</h3>
              <span class="device-code">{{ device.code }}</span>
            </div>
            <p class="device-desc">{{ device.description || '暂无设备描述' }}</p>

            <div class="device-meta">
              <span><el-icon><Location /></el-icon>{{ device.location || '未填写位置' }}</span>
              <span><el-icon><Timer /></el-icon>单次最长 {{ device.maxHours || 4 }} 小时</span>
            </div>

            <div class="device-foot">
              <el-tag v-if="device.needApprove === 1" type="warning" effect="plain" size="small">
                需审批
              </el-tag>
              <el-tag v-else type="success" effect="plain" size="small">免审批</el-tag>
              <el-button
                type="primary"
                size="small"
                :disabled="device.status !== 'AVAILABLE'"
                @click="openReserve(device)"
              >
                <el-icon><Calendar /></el-icon>预约
              </el-button>
            </div>
          </div>
        </article>
      </div>
      <div v-else-if="!loading">
        <EmptyState description="没有找到符合条件的设备，试试调整筛选条件">
          <el-button type="primary" plain @click="handleReset">清空筛选条件</el-button>
        </EmptyState>
      </div>
    </div>

    <!-- 表格视图 -->
    <PageCard v-else :padding="false">
      <el-table v-loading="loading" :data="records" :fit="true" style="width: 100%">
        <el-table-column prop="code" label="设备编号" width="110" />
        <el-table-column prop="name" label="设备名称" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">
            <div class="cell-device">
              <div class="cell-thumb">
                <img v-if="row.image" :src="resolveFileUrl(row.image)" :alt="row.name" />
                <el-icon v-else><Monitor /></el-icon>
              </div>
              <div class="cell-name">
                <b>{{ row.name }}</b>
                <small>{{ row.categoryName || '未分类' }}</small>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="location" label="存放位置" min-width="120" show-overflow-tooltip />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getDict(DEVICE_STATUS_MAP, row.status).type" effect="light">
              {{ getDict(DEVICE_STATUS_MAP, row.status).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="审批" width="90" align="center">
          <template #default="{ row }">
            <span :class="row.needApprove === 1 ? 'text-warn' : 'text-success'">
              {{ row.needApprove === 1 ? '需审批' : '免审批' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="单次最长" width="100" align="center">
          <template #default="{ row }">{{ row.maxHours || 4 }} 小时</template>
        </el-table-column>
        <el-table-column label="操作" width="110" align="center" fixed="right">
          <template #default="{ row }">
            <el-button
              type="primary"
              link
              :disabled="row.status !== 'AVAILABLE'"
              @click="openReserve(row)"
            >
              预约
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </PageCard>

    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        :page-sizes="[8, 12, 16, 24]"
        :layout="isMobile ? 'prev, pager, next' : 'total, sizes, prev, pager, next, jumper'"
        background
        @current-change="loadDevices"
        @size-change="handleSizeChange"
      />
    </div>

    <!-- 预约弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      title="设备预约"
      width="620px"
      :close-on-click-modal="false"
      @closed="resetReserve"
    >
      <div v-if="currentDevice" class="reserve-device">
        <div class="reserve-thumb">
          <img v-if="currentDevice.image" :src="resolveFileUrl(currentDevice.image)" alt="" />
          <el-icon v-else><Monitor /></el-icon>
        </div>
        <div class="reserve-info">
          <div class="reserve-name">{{ currentDevice.name }}</div>
          <div class="reserve-meta">
            <span>{{ currentDevice.code }}</span>
            <span class="dot-sep"></span>
            <span>{{ currentDevice.location || '未填写位置' }}</span>
            <span class="dot-sep"></span>
            <span>{{ currentDevice.categoryName || '未分类' }}</span>
          </div>
        </div>
        <el-tag :type="getDict(DEVICE_STATUS_MAP, currentDevice.status).type" effect="light">
          {{ getDict(DEVICE_STATUS_MAP, currentDevice.status).label }}
        </el-tag>
      </div>

      <el-form ref="reserveFormRef" :model="reserveForm" :rules="reserveRules" label-width="86px">
        <el-form-item label="预约日期" prop="reserveDate">
          <el-date-picker
            v-model="reserveForm.reserveDate"
            type="date"
            placeholder="请选择预约日期"
            value-format="YYYY-MM-DD"
            format="YYYY-MM-DD"
            :disabled-date="disabledPastDate"
            :clearable="false"
            style="width: 100%"
            @change="onDateChange"
          />
          <div class="field-tip">实验室开放时间 08:00 - 20:00，每 2 小时为一个时段</div>
        </el-form-item>

        <el-form-item label="预约时段" required>
          <div class="slot-area">
            <div v-if="slotsLoading" class="slot-loading">正在查询时段占用情况...</div>
            <template v-else-if="slotList.length">
              <div class="slot-grid">
                <button
                  v-for="slot in slotList"
                  :key="slot.start"
                  type="button"
                  class="slot-item"
                  :class="{
                    'is-occupied': slot.occupied,
                    'is-selected': isSelected(slot)
                  }"
                  :disabled="slot.occupied"
                  @click="toggleSlot(slot)"
                >
                  <span class="slot-time">{{ slot.start }} - {{ slot.end }}</span>
                  <span class="slot-state">{{ slot.occupied ? '已占用' : isSelected(slot) ? '已选择' : '可预约' }}</span>
                </button>
              </div>
              <div class="slot-legend">
                <span><i class="lg free"></i>可预约</span>
                <span><i class="lg selected"></i>已选择</span>
                <span><i class="lg occupied"></i>已占用</span>
              </div>
              <div v-if="selectedSlots.length" class="slot-summary">
                <el-icon><Clock /></el-icon>
                已选：<b>{{ reserveForm.startTime }} - {{ reserveForm.endTime }}</b>
                <span class="summary-hours">共 {{ selectedHours }} 小时</span>
                <el-button link type="danger" size="small" @click="clearSlots">清空</el-button>
              </div>
            </template>
            <EmptyState v-else description="该日期暂无可查询时段" compact />
          </div>
        </el-form-item>

        <el-form-item label="使用用途" prop="purpose">
          <el-input
            v-model="reserveForm.purpose"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="请简要说明本次实验用途，便于管理员审批（5-200 字）"
          />
        </el-form-item>

        <el-form-item label="说明图片">
          <ImageUpload v-model="reserveForm.attachment" tip="可选，上传实验方案、设备照片等说明图片" />
        </el-form-item>

        <el-alert
          v-if="currentDevice && currentDevice.needApprove === 1"
          type="info"
          :closable="false"
          show-icon
          title="该设备需要管理员审批，提交后请耐心等待审核结果"
          class="reserve-alert"
        />
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitReserve">提交预约</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageCard from '@/components/PageCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import ImageUpload from '@/components/ImageUpload.vue'
import { getDevices, getDeviceSlots } from '@/api/device'
import { getCategories } from '@/api/category'
import { createReservation } from '@/api/reservation'
import { useUserStore } from '@/stores/user'
import { DEVICE_STATUS_MAP, DEVICE_STATUS_OPTIONS, getDict } from '@/utils/dict'
import { disabledPastDate, resolveFileUrl, todayStr } from '@/utils/format'
import { isMobile as isMobileRef } from '@/utils/device'
import { Search } from '@element-plus/icons-vue'

const userStore = useUserStore()

const viewMode = ref('card')
const isMobile = computed(() => isMobileRef.value)

const filters = reactive({
  keyword: '',
  categoryId: '',
  status: ''
})

const categories = ref([])
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(8)
const loading = ref(false)

async function loadCategories() {
  try {
    categories.value = (await getCategories()) || []
  } catch (e) {
    categories.value = []
  }
}

async function loadDevices() {
  loading.value = true
  try {
    const data = await getDevices({
      page: page.value,
      size: size.value,
      keyword: filters.keyword || undefined,
      categoryId: filters.categoryId || undefined,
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
  loadDevices()
}

function handleReset() {
  filters.keyword = ''
  filters.categoryId = ''
  filters.status = ''
  page.value = 1
  loadDevices()
}

function handleSizeChange() {
  page.value = 1
  loadDevices()
}

/* ---------------- 预约弹窗 ---------------- */
const dialogVisible = ref(false)
const currentDevice = ref(null)
const reserveFormRef = ref(null)
const submitting = ref(false)
const slotsLoading = ref(false)
const slotsData = ref(null)
const selectedSlots = ref([])

const reserveForm = reactive({
  reserveDate: todayStr(),
  startTime: '',
  endTime: '',
  purpose: '',
  attachment: ''
})

const reserveRules = {
  reserveDate: [{ required: true, message: '请选择预约日期', trigger: 'change' }],
  purpose: [
    { required: true, message: '请填写使用用途', trigger: 'blur' },
    { min: 5, max: 200, message: '用途说明需 5 - 200 字', trigger: 'blur' }
  ]
}

function toMinutes(time) {
  if (!time) return 0
  const [h, m] = time.split(':').map(Number)
  return h * 60 + (m || 0)
}

function toTimeText(minutes) {
  const h = Math.floor(minutes / 60)
  const m = minutes % 60
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`
}

// 按 2 小时切分开放时段，并标记占用
const slotList = computed(() => {
  const data = slotsData.value
  if (!data) return []
  const open = data.open || '08:00'
  const close = data.close || '20:00'
  const openMin = toMinutes(open)
  const closeMin = toMinutes(close)
  const occupied = data.occupied || []
  const list = []
  for (let start = openMin; start + 120 <= closeMin; start += 120) {
    const end = start + 120
    const isOccupied = occupied.some(
      (item) => toMinutes(item.start) < end && toMinutes(item.end) > start
    )
    list.push({
      start: toTimeText(start),
      end: toTimeText(end),
      occupied: isOccupied
    })
  }
  return list
})

const selectedHours = computed(() => {
  if (!reserveForm.startTime || !reserveForm.endTime) return 0
  const diff = toMinutes(reserveForm.endTime) - toMinutes(reserveForm.startTime)
  return diff > 0 ? diff / 60 : 0
})

function isSelected(slot) {
  return selectedSlots.value.some((item) => item.start === slot.start)
}

function isContiguous(slots) {
  for (let i = 1; i < slots.length; i += 1) {
    if (slots[i - 1].end !== slots[i].start) return false
  }
  return true
}

function syncFormTimes() {
  if (!selectedSlots.value.length) {
    reserveForm.startTime = ''
    reserveForm.endTime = ''
    return
  }
  reserveForm.startTime = selectedSlots.value[0].start
  reserveForm.endTime = selectedSlots.value[selectedSlots.value.length - 1].end
}

function toggleSlot(slot) {
  if (slot.occupied) return
  const exists = isSelected(slot)
  let next = exists
    ? selectedSlots.value.filter((item) => item.start !== slot.start)
    : [...selectedSlots.value, slot]

  next.sort((a, b) => toMinutes(a.start) - toMinutes(b.start))

  if (next.length && !isContiguous(next)) {
    if (!exists) {
      ElMessage.warning('预约时段必须连续，已重新选择该时段')
      next = [slot]
    } else {
      ElMessage.warning('时段需连续，已清空选择，请重新选择')
      next = []
    }
  }

  if (next.length > 1) {
    const maxHours = Number(currentDevice.value?.maxHours || 4)
    const hours = (toMinutes(next[next.length - 1].end) - toMinutes(next[0].start)) / 60
    if (hours > maxHours) {
      ElMessage.warning(`该设备单次预约不能超过 ${maxHours} 小时`)
      next = [slot]
    }
  }

  selectedSlots.value = next
  syncFormTimes()
}

function clearSlots() {
  selectedSlots.value = []
  syncFormTimes()
}

async function loadSlots() {
  if (!currentDevice.value || !reserveForm.reserveDate) return
  slotsLoading.value = true
  selectedSlots.value = []
  slotsData.value = null
  syncFormTimes()
  try {
    slotsData.value = await getDeviceSlots(currentDevice.value.id, reserveForm.reserveDate)
  } catch (e) {
    slotsData.value = null
  } finally {
    slotsLoading.value = false
  }
}

function onDateChange() {
  loadSlots()
}

function openReserve(device) {
  if (device.status !== 'AVAILABLE') {
    ElMessage.warning('该设备当前不可预约')
    return
  }
  if (Number(userStore.creditScore) < 60) {
    ElMessage.error('信用分不足 60，暂不能预约')
    return
  }
  currentDevice.value = device
  reserveForm.reserveDate = todayStr()
  reserveForm.startTime = ''
  reserveForm.endTime = ''
  reserveForm.purpose = ''
  reserveForm.attachment = ''
  selectedSlots.value = []
  dialogVisible.value = true
  nextTick(() => {
    reserveFormRef.value?.clearValidate()
    loadSlots()
  })
}

function resetReserve() {
  slotsData.value = null
  selectedSlots.value = []
  reserveForm.startTime = ''
  reserveForm.endTime = ''
}

async function submitReserve() {
  if (!reserveFormRef.value) return
  try {
    await reserveFormRef.value.validate()
  } catch (e) {
    return
  }
  if (!selectedSlots.value.length) {
    ElMessage.warning('请选择预约时段')
    return
  }
  const maxHours = Number(currentDevice.value?.maxHours || 4)
  if (selectedHours.value > maxHours) {
    ElMessage.warning(`该设备单次预约不能超过 ${maxHours} 小时`)
    return
  }
  submitting.value = true
  try {
    await createReservation({
      deviceId: currentDevice.value.id,
      reserveDate: reserveForm.reserveDate,
      startTime: reserveForm.startTime,
      endTime: reserveForm.endTime,
      purpose: reserveForm.purpose.trim(),
      attachment: reserveForm.attachment || null
    })
    ElMessage.success(
      currentDevice.value?.needApprove === 1 ? '预约申请已提交，请等待管理员审批' : '预约成功'
    )
    dialogVisible.value = false
    loadDevices()
  } catch (e) {
    // 统一错误提示
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadCategories()
  loadDevices()
})
</script>

<style scoped>
.header-extra {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.count-chip {
  font-size: 12px;
  color: var(--text-sub);
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 20px;
  padding: 6px 12px;
}

.count-chip b {
  color: var(--brand);
  font-size: 13px;
}

.device-wrap {
  min-height: 200px;
}

.device-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.device-card {
  background: #fff;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  overflow: hidden;
  transition: transform 0.22s ease, box-shadow 0.22s ease, border-color 0.22s ease;
  display: flex;
  flex-direction: column;
}

.device-card:hover {
  transform: translateY(-4px);
  border-color: #cdddf8;
  box-shadow: 0 14px 30px rgba(31, 45, 61, 0.1);
}

.device-cover {
  position: relative;
  height: 148px;
  background: linear-gradient(135deg, #eef4ff 0%, #e4edff 100%);
  overflow: hidden;
  flex-shrink: 0;
}

.device-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.cover-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  color: #93b0e0;
  background-image: radial-gradient(circle at 20% 20%, rgba(47, 107, 255, 0.12), transparent 42%),
    radial-gradient(circle at 82% 76%, rgba(54, 197, 165, 0.16), transparent 46%);
}

.cover-placeholder .el-icon {
  font-size: 36px;
}

.cover-placeholder span {
  font-size: 11px;
  letter-spacing: 1px;
  color: #7f9bc9;
}

.cover-tag {
  position: absolute;
  top: 10px;
  left: 10px;
  border: none;
}

.cover-category {
  position: absolute;
  right: 10px;
  bottom: 10px;
  font-size: 11px;
  color: #3c5a86;
  background: rgba(255, 255, 255, 0.86);
  border-radius: 4px;
  padding: 2px 7px;
  backdrop-filter: blur(4px);
}

.device-body {
  padding: 14px;
  display: flex;
  flex-direction: column;
  flex: 1;
  gap: 10px;
}

.device-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  min-width: 0;
}

.device-title h3 {
  font-size: 15px;
  font-weight: 600;
  color: #1d2b42;
  min-width: 0;
}

.device-code {
  font-size: 11px;
  color: #8a97a5;
  background: #f4f7fc;
  padding: 2px 6px;
  border-radius: 4px;
  flex-shrink: 0;
}

.device-desc {
  font-size: 12px;
  color: var(--text-muted);
  line-height: 1.6;
  min-height: 38px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.device-meta {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 12px;
  color: var(--text-sub);
}

.device-meta span {
  display: flex;
  align-items: center;
  gap: 5px;
}

.device-meta .el-icon {
  color: #9fb0c8;
  font-size: 13px;
}

.device-foot {
  margin-top: auto;
  padding-top: 12px;
  border-top: 1px dashed var(--border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.cell-device {
  display: flex;
  align-items: center;
  gap: 10px;
}

.cell-thumb {
  width: 38px;
  height: 38px;
  border-radius: 7px;
  background: #f1f5fc;
  color: #9ab2d8;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  flex-shrink: 0;
}

.cell-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cell-name b {
  display: block;
  font-size: 13px;
  color: #22314a;
}

.cell-name small {
  display: block;
  font-size: 11px;
  color: var(--text-muted);
  margin-top: 2px;
}

.text-warn {
  color: #e6a23c;
  font-size: 12px;
}

.text-success {
  color: #21a675;
  font-size: 12px;
}

.reserve-device {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border-radius: 9px;
  background: #f7faff;
  border: 1px solid #e6efff;
  margin-bottom: 18px;
}

.reserve-thumb {
  width: 46px;
  height: 46px;
  border-radius: 8px;
  background: #e8f0ff;
  color: #7fa3e0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  overflow: hidden;
  flex-shrink: 0;
}

.reserve-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.reserve-info {
  flex: 1;
  min-width: 0;
}

.reserve-name {
  font-size: 14px;
  font-weight: 600;
  color: #1d2b42;
}

.reserve-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
  font-size: 11px;
  color: var(--text-muted);
  margin-top: 4px;
}

.dot-sep {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: #c6d3e6;
}

.field-tip {
  font-size: 11px;
  color: var(--text-muted);
  line-height: 1.6;
  margin-top: 2px;
}

.slot-area {
  width: 100%;
}

.slot-loading {
  font-size: 12px;
  color: var(--text-muted);
  padding: 14px 0;
}

.slot-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
  width: 100%;
}

.slot-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 3px;
  padding: 9px 6px;
  border-radius: 8px;
  border: 1px solid #dfe8f6;
  background: #fbfcfe;
  cursor: pointer;
  transition: all 0.16s ease;
  font-family: inherit;
}

.slot-item:hover:not(:disabled) {
  border-color: var(--brand);
  background: #f2f7ff;
}

.slot-time {
  font-size: 13px;
  font-weight: 600;
  color: #2c3e57;
}

.slot-state {
  font-size: 11px;
  color: var(--text-muted);
}

.slot-item.is-selected {
  background: linear-gradient(135deg, #2f6bff, #4b83ff);
  border-color: var(--brand);
  box-shadow: 0 6px 14px rgba(47, 107, 255, 0.26);
}

.slot-item.is-selected .slot-time,
.slot-item.is-selected .slot-state {
  color: #fff;
}

.slot-item.is-occupied {
  background: #f5f7fa;
  border-color: #e9edf4;
  cursor: not-allowed;
  opacity: 0.85;
}

.slot-item.is-occupied .slot-time {
  color: #a6b2c2;
  text-decoration: line-through;
}

.slot-item.is-occupied .slot-state {
  color: #c2cbd8;
}

.slot-legend {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 10px;
  font-size: 11px;
  color: var(--text-muted);
}

.slot-legend span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.lg {
  width: 9px;
  height: 9px;
  border-radius: 3px;
  display: inline-block;
}

.lg.free {
  background: #fbfcfe;
  border: 1px solid #dfe8f6;
}

.lg.selected {
  background: #2f6bff;
}

.lg.occupied {
  background: #e9edf4;
}

.slot-summary {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
  margin-top: 10px;
  padding: 8px 10px;
  border-radius: 7px;
  background: #eef4ff;
  font-size: 12px;
  color: #33548c;
}

.slot-summary .el-icon {
  color: var(--brand);
}

.summary-hours {
  color: var(--text-muted);
  margin-left: 2px;
}

.reserve-alert {
  margin-top: 4px;
}

@media (max-width: 1400px) {
  .device-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 1000px) {
  .device-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 600px) {
  .device-grid {
    grid-template-columns: 1fr;
  }
  .slot-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .reserve-meta {
    display: none;
  }
}
</style>
