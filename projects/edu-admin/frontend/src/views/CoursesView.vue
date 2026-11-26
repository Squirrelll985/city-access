<template>
  <div>
    <div class="page-head">
      <div>
        <h1>课程管理</h1>
        <p>维护课程编号、学分、学时与开课学期，查看选课人数</p>
      </div>
      <div class="actions">
        <el-button type="primary" :icon="'Plus'" @click="openCreate">新增课程</el-button>
      </div>
    </div>

    <div class="filter-card">
      <div class="filter-row">
        <el-input
          v-model="keyword"
          class="filter-item wide"
          clearable
          placeholder="搜索课程名称 / 编号 / 教师"
          @keyup.enter="load"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="semester" class="filter-item" clearable placeholder="开课学期" style="width: 160px">
          <el-option v-for="item in semesters" :key="item" :label="item" :value="item" />
        </el-select>
        <div class="filter-actions">
          <el-button type="primary" :icon="'Search'" @click="load">查询</el-button>
          <el-button :icon="'RefreshLeft'" @click="reset">重置</el-button>
        </div>
      </div>
    </div>

    <div class="table-card">
      <div class="table-toolbar">
        <el-button type="primary" :icon="'Plus'" @click="openCreate">新增课程</el-button>
        <span class="count">共 {{ list.length }} 门课程</span>
      </div>
      <el-table v-loading="loading" :data="list" stripe empty-text="暂无课程数据">
        <el-table-column prop="courseNo" label="课程编号" width="110" />
        <el-table-column prop="courseName" label="课程名称" min-width="170" />
        <el-table-column prop="credit" label="学分" width="80" align="center">
          <template #default="{ row }">{{ Number(row.credit).toFixed(1) }}</template>
        </el-table-column>
        <el-table-column prop="hours" label="学时" width="80" align="center" />
        <el-table-column prop="teacher" label="任课教师" width="110" />
        <el-table-column prop="semester" label="开课学期" width="125" />
        <el-table-column label="类型" width="80" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.courseType === '必修' ? 'primary' : 'success'" effect="plain">
              {{ row.courseType }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="选课人数" width="100" align="center">
          <template #default="{ row }">{{ row.scoreCount }} 人</template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-popconfirm
              v-if="admin"
              width="240"
              title="删除课程会同时删除该课程的全部成绩，确定吗？"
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
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑课程' : '新增课程'"
      width="600px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="86px">
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="课程编号" prop="courseNo">
              <el-input v-model="form.courseNo" placeholder="如 CS201" maxlength="30" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="课程名称" prop="courseName">
              <el-input v-model="form.courseName" placeholder="如 数据库原理" maxlength="80" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="学分" prop="credit">
              <el-input-number v-model="form.credit" :min="0.5" :max="10" :step="0.5" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学时" prop="hours">
              <el-input-number v-model="form.hours" :min="1" :max="200" :step="8" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="任课教师" prop="teacher">
              <el-input v-model="form.teacher" placeholder="选填" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="课程类型" prop="courseType">
              <el-select v-model="form.courseType" style="width: 100%">
                <el-option label="必修" value="必修" />
                <el-option label="选修" value="选修" />
                <el-option label="实践" value="实践" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="开课学期" prop="semester">
          <el-select
            v-model="form.semester"
            filterable
            allow-create
            default-first-option
            placeholder="选择或输入学期，如 2025-2026-1"
            style="width: 100%"
          >
            <el-option v-for="item in semesters" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { courseApi } from '../api'
import { isAdmin } from '../store/auth'

const admin = isAdmin()
const loading = ref(false)
const saving = ref(false)
const keyword = ref('')
const semester = ref('')
const list = ref([])
const semesters = ref([])

const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref(null)

const empty = () => ({
  courseNo: '',
  courseName: '',
  credit: 3,
  hours: 48,
  teacher: '',
  semester: semesters.value[0] || '2025-2026-1',
  courseType: '必修'
})
const form = reactive(empty())

const rules = {
  courseNo: [{ required: true, message: '请输入课程编号', trigger: 'blur' }],
  courseName: [{ required: true, message: '请输入课程名称', trigger: 'blur' }],
  credit: [{ required: true, message: '请输入学分', trigger: 'blur' }],
  semester: [{ required: true, message: '请输入开课学期', trigger: 'change' }]
}

async function load() {
  loading.value = true
  try {
    const result = await courseApi.list({ keyword: keyword.value, semester: semester.value })
    list.value = result.data || []
  } finally {
    loading.value = false
  }
}

function reset() {
  keyword.value = ''
  semester.value = ''
  load()
}

function openCreate() {
  editingId.value = null
  Object.assign(form, empty())
  dialogVisible.value = true
}

function openEdit(item) {
  editingId.value = item.id
  Object.assign(form, {
    courseNo: item.courseNo,
    courseName: item.courseName,
    credit: Number(item.credit),
    hours: item.hours,
    teacher: item.teacher || '',
    semester: item.semester,
    courseType: item.courseType || '必修'
  })
  dialogVisible.value = true
}

async function submit() {
  if (!(await formRef.value.validate().catch(() => false))) return
  saving.value = true
  try {
    const result = editingId.value
      ? await courseApi.update(editingId.value, form)
      : await courseApi.create(form)
    ElMessage.success(result.message || '保存成功')
    dialogVisible.value = false
    await load()
    const semestersResult = await courseApi.semesters()
    semesters.value = semestersResult.data || []
  } finally {
    saving.value = false
  }
}

async function remove(item) {
  try {
    const result = await courseApi.remove(item.id)
    ElMessage.success(result.message || '删除成功')
    load()
  } catch {
    /* 错误提示已由请求拦截器处理 */
  }
}

onMounted(async () => {
  const result = await courseApi.semesters()
  semesters.value = result.data || []
  await load()
})
</script>
