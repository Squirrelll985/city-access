<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <div class="page-title">设备管理</div>
        <div class="page-desc">维护实验室设备档案、预约审批规则与可用状态</div>
      </div>
      <div class="header-extra">
        <span class="count-chip">共 <b>{{ total }}</b> 台设备</span>
        <el-button type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon>新增设备
        </el-button>
      </div>
    </div>

    <PageCard>
      <div class="filter-bar">
        <el-input
          v-model="filters.keyword"
          placeholder="搜索设备名称 / 编号"
          clearable
          :prefix-icon="Search"
          style="width: 230px"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select v-model="filters.categoryId" placeholder="全部分类" clearable style="width: 150px" @change="handleSearch">
          <el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-select v-model="filters.status" placeholder="全部状态" clearable style="width: 140px" @change="handleSearch">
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

    <PageCard :padding="false">
      <el-table v-loading="loading" :data="records" :fit="true" style="width: 100%">
        <el-table-column label="设备" min-width="190">
          <template #default="{ row }">
            <div class="cell-device">
              <el-image
                v-if="row.image"
                class="cell-img"
                :src="resolveFileUrl(row.image)"
                :preview-src-list="[resolveFileUrl(row.image)]"
                preview-teleported
                fit="cover"
              />
              <div v-else class="cell-img placeholder"><el-icon><Monitor /></el-icon></div>
              <div class="cell-name">
                <b>{{ row.name }}</b>
                <small>{{ row.code }}</small>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="categoryName" label="分类" width="100">
          <template #default="{ row }">{{ row.categoryName || '-' }}</template>
        </el-table-column>

        <el-table-column prop="location" label="存放位置" min-width="110" show-overflow-tooltip>
          <template #default="{ row }">{{ row.location || '-' }}</template>
        </el-table-column>

        <el-table-column label="状态" width="110" align="center">
          <template #default="{ row }">
            <el-select
              :model-value="row.status"
              size="small"
              class="status-select"
              @change="(value) => handleStatusChange(row, value)"
            >
              <el-option
                v-for="item in DEVICE_STATUS_OPTIONS"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </template>
        </el-table-column>

        <el-table-column label="审批" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.needApprove === 1 ? 'warning' : 'success'" effect="plain" size="small">
              {{ row.needApprove === 1 ? '需审批' : '免审批' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="单次最长" width="90" align="center">
          <template #default="{ row }">{{ row.maxHours || 4 }} 小时</template>
        </el-table-column>

        <el-table-column label="创建时间" width="105">
          <template #default="{ row }">{{ formatMonthDay(row.createTime) }}</template>
        </el-table-column>

        <el-table-column label="操作" width="130" align="center" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="openEdit(row)">编辑</el-button>
            <el-button type="danger" link size="small" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>

        <template #empty>
          <EmptyState description="暂无设备，点击右上角新增设备" />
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

    <!-- 新增 / 编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑设备' : '新增设备'"
      width="640px"
      :close-on-click-modal="false"
      @closed="onDialogClosed"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <div class="form-grid">
          <el-form-item label="设备编号" prop="code">
            <el-input v-model="form.code" placeholder="如 EQ-007" maxlength="30" />
          </el-form-item>
          <el-form-item label="设备名称" prop="name">
            <el-input v-model="form.name" placeholder="请输入设备名称" maxlength="50" />
          </el-form-item>
          <el-form-item label="设备分类" prop="categoryId">
            <el-select v-model="form.categoryId" placeholder="请选择分类" style="width: 100%">
              <el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="存放位置" prop="location">
            <el-input v-model="form.location" placeholder="如 实验楼A302" maxlength="50" />
          </el-form-item>
          <el-form-item label="设备状态" prop="status">
            <el-select v-model="form.status" style="width: 100%">
              <el-option
                v-for="item in DEVICE_STATUS_OPTIONS"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="预约审批">
            <el-switch
              v-model="form.needApprove"
              :active-value="1"
              :inactive-value="0"
              active-text="需审批"
              inactive-text="免审批"
            />
          </el-form-item>
          <el-form-item label="单次最长" prop="maxHours">
            <el-input-number v-model="form.maxHours" :min="1" :max="12" style="width: 100%" />
            <div class="field-tip">单位：小时，学生单次预约不得超过该时长</div>
          </el-form-item>
        </div>

        <el-form-item label="设备图片">
          <ImageUpload v-model="form.image" tip="建议上传 4:3 比例的设备照片，大小不超过 5MB" />
        </el-form-item>

        <el-form-item label="设备描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            maxlength="300"
            show-word-limit
            placeholder="简要介绍设备用途、参数与注意事项"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">
          {{ isEdit ? '保存修改' : '确认新增' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageCard from '@/components/PageCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import ImageUpload from '@/components/ImageUpload.vue'
import {
  getDevices,
  createDevice,
  updateDevice,
  deleteDevice
} from '@/api/device'
import { getCategories } from '@/api/category'
import { DEVICE_STATUS_OPTIONS, getDict, DEVICE_STATUS_MAP } from '@/utils/dict'
import { formatMonthDay, resolveFileUrl } from '@/utils/format'
import { isMobile as isMobileRef } from '@/utils/device'
import { Search } from '@element-plus/icons-vue'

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
const size = ref(10)
const loading = ref(false)

const dialogVisible = ref(false)
const submitting = ref(false)
const isEdit = ref(false)
const editingId = ref(null)
const formRef = ref(null)

const form = reactive({
  code: '',
  name: '',
  categoryId: '',
  location: '',
  image: '',
  description: '',
  status: 'AVAILABLE',
  needApprove: 1,
  maxHours: 4
})

const rules = {
  code: [{ required: true, message: '请输入设备编号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入设备名称', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择设备分类', trigger: 'change' }],
  location: [{ required: true, message: '请输入存放位置', trigger: 'blur' }],
  status: [{ required: true, message: '请选择设备状态', trigger: 'change' }],
  maxHours: [{ required: true, message: '请输入单次最长时长', trigger: 'change' }]
}

async function loadCategories() {
  try {
    categories.value = (await getCategories()) || []
  } catch (e) {
    categories.value = []
  }
}

async function loadData() {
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
  loadData()
}

function handleReset() {
  filters.keyword = ''
  filters.categoryId = ''
  filters.status = ''
  page.value = 1
  loadData()
}

function handleSizeChange() {
  page.value = 1
  loadData()
}

function resetForm() {
  form.code = ''
  form.name = ''
  form.categoryId = ''
  form.location = ''
  form.image = ''
  form.description = ''
  form.status = 'AVAILABLE'
  form.needApprove = 1
  form.maxHours = 4
}

function openCreate() {
  isEdit.value = false
  editingId.value = null
  resetForm()
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

function openEdit(row) {
  isEdit.value = true
  editingId.value = row.id
  form.code = row.code || ''
  form.name = row.name || ''
  form.categoryId = row.categoryId || ''
  form.location = row.location || ''
  form.image = row.image || ''
  form.description = row.description || ''
  form.status = row.status || 'AVAILABLE'
  form.needApprove = row.needApprove ?? 1
  form.maxHours = row.maxHours || 4
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

function onDialogClosed() {
  formRef.value?.clearValidate()
}

async function submitForm() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  submitting.value = true
  const payload = {
    code: form.code.trim(),
    name: form.name.trim(),
    categoryId: form.categoryId,
    location: form.location.trim(),
    image: form.image || null,
    description: form.description.trim(),
    status: form.status,
    needApprove: form.needApprove,
    maxHours: form.maxHours
  }
  try {
    if (isEdit.value) {
      await updateDevice(editingId.value, payload)
      ElMessage.success('设备信息已更新')
    } else {
      await createDevice(payload)
      ElMessage.success('设备新增成功')
    }
    dialogVisible.value = false
    loadData()
  } catch (e) {
    // 统一错误提示
  } finally {
    submitting.value = false
  }
}

async function handleStatusChange(row, value) {
  const previous = row.status
  const label = getDict(DEVICE_STATUS_MAP, value).label
  try {
    await updateDevice(row.id, {
      code: row.code,
      name: row.name,
      categoryId: row.categoryId,
      location: row.location,
      image: row.image,
      description: row.description,
      status: value,
      needApprove: row.needApprove,
      maxHours: row.maxHours
    })
    row.status = value
    ElMessage.success(`设备状态已更新为「${label}」`)
  } catch (e) {
    row.status = previous
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定要删除设备「${row.name}」吗？存在预约记录的设备无法删除，删除后不可恢复。`,
      '删除设备',
      { confirmButtonText: '确定删除', cancelButtonText: '取消', type: 'warning' }
    )
  } catch (e) {
    return
  }
  try {
    await deleteDevice(row.id)
    ElMessage.success('设备已删除')
    if (records.value.length === 1 && page.value > 1) page.value -= 1
    loadData()
  } catch (e) {
    // 统一错误提示
  }
}

onMounted(() => {
  loadCategories()
  loadData()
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

.cell-device {
  display: flex;
  align-items: center;
  gap: 10px;
}

.cell-img {
  width: 46px;
  height: 38px;
  border-radius: 7px;
  border: 1px solid var(--border);
  flex-shrink: 0;
  background: #f4f8ff;
  overflow: hidden;
}

.cell-img.placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #a9bcd8;
  font-size: 16px;
}

.cell-name b {
  display: block;
  font-size: 13px;
  color: #22314a;
  font-weight: 600;
}

.cell-name small {
  display: block;
  font-size: 11px;
  color: var(--text-muted);
  margin-top: 2px;
  font-family: Consolas, Monaco, monospace;
}

.status-select {
  width: 100px;
}

.status-select :deep(.el-select__wrapper) {
  min-height: 28px;
  font-size: 12px;
}

.pagination-inner {
  display: flex;
  justify-content: flex-end;
  padding: 16px 20px 20px;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  column-gap: 16px;
}

.form-grid .el-form-item {
  margin-bottom: 18px;
}

.field-tip {
  font-size: 11px;
  color: var(--text-muted);
  line-height: 1.6;
  margin-top: 2px;
}

@media (max-width: 768px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
  .pagination-inner {
    justify-content: center;
    padding: 14px 12px 16px;
  }
}
</style>
