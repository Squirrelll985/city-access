<template>
  <div>
    <div class="page-head">
      <div>
        <h1>学生管理</h1>
        <p>维护学生档案，按学号、姓名、专业、班级等条件组合筛选</p>
      </div>
      <div class="actions">
        <el-button type="primary" :icon="'Plus'" @click="openCreate">新增学生</el-button>
      </div>
    </div>

    <div class="filter-card">
      <div class="filter-row">
        <el-input
          v-model="filter.keyword"
          class="filter-item wide"
          clearable
          placeholder="搜索学号 / 姓名 / 专业 / 手机号"
          @keyup.enter="search"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="filter.gender" class="filter-item" clearable placeholder="性别" style="width: 110px">
          <el-option label="男" value="男" />
          <el-option label="女" value="女" />
        </el-select>
        <el-select v-model="filter.major" class="filter-item" clearable filterable placeholder="专业">
          <el-option v-for="item in majors" :key="item" :label="item" :value="item" />
        </el-select>
        <el-select v-model="filter.classId" class="filter-item" clearable filterable placeholder="班级">
          <el-option v-for="item in classes" :key="item.id" :label="item.className" :value="item.id" />
        </el-select>
        <el-select v-model="filter.status" class="filter-item" clearable placeholder="学籍状态" style="width: 130px">
          <el-option v-for="item in statuses" :key="item" :label="item" :value="item" />
        </el-select>
        <el-date-picker
          v-model="filter.range"
          type="daterange"
          value-format="YYYY-MM-DD"
          start-placeholder="入学开始"
          end-placeholder="入学结束"
          style="width: 250px"
        />
        <div class="filter-actions">
          <el-button type="primary" :icon="'Search'" @click="search">查询</el-button>
          <el-button :icon="'RefreshLeft'" @click="reset">重置</el-button>
        </div>
      </div>
    </div>

    <div class="table-card">
      <div class="table-toolbar">
        <el-button type="primary" :icon="'Plus'" @click="openCreate">新增学生</el-button>
        <el-button :icon="'Upload'" @click="openImport">批量导入</el-button>
        <el-button :icon="'Download'" :loading="exporting" @click="exportExcel">导出 Excel</el-button>
        <el-button
          v-if="admin"
          type="danger"
          plain
          :icon="'Delete'"
          :disabled="!selectedIds.length"
          @click="batchRemove"
        >
          批量删除
        </el-button>
        <span class="count">共 {{ total }} 条记录</span>
      </div>

      <el-table
        v-loading="loading"
        :data="rows"
        row-key="id"
        stripe
        empty-text="暂无学生数据"
        @selection-change="onSelectionChange"
        @sort-change="onSortChange"
      >
        <el-table-column v-if="admin" type="selection" width="46" />
        <el-table-column label="学生" min-width="165">
          <template #default="{ row }">
            <div class="cell-user">
              <div class="cell-avatar">{{ row.name?.slice(0, 1) }}</div>
              <div>
                <b>{{ row.name }}</b>
                <span class="mono">{{ row.studentNo }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="gender" label="性别" width="64" align="center" />
        <el-table-column prop="age" label="年龄" width="76" align="center" sortable="custom" />
        <el-table-column label="班级" min-width="145">
          <template #default="{ row }">
            <span :class="{ muted: !row.className }">{{ row.className || '未分班' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="major" label="专业" min-width="130" show-overflow-tooltip />
        <el-table-column prop="phone" label="手机号" width="118" />
        <el-table-column label="学籍" width="86" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="light" size="small">{{ row.status || '在读' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="admissionDate" label="入学日期" width="108" sortable="custom" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-popconfirm
              v-if="admin"
              width="220"
              title="删除该学生及其全部成绩记录？"
              confirm-button-text="删除"
              cancel-button-text="取消"
              @confirm="remove(row)"
            >
              <template #reference>
                <el-button link type="danger">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @current-change="load"
        @size-change="onSizeChange"
      />
    </div>

    <StudentForm ref="studentFormRef" :classes="classes" :majors="majors" @saved="load" />
    <StudentDetailDrawer ref="detailRef" @edit="onEditFromDetail" />

    <el-dialog v-model="importVisible" title="批量导入学生" width="540px" :close-on-click-modal="false">
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="请先下载模板并按表头填写；学号重复的行会自动跳过，班级名称需与系统一致。"
      />
      <div style="margin: 16px 0">
        <el-upload
          v-model:file-list="fileList"
          drag
          :auto-upload="false"
          :limit="1"
          accept=".xlsx,.xls"
          :on-change="onFileChange"
          :on-remove="onFileRemove"
        >
          <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
          <div class="el-upload__text">拖拽文件到此处，或 <em>点击选择文件</em></div>
          <template #tip>
            <div class="el-upload__tip">仅支持 .xlsx / .xls 格式，大小不超过 10MB</div>
          </template>
        </el-upload>
      </div>
      <el-button link type="primary" @click="downloadTemplate">
        <el-icon><Download /></el-icon> 下载导入模板
      </el-button>

      <div v-if="importResult" style="margin-top: 14px">
        <el-alert
          :type="importResult.failCount ? 'warning' : 'success'"
          :closable="false"
          show-icon
          :title="`成功 ${importResult.successCount} 条，跳过 ${importResult.skipCount} 条，失败 ${importResult.failCount} 条`"
        />
        <ul v-if="importResult.errors?.length" class="import-errors">
          <li v-for="(error, index) in importResult.errors" :key="index">{{ error }}</li>
        </ul>
      </div>

      <template #footer>
        <el-button @click="importVisible = false">关闭</el-button>
        <el-button type="primary" :loading="importLoading" @click="doImport">开始导入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { classApi, studentApi } from '../api'
import { isAdmin } from '../store/auth'
import { saveBlobResponse } from '../utils'
import StudentForm from '../components/StudentForm.vue'
import StudentDetailDrawer from '../components/StudentDetailDrawer.vue'

const admin = isAdmin()
const statuses = ['在读', '休学', '毕业', '退学']

const loading = ref(false)
const exporting = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const selectedIds = ref([])
const classes = ref([])
const majors = ref([])

const filter = reactive({
  keyword: '',
  gender: '',
  major: '',
  classId: null,
  status: '',
  range: []
})

const sort = reactive({ prop: '', order: '' })

const studentFormRef = ref(null)
const detailRef = ref(null)

const importVisible = ref(false)
const importLoading = ref(false)
const importResult = ref(null)
const fileList = ref([])
const selectedFile = ref(null)

const statusType = (status) =>
  ({ 在读: 'success', 休学: 'warning', 毕业: 'info', 退学: 'danger' })[status] || 'info'

function params(extra = {}) {
  return {
    page: page.value,
    size: size.value,
    keyword: filter.keyword || undefined,
    gender: filter.gender || undefined,
    major: filter.major || undefined,
    classId: filter.classId || undefined,
    status: filter.status || undefined,
    admissionFrom: filter.range?.[0] || undefined,
    admissionTo: filter.range?.[1] || undefined,
    sortBy: sort.prop || 'id',
    sortOrder: sort.order || 'desc',
    ...extra
  }
}

async function load() {
  loading.value = true
  try {
    const result = await studentApi.page(params())
    rows.value = result.data.records || []
    total.value = result.data.total || 0
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function reset() {
  Object.assign(filter, { keyword: '', gender: '', major: '', classId: null, status: '', range: [] })
  sort.prop = ''
  sort.order = ''
  page.value = 1
  load()
}

function onSizeChange() {
  page.value = 1
  load()
}

function onSortChange({ prop, order }) {
  sort.prop = order ? prop : ''
  sort.order = order === 'ascending' ? 'asc' : order === 'descending' ? 'desc' : ''
  page.value = 1
  load()
}

function onSelectionChange(selection) {
  selectedIds.value = selection.map((item) => item.id)
}

function openCreate() {
  studentFormRef.value.open()
}

function openEdit(row) {
  studentFormRef.value.open(row)
}

function openDetail(row) {
  detailRef.value.open(row.id)
}

function onEditFromDetail(student) {
  detailRef.value.close()
  studentFormRef.value.open(student)
}

async function remove(row) {
  const result = await studentApi.remove(row.id)
  ElMessage.success(result.message || '删除成功')
  load()
}

async function batchRemove() {
  try {
    await ElMessageBox.confirm(
      `确定删除选中的 ${selectedIds.value.length} 名学生及其成绩记录吗？此操作不可恢复。`,
      '批量删除',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  const result = await studentApi.batchDelete(selectedIds.value)
  ElMessage.success(result.message || '删除成功')
  load()
}

async function exportExcel() {
  exporting.value = true
  try {
    const response = await studentApi.exportExcel(params({ page: 1, size: 10000 }))
    saveBlobResponse(response, '学生信息.xlsx')
    ElMessage.success('导出成功')
  } finally {
    exporting.value = false
  }
}

function openImport() {
  importVisible.value = true
  importResult.value = null
  selectedFile.value = null
  fileList.value = []
}

function onFileChange(file) {
  selectedFile.value = file.raw
  fileList.value = [file]
}

function onFileRemove() {
  selectedFile.value = null
}

async function downloadTemplate() {
  const response = await studentApi.template()
  saveBlobResponse(response, '学生导入模板.xlsx')
}

async function doImport() {
  if (!selectedFile.value) {
    ElMessage.warning('请先选择要导入的 Excel 文件')
    return
  }
  importLoading.value = true
  try {
    const result = await studentApi.importExcel(selectedFile.value)
    importResult.value = result.data
    ElMessage.success(result.message)
    load()
  } finally {
    importLoading.value = false
  }
}

onMounted(async () => {
  const [classResult, majorResult] = await Promise.all([classApi.list(), studentApi.majors()])
  classes.value = classResult.data || []
  majors.value = majorResult.data || []
  await load()
})
</script>

<style scoped>
.import-errors {
  margin: 10px 0 0;
  padding-left: 18px;
  max-height: 150px;
  overflow-y: auto;
  color: #d97706;
  font-size: 12px;
  line-height: 1.8;
}
</style>
