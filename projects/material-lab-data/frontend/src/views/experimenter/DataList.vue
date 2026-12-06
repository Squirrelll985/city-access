<template>
  <el-card>
    <template #header>
      <span>实验数据（项目 {{ projectId }}）</span>
      <el-button style="float:right" type="primary" @click="openAdd">新增</el-button>
      <el-button style="float:right;margin-right:8px" @click="doImport">Excel导入</el-button>
      <el-button style="float:right;margin-right:8px" @click="dlTemplate">模板下载</el-button>
      <el-button style="float:right;margin-right:8px" @click="doExport">导出</el-button>
    </template>
    <el-form inline class="filters">
      <el-form-item label="样本编号"><el-input v-model="q.sampleNo" clearable placeholder="模糊" style="width:140px" /></el-form-item>
      <el-form-item label="批次"><el-input v-model="q.batchNo" clearable style="width:120px" /></el-form-item>
      <el-form-item label="检测日期">
        <el-date-picker v-model="q.dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="至" start-placeholder="起" end-placeholder="止" />
      </el-form-item>
      <el-form-item label="仅异常">
        <el-select v-model="q.isAbnormal" clearable placeholder="全部" style="width:100px">
          <el-option label="是" :value="1" />
          <el-option label="否" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item><el-button type="primary" @click="search">查询</el-button></el-form-item>
    </el-form>
    <input ref="fileRef" type="file" accept=".xlsx,.xls" style="display:none" @change="onFile" />
    <el-table :data="rows" border v-loading="loading">
      <el-table-column prop="sampleNo" label="样本编号" width="120" />
      <el-table-column prop="batchNo" label="批次" width="100" />
      <el-table-column prop="testDate" label="检测日期" width="120" />
      <el-table-column prop="dataJson" label="业务数据(JSON)" min-width="200" show-overflow-tooltip />
      <el-table-column label="异常" width="70">
        <template #default="{ row }">{{ row.isAbnormal ? '是' : '否' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button link type="primary" @click="edit(row)">编辑</el-button>
          <el-button link type="danger" @click="del(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="page.current" :total="page.total" layout="total, prev, pager, next" @current-change="load" />

    <el-dialog v-model="dlg" :title="form.id ? '编辑' : '新增'" width="560px">
      <el-form label-width="100px">
        <el-form-item label="样本编号" required><el-input v-model="form.sampleNo" /></el-form-item>
        <el-form-item label="批次"><el-input v-model="form.batchNo" /></el-form-item>
        <el-form-item label="检测日期" required><el-date-picker v-model="form.testDate" value-format="YYYY-MM-DD" type="date" /></el-form-item>
        <el-form-item v-for="f in templates" :key="f.fieldCode" :label="f.fieldName">
          <el-input v-model="dyn[f.fieldCode]" :placeholder="f.unit ? '单位 ' + f.unit : ''" />
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg=false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import http from '@/api/http'
import { ElMessage, ElMessageBox } from 'element-plus'

const route = useRoute()
const projectId = Number(route.params.projectId)
const loading = ref(false)
const rows = ref([])
const page = reactive({ current: 1, size: 10, total: 0 })
const q = reactive({ sampleNo: '', batchNo: '', dateRange: null, isAbnormal: null })
const templates = ref([])
const project = ref(null)
const dlg = ref(false)
const form = reactive({ id: null, projectId, sampleNo: '', batchNo: '', testDate: '', remark: '', dataJson: '{}' })
const dyn = reactive({})
const fileRef = ref(null)

async function loadProject() {
  project.value = await http.get('/projects/' + projectId)
  templates.value = await http.get('/experiment-types/' + project.value.experimentTypeId + '/templates')
}

function search() {
  page.current = 1
  load()
}

async function load() {
  loading.value = true
  try {
    const params = {
      projectId,
      current: page.current,
      size: page.size,
      sampleNo: q.sampleNo || undefined,
      batchNo: q.batchNo || undefined,
      isAbnormal: q.isAbnormal === null || q.isAbnormal === undefined ? undefined : q.isAbnormal
    }
    if (q.dateRange && q.dateRange.length === 2) {
      params.testDateStart = q.dateRange[0]
      params.testDateEnd = q.dateRange[1]
    }
    const data = await http.get('/data', { params })
    rows.value = data.records
    page.total = data.total
  } finally {
    loading.value = false
  }
}

async function dlTemplate() {
  const token = localStorage.getItem('token')
  const res = await fetch('/api/data/template?projectId=' + projectId, {
    headers: { Authorization: 'Bearer ' + token }
  })
  const blob = await res.blob()
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = 'experiment_data_template.xlsx'
  a.click()
}

function openAdd() {
  form.id = null
  form.sampleNo = ''
  form.batchNo = ''
  form.testDate = new Date().toISOString().slice(0, 10)
  form.remark = ''
  templates.value.forEach((t) => { dyn[t.fieldCode] = '' })
  dlg.value = true
}

function edit(row) {
  form.id = row.id
  form.sampleNo = row.sampleNo
  form.batchNo = row.batchNo
  form.testDate = row.testDate
  form.remark = row.remark
  let j = {}
  try { j = JSON.parse(row.dataJson || '{}') } catch (e) {}
  templates.value.forEach((t) => { dyn[t.fieldCode] = j[t.fieldCode] != null ? String(j[t.fieldCode]) : '' })
  dlg.value = true
}

async function save() {
  const j = {}
  templates.value.forEach((t) => {
    if (dyn[t.fieldCode]) j[t.fieldCode] = isNaN(Number(dyn[t.fieldCode])) ? dyn[t.fieldCode] : Number(dyn[t.fieldCode])
  })
  form.dataJson = JSON.stringify(j)
  form.projectId = projectId
  await http.post('/data', form)
  ElMessage.success('已保存')
  dlg.value = false
  load()
}

async function del(row) {
  await ElMessageBox.confirm('删除该条数据？')
  await http.delete('/data/' + row.id)
  load()
}

function doImport() { fileRef.value.click() }
async function onFile(e) {
  const f = e.target.files[0]
  if (!f) return
  const fd = new FormData()
  fd.append('file', f)
  fd.append('projectId', projectId)
  const res = await http.post('/data/import', fd)
  ElMessage.success('成功 ' + res.successCount + ' 条，失败 ' + res.errors.length)
  if (res.errors.length) console.warn(res.errors)
  e.target.value = ''
  load()
}

async function doExport() {
  const token = localStorage.getItem('token')
  const res = await fetch('/api/data/export?projectId=' + projectId, {
    headers: { Authorization: 'Bearer ' + token }
  })
  const blob = await res.blob()
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = 'export.xlsx'
  a.click()
}

onMounted(async () => {
  await loadProject()
  load()
})
</script>

<style scoped>
.filters { margin-bottom: 12px; flex-wrap: wrap; }
</style>
