<template>
  <div class="page-card">
    <div class="toolbar">
      <span class="toolbar-title">专业管理</span>
      <el-select v-model="query.universityId" placeholder="选择院校" clearable filterable
                 style="width: 240px" @change="search">
        <el-option v-for="u in universities" :key="u.id" :label="u.name" :value="u.id" />
      </el-select>
      <el-input v-model="query.keyword" placeholder="专业名称" clearable style="width: 180px"
                @keyup.enter="search" />
      <el-select v-model="query.category" placeholder="门类" clearable style="width: 130px">
        <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
      </el-select>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
      <el-button type="success" :disabled="!query.universityId" @click="openCreate">新增专业</el-button>
    </div>

    <el-alert v-if="!query.universityId" type="info" :closable="false" show-icon
              title="请先在左上角选择一所院校，再维护该校开设的专业" style="margin-bottom: 12px" />

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="majorName" label="专业名称" min-width="180" show-overflow-tooltip />
      <el-table-column prop="category" label="门类" width="90" />
      <el-table-column prop="subjectRequire" label="选科要求" width="140" />
      <el-table-column prop="degree" label="授予学位" width="120" />
      <el-table-column prop="duration" label="学制" width="80" />
      <el-table-column prop="tuition" label="学费" width="100" />
      <el-table-column prop="planCount" label="计划数" width="90" />
      <el-table-column label="标记" width="110">
        <template #default="{ row }">
          <el-tag v-if="row.isNew === 1" type="success" size="small">新增</el-tag>
          <el-tag v-if="row.isStopped === 1" type="danger" size="small" style="margin-left: 4px">停招</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination background layout="total, sizes, prev, pager, next" :total="total"
                     v-model:current-page="query.current" v-model:page-size="query.size"
                     :page-sizes="[10, 20, 50]" @current-change="load" @size-change="search" />
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑专业' : '新增专业'" width="560px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="专业名称" required>
          <el-input v-model="form.majorName" placeholder="如：计算机科学与技术" />
        </el-form-item>
        <el-row>
          <el-col :span="12">
            <el-form-item label="门类">
              <el-select v-model="form.category" style="width: 100%" clearable>
                <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="授予学位"><el-input v-model="form.degree" /></el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="选科要求">
          <el-input v-model="form.subjectRequire" placeholder="如：物理+化学" />
        </el-form-item>
        <el-row>
          <el-col :span="12">
            <el-form-item label="学制"><el-input v-model="form.duration" placeholder="四年" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学费">
              <el-input-number v-model="form.tuition" :min="0" :step="500" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="招生计划">
          <el-input-number v-model="form.planCount" :min="0" />
        </el-form-item>
        <el-form-item label="标记">
          <el-checkbox v-model="form.isNew" :true-value="1" :false-value="0">新增专业</el-checkbox>
          <el-checkbox v-model="form.isStopped" :true-value="1" :false-value="0">停招</el-checkbox>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createMajor, deleteMajor, pageMajor, universityOptions, updateMajor } from '../api'

const categories = ['工学', '理学', '医学', '经济学', '管理学', '文学', '法学', '教育学', '农学', '艺术学']

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const universities = ref([])
const query = reactive({ current: 1, size: 10, universityId: null, keyword: '', category: '' })

const dialogVisible = ref(false)
const form = reactive(emptyForm())

function emptyForm() {
  return {
    id: null, majorId: null, collegeId: null, majorName: '', category: '', subjectRequire: '',
    degree: '', duration: '四年', tuition: null, planCount: null, isNew: 0, isStopped: 0, year: 2025
  }
}

async function load() {
  if (!query.universityId) {
    rows.value = []
    total.value = 0
    return
  }
  loading.value = true
  try {
    const res = await pageMajor({ ...query })
    rows.value = res.data.records || []
    total.value = Number(res.data.total || 0)
  } finally {
    loading.value = false
  }
}

function search() {
  query.current = 1
  load()
}

function reset() {
  query.keyword = ''
  query.category = ''
  search()
}

function openCreate() {
  Object.assign(form, emptyForm())
  form.collegeId = query.universityId
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, emptyForm(), row)
  form.collegeId = query.universityId
  dialogVisible.value = true
}

async function save() {
  if (!form.majorName) {
    ElMessage.warning('请填写专业名称')
    return
  }
  saving.value = true
  try {
    const payload = { ...form, collegeId: query.universityId }
    if (form.id) {
      await updateMajor(form.id, payload)
      ElMessage.success('保存成功')
    } else {
      await createMajor(payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确定删除专业「${row.majorName}」吗？`, '删除确认', { type: 'warning' })
  await deleteMajor(row.id)
  ElMessage.success('删除成功')
  load()
}

onMounted(async () => {
  const res = await universityOptions()
  universities.value = res.data || []
  if (universities.value.length) {
    query.universityId = universities.value[0].id
    load()
  }
})
</script>

<style scoped>
.pager {
  margin-top: 14px;
  display: flex;
  justify-content: flex-end;
}
</style>
