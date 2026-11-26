<template>
  <div class="page-card">
    <div class="toolbar">
      <span class="toolbar-title">历年分数线管理</span>
      <el-select v-model="query.universityId" placeholder="院校" clearable filterable style="width: 200px"
                 @change="onUniversityChange">
        <el-option v-for="u in universities" :key="u.id" :label="u.name" :value="u.id" />
      </el-select>
      <el-select v-model="query.majorId" placeholder="专业(可不选)" clearable filterable style="width: 190px">
        <el-option v-for="m in majors" :key="m.id" :label="m.name" :value="m.id" />
      </el-select>
      <el-input v-model.number="query.year" placeholder="年份" style="width: 110px" />
      <el-input v-model="query.province" placeholder="省份" style="width: 110px" />
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
      <el-button type="success" @click="openCreate">新增记录</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="universityName" label="院校" min-width="150" show-overflow-tooltip />
      <el-table-column label="专业" min-width="150" show-overflow-tooltip>
        <template #default="{ row }">{{ row.majorName || '（院校投档线）' }}</template>
      </el-table-column>
      <el-table-column prop="year" label="年份" width="80" />
      <el-table-column prop="province" label="省份" width="90" />
      <el-table-column prop="batch" label="批次" width="100" />
      <el-table-column prop="subjectGroup" label="科类" width="90" />
      <el-table-column prop="minScore" label="最低分" width="90" />
      <el-table-column prop="minRank" label="最低位次" width="100" />
      <el-table-column prop="planNum" label="计划数" width="80" />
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

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑分数线' : '新增分数线'" width="580px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="院校" prop="universityId">
          <el-select v-model="form.universityId" filterable style="width: 100%"
                     @change="loadFormMajors">
            <el-option v-for="u in universities" :key="u.id" :label="u.name" :value="u.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="专业">
          <el-select v-model="form.majorId" filterable clearable style="width: 100%">
            <el-option v-for="m in formMajors" :key="m.id" :label="m.name" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-row>
          <el-col :span="12">
            <el-form-item label="年份" prop="year">
              <el-input-number v-model="form.year" :min="2015" :max="2035" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="省份" prop="province">
              <el-input v-model="form.province" placeholder="如：浙江" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="批次">
              <el-select v-model="form.batch" style="width: 100%" clearable>
                <el-option label="本科批" value="本科批" />
                <el-option label="本科一批" value="本科一批" />
                <el-option label="本科二批" value="本科二批" />
                <el-option label="专科批" value="专科批" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="科类">
              <el-select v-model="form.subjectGroup" style="width: 100%" clearable>
                <el-option label="物理类" value="物理类" />
                <el-option label="历史类" value="历史类" />
                <el-option label="理科" value="理科" />
                <el-option label="文科" value="文科" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="8">
            <el-form-item label="最低分">
              <el-input-number v-model="form.minScore" :min="0" :max="750" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="平均分">
              <el-input-number v-model="form.avgScore" :min="0" :max="750" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="最低位次">
              <el-input-number v-model="form.minRank" :min="0" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="招生计划数">
          <el-input-number v-model="form.planNum" :min="0" />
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
import {
  createScore, deleteScore, pageMajor, pageScore, universityOptions, updateScore
} from '../api'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const universities = ref([])
const majors = ref([])
const formMajors = ref([])
const query = reactive({
  current: 1, size: 10, universityId: null, majorId: null, year: null, province: ''
})

const dialogVisible = ref(false)
const formRef = ref()
const form = reactive(emptyForm())

const rules = {
  universityId: [{ required: true, message: '请选择院校', trigger: 'change' }],
  year: [{ required: true, message: '请填写年份', trigger: 'blur' }],
  province: [{ required: true, message: '请填写省份', trigger: 'blur' }]
}

function emptyForm() {
  return {
    id: null, universityId: null, majorId: null, year: new Date().getFullYear(),
    province: '浙江', batch: '本科批', subjectGroup: '物理类',
    minScore: null, avgScore: null, minRank: null, planNum: null
  }
}

async function load() {
  loading.value = true
  try {
    const res = await pageScore({ ...query })
    rows.value = res.data.records || []
    total.value = Number(res.data.total || 0)
  } finally {
    loading.value = false
  }
}

async function onUniversityChange(id) {
  query.majorId = null
  majors.value = id ? (await pageMajor({ universityId: id, current: 1, size: 200 })).data.records : []
  search()
}

async function loadFormMajors(id) {
  form.majorId = null
  formMajors.value = id ? (await pageMajor({ universityId: id, current: 1, size: 200 })).data.records : []
}

function search() {
  query.current = 1
  load()
}

function reset() {
  Object.assign(query, { current: 1, universityId: null, majorId: null, year: null, province: '' })
  majors.value = []
  load()
}

function openCreate() {
  Object.assign(form, emptyForm())
  form.universityId = query.universityId
  if (form.universityId) loadFormMajors(form.universityId)
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, emptyForm(), row)
  loadFormMajors(row.universityId)
  form.majorId = row.majorId
  dialogVisible.value = true
}

async function save() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (form.id) {
      await updateScore(form.id, { ...form })
      ElMessage.success('保存成功')
    } else {
      await createScore({ ...form })
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm('确定删除这条分数线记录吗？', '删除确认', { type: 'warning' })
  await deleteScore(row.id)
  ElMessage.success('删除成功')
  load()
}

onMounted(async () => {
  const res = await universityOptions()
  universities.value = res.data || []
  load()
})
</script>

<style scoped>
.pager {
  margin-top: 14px;
  display: flex;
  justify-content: flex-end;
}
</style>
