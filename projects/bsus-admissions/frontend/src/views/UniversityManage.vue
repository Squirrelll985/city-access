<template>
  <div class="page-card">
    <div class="toolbar">
      <span class="toolbar-title">{{ pageTitle }}<span v-if="!isAdmin" class="sub">（只读，仅管理员可修改）</span></span>
      <el-input v-model="query.keyword" placeholder="院校名称关键字" clearable style="width: 200px"
                @keyup.enter="search" />
      <el-select v-model="query.province" placeholder="省份" clearable style="width: 130px">
        <el-option v-for="p in provinces" :key="p" :label="p" :value="p" />
      </el-select>
      <el-select v-model="query.level" placeholder="层次" clearable style="width: 130px">
        <el-option v-for="l in levels" :key="l" :label="l" :value="l" />
      </el-select>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
      <el-button v-if="isAdmin" type="success" @click="openCreate">新增院校</el-button>
      <el-upload v-if="isAdmin" :show-file-list="false" :http-request="uploadExcel" accept=".xlsx,.xls">
        <el-button type="warning">导入 Excel</el-button>
      </el-upload>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe size="default">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="name" label="院校名称" min-width="180" show-overflow-tooltip />
      <el-table-column prop="province" label="省份" width="90" />
      <el-table-column prop="city" label="城市" width="90" />
      <el-table-column label="层次" width="110">
        <template #default="{ row }">
          <el-tag :type="levelType(row.level)" size="small">{{ row.level || '-' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="type" label="类型" width="90" />
      <el-table-column label="双一流" width="90">
        <template #default="{ row }">{{ row.isDoubleFirst === 1 ? '是' : '否' }}</template>
      </el-table-column>
      <el-table-column prop="updatedAt" label="更新时间" width="170" />
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          <el-button v-if="isAdmin" link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button v-if="isAdmin" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination background layout="total, sizes, prev, pager, next" :total="total"
                     v-model:current-page="query.current" v-model:page-size="query.size"
                     :page-sizes="[10, 20, 50]" @current-change="load" @size-change="search" />
    </div>

    <!-- 新增 / 编辑 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑院校' : '新增院校'" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="院校名称" prop="name">
          <el-input v-model="form.name" placeholder="如：浙江大学" />
        </el-form-item>
        <el-row>
          <el-col :span="12">
            <el-form-item label="省份"><el-input v-model="form.province" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="城市"><el-input v-model="form.city" /></el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="层次">
              <el-select v-model="form.level" style="width: 100%" clearable>
                <el-option v-for="l in levels" :key="l" :label="l" :value="l" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="类型">
              <el-select v-model="form.type" style="width: 100%" clearable>
                <el-option v-for="t in types" :key="t" :label="t" :value="t" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="是否双一流">
          <el-switch v-model="form.isDoubleFirst" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="官网"><el-input v-model="form.website" placeholder="https://" /></el-form-item>
        <el-form-item label="简介">
          <el-input v-model="form.intro" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">正常</el-radio>
            <el-radio :value="0">停招</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <!-- 详情 -->
    <el-drawer v-model="detailVisible" title="院校详情" size="480px">
      <el-descriptions v-if="detail" :column="1" border>
        <el-descriptions-item label="院校名称">{{ detail.name }}</el-descriptions-item>
        <el-descriptions-item label="所在地">{{ detail.province }} {{ detail.city }}</el-descriptions-item>
        <el-descriptions-item label="层次">{{ detail.level }}</el-descriptions-item>
        <el-descriptions-item label="类型">{{ detail.type }}</el-descriptions-item>
        <el-descriptions-item label="双一流">{{ detail.isDoubleFirst === 1 ? '是' : '否' }}</el-descriptions-item>
        <el-descriptions-item label="官网">{{ detail.website }}</el-descriptions-item>
        <el-descriptions-item label="简介">{{ detail.intro }}</el-descriptions-item>
      </el-descriptions>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createUniversity, deleteUniversity, importUniversity, pageUniversity,
  universityProvinces, updateUniversity
} from '../api'
import { isAdmin } from '../store/user'

const router = useRouter()
const route = useRoute()

const pageTitle = computed(() => (isAdmin.value ? '院校管理' : '院校查询'))

const levels = ['985', '211', '双一流', '普通本科', '专科']
const types = ['综合', '理工', '师范', '财经', '医药', '农林', '政法', '军事', '艺术']

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const provinces = ref([])
const query = reactive({ current: 1, size: 10, keyword: '', province: '', level: '' })

const dialogVisible = ref(false)
const detailVisible = ref(false)
const detail = ref(null)
const formRef = ref()
const form = reactive(emptyForm())

const rules = {
  name: [{ required: true, message: '请输入院校名称', trigger: 'blur' }]
}

function emptyForm() {
  return {
    id: null, name: '', province: '', city: '', level: '', type: '',
    isDoubleFirst: 0, website: '', intro: '', status: 1
  }
}

async function load() {
  loading.value = true
  try {
    const res = await pageUniversity({ ...query })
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
  query.province = ''
  query.level = ''
  search()
}

function openCreate() {
  Object.assign(form, emptyForm())
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, emptyForm(), row)
  dialogVisible.value = true
}

function openDetail(row) {
  router.push(`/college/${row.id}`)
}

async function save() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    const payload = { ...form }
    if (form.id) {
      await updateUniversity(form.id, payload)
      ElMessage.success('保存成功')
    } else {
      await createUniversity(payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确定删除院校「${row.name}」吗？删除后不可恢复。`, '删除确认', {
    type: 'warning'
  })
  await deleteUniversity(row.id)
  ElMessage.success('删除成功')
  load()
}

async function uploadExcel({ file }) {
  const formData = new FormData()
  formData.append('file', file)
  const res = await importUniversity(formData)
  const data = res.data || {}
  if (data.failed > 0) {
    ElMessageBox.alert(
      (data.failures || []).map((f) => `第 ${f.row} 行：${f.reason}`).join('\n'),
      `导入完成：成功 ${data.success} 条，失败 ${data.failed} 条`,
      { type: 'warning' }
    )
  } else {
    ElMessage.success(`导入成功 ${data.success} 条`)
  }
  load()
}

const levelType = (level) => {
  if (level === '985' || level === '211') return 'danger'
  if (level === '双一流') return 'warning'
  return 'info'
}

onMounted(async () => {
  // 从首页搜索跳转过来时带上关键字
  if (route.query.keyword) {
    query.keyword = String(route.query.keyword)
  }
  await load()
  const res = await universityProvinces()
  provinces.value = res.data || []
})
</script>

<style scoped>
.sub {
  font-size: 12px;
  color: #909399;
  font-weight: normal;
}

.pager {
  margin-top: 14px;
  display: flex;
  justify-content: flex-end;
}
</style>
