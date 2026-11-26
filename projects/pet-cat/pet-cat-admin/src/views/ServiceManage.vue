<template>
  <div class="service-manage">
    <div class="page-head">
      <h2>服务与预约</h2>
      <p>维护到店洗护、寄养、上门与体检项目，处理用户预约</p>
    </div>

    <el-tabs v-model="activeTab" class="main-tabs" @tab-change="onTabChange">
      <el-tab-pane label="服务项目" name="services">
        <div class="panel">
          <div class="toolbar">
            <el-input
              v-model="serviceQuery.keyword"
              placeholder="搜索服务名称"
              clearable
              style="width: 190px"
              :prefix-icon="Search"
              @keyup.enter="searchServices"
              @clear="searchServices"
            />
            <el-select v-model="serviceQuery.type" placeholder="全部类型" clearable style="width: 148px">
              <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-button type="primary" @click="searchServices">查询</el-button>
            <el-button @click="resetServiceQuery">重置</el-button>
            <div class="grow"></div>
            <el-button type="primary" :icon="Plus" @click="openCreateService">新增服务</el-button>
          </div>

          <el-table v-loading="serviceLoading" :data="services" style="width: 100%">
            <el-table-column label="封面" width="78">
              <template #default="{ row }">
                <img v-if="row.cover" :src="row.cover" class="cell-thumb" alt="" />
                <div v-else class="thumb-empty">无图</div>
              </template>
            </el-table-column>
            <el-table-column label="服务名称" min-width="220">
              <template #default="{ row }">
                <div class="cell-title">{{ row.name }}</div>
                <div class="cell-sub">{{ row.intro || '暂无简介' }}</div>
              </template>
            </el-table-column>
            <el-table-column label="类型" width="118">
              <template #default="{ row }">{{ typeText(row.type) }}</template>
            </el-table-column>
            <el-table-column label="价格" width="112">
              <template #default="{ row }">
                <span class="money">¥{{ money(row.price) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="服务时长" width="110">
              <template #default="{ row }">{{ row.duration || '—' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <span class="dot-tag" :class="row.status === 1 ? 'ok' : ''">
                  <i></i>{{ row.status === 1 ? '已上架' : '已下架' }}
                </span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="132" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openEditService(row)">编辑</el-button>
                <el-button link type="danger" @click="removeService(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="serviceQuery.page"
              background
              layout="total, prev, pager, next"
              :page-size="serviceQuery.size"
              :total="serviceTotal"
              @current-change="loadServices"
            />
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="预约记录" name="appointments">
        <div class="panel">
          <div class="toolbar">
            <el-input
              v-model="appointmentQuery.keyword"
              placeholder="搜索宠物名 / 电话 / 预约号"
              clearable
              style="width: 250px"
              :prefix-icon="Search"
              @keyup.enter="searchAppointments"
              @clear="searchAppointments"
            />
            <el-select v-model="appointmentQuery.status" placeholder="全部状态" clearable style="width: 140px">
              <el-option v-for="item in appointmentStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-button type="primary" @click="searchAppointments">查询</el-button>
            <el-button @click="resetAppointmentQuery">重置</el-button>
            <div class="grow"></div>
            <span class="toolbar-hint">共 {{ appointmentTotal }} 条预约</span>
          </div>

          <el-table v-loading="appointmentLoading" :data="appointments" style="width: 100%">
            <el-table-column label="预约号" min-width="176">
              <template #default="{ row }">
                <div class="cell-title">{{ row.orderNo }}</div>
                <div class="cell-sub">编号 {{ row.id }}</div>
              </template>
            </el-table-column>
            <el-table-column label="服务项目" min-width="176">
              <template #default="{ row }">
                <div class="service-cell">
                  <img v-if="row.serviceCover" :src="row.serviceCover" class="cell-thumb" alt="" />
                  <div v-else class="thumb-empty">无图</div>
                  <div>
                    <div class="cell-title">{{ row.serviceName || '服务已删除' }}</div>
                    <div class="cell-sub">¥{{ money(row.price) }}</div>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="宠物" width="128">
              <template #default="{ row }">
                <div class="cell-title">{{ row.petName || '—' }}</div>
                <div class="cell-sub">{{ row.petType || '未填写' }}</div>
              </template>
            </el-table-column>
            <el-table-column label="预约时间" width="156">
              <template #default="{ row }">
                <div class="time-text">{{ row.appointDate || '—' }}</div>
                <div class="cell-sub">{{ row.appointTime || '' }}</div>
              </template>
            </el-table-column>
            <el-table-column label="联系电话" width="132">
              <template #default="{ row }">{{ row.phone || '—' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <span class="dot-tag" :class="appointmentStatusClass(row.status)">
                  <i></i>{{ appointmentStatusText(row.status) }}
                </span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="168" fixed="right">
              <template #default="{ row }">
                <el-button v-if="row.status === 0" link type="primary" @click="handle(row, 1)">确认</el-button>
                <el-button v-if="row.status === 1" link type="primary" @click="handle(row, 2)">完成</el-button>
                <el-button
                  v-if="row.status === 0 || row.status === 1"
                  link
                  type="danger"
                  @click="handle(row, 3)"
                >
                  取消
                </el-button>
                <span v-if="row.status === 2 || row.status === 3" class="no-action">已结束</span>
              </template>
            </el-table-column>
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="appointmentQuery.page"
              background
              layout="total, prev, pager, next"
              :page-size="appointmentQuery.size"
              :total="appointmentTotal"
              @current-change="loadAppointments"
            />
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 服务项目编辑 -->
    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑服务项目' : '新增服务项目'"
      width="660px"
      :close-on-click-modal="false"
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88px" class="service-form">
        <div class="form-grid">
          <el-form-item label="服务名称" prop="name">
            <el-input v-model="form.name" placeholder="例如：猫咪基础洗护" maxlength="30" />
          </el-form-item>
          <el-form-item label="服务类型" prop="type">
            <el-select v-model="form.type" placeholder="请选择类型" style="width: 100%">
              <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="服务价格" prop="price">
            <el-input-number
              v-model="form.price"
              :min="0"
              :max="99999"
              :precision="2"
              :step="10"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="服务时长" prop="duration">
            <el-input v-model="form.duration" placeholder="例如：60 分钟" maxlength="20" />
          </el-form-item>
        </div>

        <el-form-item label="服务封面" prop="cover">
          <div class="cover-field">
            <div class="cover-preview">
              <img v-if="form.cover" :src="form.cover" alt="" />
              <span v-else class="cover-empty">暂无图片</span>
            </div>
            <div class="cover-actions">
              <el-upload
                :show-file-list="false"
                :disabled="coverUploading"
                accept="image/*"
                :http-request="uploadCover"
              >
                <el-button plain :loading="coverUploading">上传封面</el-button>
              </el-upload>
              <el-button v-if="form.cover" link type="danger" @click="form.cover = ''">移除</el-button>
              <p class="field-tip">建议 800 × 600 横版图片，支持 JPG / PNG</p>
            </div>
          </div>
        </el-form-item>

        <el-form-item label="一句话简介">
          <el-input v-model="form.intro" placeholder="展示在服务名称下方" maxlength="60" />
        </el-form-item>

        <el-form-item label="服务状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">上架可预约</el-radio>
            <el-radio :value="0">暂停预约</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="服务详情">
          <el-input
            v-model="form.detail"
            type="textarea"
            :rows="4"
            maxlength="800"
            show-word-limit
            placeholder="填写服务流程、适用猫咪与注意事项"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存服务</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import {
  deleteService,
  getAppointments,
  getServices,
  handleAppointment,
  saveService,
  uploadImage
} from '../api'

defineOptions({ name: 'ServiceManage' })

const activeTab = ref('services')

const typeOptions = [
  { label: '洗护美容', value: 1 },
  { label: '寄养服务', value: 2 },
  { label: '上门服务', value: 3 },
  { label: '健康体检', value: 4 }
]

const appointmentStatusOptions = [
  { label: '待确认', value: 0 },
  { label: '已确认', value: 1 },
  { label: '已完成', value: 2 },
  { label: '已取消', value: 3 }
]

function money(value) {
  return Number(value || 0).toFixed(2)
}

function typeText(type) {
  const item = typeOptions.find((t) => t.value === type)
  return item ? item.label : '其他'
}

function appointmentStatusText(status) {
  const item = appointmentStatusOptions.find((s) => s.value === status)
  return item ? item.label : '未知'
}

function appointmentStatusClass(status) {
  if (status === 0) return 'warn'
  if (status === 1) return 'info'
  if (status === 2) return 'ok'
  return ''
}

/* ---------------- 服务项目 ---------------- */
const services = ref([])
const serviceTotal = ref(0)
const serviceLoading = ref(false)
const serviceQuery = reactive({ page: 1, size: 8, keyword: '', type: null })

async function loadServices() {
  serviceLoading.value = true
  try {
    const res = await getServices({
      page: serviceQuery.page,
      size: serviceQuery.size,
      keyword: serviceQuery.keyword || undefined,
      type: serviceQuery.type || undefined
    })
    services.value = res.data?.records || []
    serviceTotal.value = res.data?.total || 0
  } catch (e) {
    services.value = []
    serviceTotal.value = 0
  } finally {
    serviceLoading.value = false
  }
}

function searchServices() {
  serviceQuery.page = 1
  loadServices()
}

function resetServiceQuery() {
  serviceQuery.keyword = ''
  serviceQuery.type = null
  serviceQuery.page = 1
  loadServices()
}

const dialogVisible = ref(false)
const saving = ref(false)
const coverUploading = ref(false)
const formRef = ref(null)

const emptyForm = () => ({
  id: null,
  name: '',
  type: 1,
  cover: '',
  price: null,
  duration: '',
  intro: '',
  detail: '',
  status: 1
})

const form = reactive(emptyForm())

const rules = {
  name: [{ required: true, message: '请填写服务名称', trigger: 'blur' }],
  type: [{ required: true, message: '请选择服务类型', trigger: 'change' }],
  price: [{ required: true, message: '请填写服务价格', trigger: 'blur' }],
  duration: [{ required: true, message: '请填写服务时长', trigger: 'blur' }],
  cover: [{ required: true, message: '请上传服务封面', trigger: 'change' }]
}

function resetForm() {
  Object.assign(form, emptyForm())
  formRef.value?.clearValidate()
}

function openCreateService() {
  Object.assign(form, emptyForm())
  dialogVisible.value = true
}

function openEditService(row) {
  Object.assign(form, emptyForm(), {
    id: row.id,
    name: row.name,
    type: row.type || 1,
    cover: row.cover || '',
    price: Number(row.price || 0),
    duration: row.duration || '',
    intro: row.intro || '',
    detail: row.detail || '',
    status: row.status ?? 1
  })
  dialogVisible.value = true
}

async function uploadCover(options) {
  const data = new FormData()
  data.append('file', options.file)
  coverUploading.value = true
  try {
    const res = await uploadImage(data)
    form.cover = res.data?.url || ''
    ElMessage.success('封面已上传')
    return form.cover
  } finally {
    coverUploading.value = false
  }
}

async function submitForm() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  saving.value = true
  try {
    await saveService({ ...form })
    ElMessage.success(form.id ? '服务已更新' : '服务已创建')
    dialogVisible.value = false
    if (!form.id) serviceQuery.page = 1
    loadServices()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  } finally {
    saving.value = false
  }
}

async function removeService(row) {
  try {
    await ElMessageBox.confirm(`确定删除服务「${row.name}」吗？删除后不可恢复。`, '删除服务', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteService(row.id)
    ElMessage.success('已删除')
    if (services.value.length === 1 && serviceQuery.page > 1) {
      serviceQuery.page -= 1
    }
    loadServices()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  }
}

/* ---------------- 预约记录 ---------------- */
const appointments = ref([])
const appointmentTotal = ref(0)
const appointmentLoading = ref(false)
const appointmentQuery = reactive({ page: 1, size: 8, keyword: '', status: null })

async function loadAppointments() {
  appointmentLoading.value = true
  try {
    const res = await getAppointments({
      page: appointmentQuery.page,
      size: appointmentQuery.size,
      keyword: appointmentQuery.keyword || undefined,
      status: appointmentQuery.status === null ? undefined : appointmentQuery.status
    })
    appointments.value = res.data?.records || []
    appointmentTotal.value = res.data?.total || 0
  } catch (e) {
    appointments.value = []
    appointmentTotal.value = 0
  } finally {
    appointmentLoading.value = false
  }
}

function searchAppointments() {
  appointmentQuery.page = 1
  loadAppointments()
}

function resetAppointmentQuery() {
  appointmentQuery.keyword = ''
  appointmentQuery.status = null
  appointmentQuery.page = 1
  loadAppointments()
}

async function handle(row, status) {
  const actionText = status === 1 ? '确认' : status === 2 ? '完成' : '取消'
  try {
    await ElMessageBox.confirm(
      `确定将预约「${row.orderNo}」标记为${actionText}吗？`,
      `${actionText}预约`,
      { confirmButtonText: `确认${actionText}`, cancelButtonText: '返回', type: 'warning' }
    )
  } catch (e) {
    return
  }
  try {
    await handleAppointment(row.id, status)
    ElMessage.success(`已${actionText}该预约`)
    loadAppointments()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  }
}

function onTabChange(name) {
  if (name === 'appointments') {
    loadAppointments()
  } else {
    loadServices()
  }
}

onMounted(loadServices)
</script>

<style scoped>
.main-tabs :deep(.el-tabs__header) {
  margin-bottom: 16px;
}

.main-tabs :deep(.el-tabs__nav-wrap::after) {
  background-color: var(--line);
}

.thumb-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 46px;
  height: 46px;
  flex: 0 0 46px;
  border: 1px dashed var(--line);
  border-radius: 9px;
  background: #faf7f2;
  color: var(--ink-4);
  font-size: 11px;
}

.service-cell {
  display: flex;
  align-items: center;
  gap: 11px;
}

.money {
  color: var(--orange-d);
  font-family: "Times New Roman", Georgia, serif;
  font-size: 14.5px;
  font-weight: 700;
}

.time-text {
  color: var(--ink-2);
  font-size: 12.5px;
}

.toolbar-hint {
  color: var(--ink-4);
  font-size: 12px;
}

.no-action {
  color: var(--ink-4);
  font-size: 12px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  padding: 14px 20px;
  border-top: 1px solid var(--line);
}

/* ---------------- 表单 ---------------- */
.service-form :deep(.el-form-item) {
  margin-bottom: 20px;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  column-gap: 20px;
}

.field-tip {
  margin: 0;
  color: var(--ink-4);
  font-size: 11.5px;
  line-height: 1.6;
}

.cover-field {
  display: flex;
  align-items: flex-start;
  gap: 16px;
}

.cover-preview {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 112px;
  height: 84px;
  overflow: hidden;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #faf7f2;
}

.cover-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-empty {
  color: var(--ink-4);
  font-size: 11.5px;
}

.cover-actions {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 8px;
  padding-top: 2px;
}

.cover-actions :deep(.el-button + .el-button) {
  margin-left: 0;
}
</style>
