<template>
  <div>
    <div class="page-head">
      <div>
        <h1>班级管理</h1>
        <p>管理各年级班级信息、班主任与在班人数</p>
      </div>
      <div class="actions">
        <el-input
          v-model="keyword"
          placeholder="搜索班级名称 / 编号 / 专业"
          clearable
          style="width: 250px"
          @keyup.enter="load"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button type="primary" :icon="'Plus'" @click="openCreate">新增班级</el-button>
      </div>
    </div>

    <div v-loading="loading">
      <div v-if="list.length" class="class-grid">
        <div v-for="item in list" :key="item.id" class="class-card">
          <div class="cc-top">
            <div>
              <span class="cc-no">{{ item.classNo }}</span>
              <h4>{{ item.className }}</h4>
            </div>
            <el-dropdown trigger="click" @command="(command) => onCommand(command, item)">
              <el-button link :icon="'MoreFilled'" />
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="edit">编辑班级</el-dropdown-item>
                  <el-dropdown-item v-if="admin" command="delete" divided>删除班级</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>

          <div class="cc-meta">
            <span>年级 <b>{{ item.gradeYear }} 级</b></span>
            <span>专业 <b>{{ item.major }}</b></span>
            <span>班主任 <b>{{ item.headTeacher || '未指定' }}</b></span>
          </div>

          <div class="cc-bar"><i :style="{ width: widthPercent(item) + '%' }" /></div>
          <div class="cc-foot">
            <span>在班 {{ item.studentCount }} 人</span>
            <span>{{ item.remark || '暂无备注' }}</span>
          </div>
        </div>
      </div>
      <el-empty v-else description="暂无班级数据" />
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑班级' : '新增班级'"
      width="560px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="86px">
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="班级编号" prop="classNo">
              <el-input v-model="form.classNo" placeholder="如 RJ2301" maxlength="30" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="年级" prop="gradeYear">
              <el-input-number v-model="form.gradeYear" :min="2000" :max="2100" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="班级名称" prop="className">
          <el-input v-model="form.className" placeholder="如 软件工程2023级1班" maxlength="80" />
        </el-form-item>
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="专业" prop="major">
              <el-input v-model="form.major" placeholder="如 软件工程" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="班主任" prop="headTeacher">
              <el-input v-model="form.headTeacher" placeholder="选填" maxlength="50" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="300" placeholder="选填" />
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { classApi } from '../api'
import { isAdmin } from '../store/auth'

const admin = isAdmin()
const loading = ref(false)
const saving = ref(false)
const keyword = ref('')
const list = ref([])
const maxCount = ref(1)

const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref(null)

const empty = () => ({ classNo: '', className: '', gradeYear: new Date().getFullYear(), major: '', headTeacher: '', remark: '' })
const form = reactive(empty())

const rules = {
  classNo: [{ required: true, message: '请输入班级编号', trigger: 'blur' }],
  className: [{ required: true, message: '请输入班级名称', trigger: 'blur' }],
  gradeYear: [{ required: true, message: '请输入年级', trigger: 'blur' }],
  major: [{ required: true, message: '请输入专业', trigger: 'blur' }]
}

const widthPercent = (item) => {
  if (!maxCount.value) return 0
  return Math.max(6, Math.round((item.studentCount / maxCount.value) * 100))
}

async function load() {
  loading.value = true
  try {
    const result = await classApi.list(keyword.value)
    list.value = result.data || []
    maxCount.value = Math.max(1, ...list.value.map((item) => item.studentCount || 0))
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, empty())
  dialogVisible.value = true
}

function openEdit(item) {
  editingId.value = item.id
  Object.assign(form, {
    classNo: item.classNo,
    className: item.className,
    gradeYear: item.gradeYear,
    major: item.major,
    headTeacher: item.headTeacher || '',
    remark: item.remark || ''
  })
  dialogVisible.value = true
}

async function submit() {
  if (!(await formRef.value.validate().catch(() => false))) return
  saving.value = true
  try {
    const result = editingId.value
      ? await classApi.update(editingId.value, form)
      : await classApi.create(form)
    ElMessage.success(result.message || '保存成功')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(item) {
  try {
    await ElMessageBox.confirm(`确定删除班级「${item.className}」吗？`, '删除班级', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    const result = await classApi.remove(item.id)
    ElMessage.success(result.message || '删除成功')
    load()
  } catch {
    /* 错误提示已由请求拦截器处理 */
  }
}

function onCommand(command, item) {
  if (command === 'edit') openEdit(item)
  if (command === 'delete') remove(item)
}

onMounted(load)
</script>
