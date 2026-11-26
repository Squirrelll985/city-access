<template>
  <div class="page-card">
    <div class="toolbar">
      <span class="toolbar-title">{{ isAdmin ? '资讯管理' : '政策与就业资讯' }}</span>
      <el-select v-model="query.category" placeholder="分类" clearable style="width: 130px" @change="search">
        <el-option label="政策解读" value="POLICY" />
        <el-option label="就业资讯" value="EMPLOYMENT" />
        <el-option label="反诈警示" value="FRAUD" />
      </el-select>
      <el-input v-model="query.keyword" placeholder="标题关键字" clearable style="width: 200px"
                @keyup.enter="search" />
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
      <el-button v-if="isAdmin" type="success" @click="openCreate">发布资讯</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="title" label="标题" min-width="280" show-overflow-tooltip />
      <el-table-column label="分类" width="100">
        <template #default="{ row }">
          <el-tag :type="categoryType(row.category)" size="small">{{ categoryText(row.category) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="province" label="适用省份" width="100">
        <template #default="{ row }">{{ row.province || '全国' }}</template>
      </el-table-column>
      <el-table-column prop="viewCount" label="浏览" width="80" />
      <el-table-column prop="publishTime" label="发布时间" width="170" />
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openRead(row)">阅读</el-button>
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

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑资讯' : '发布资讯'" width="680px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" />
        </el-form-item>
        <el-row>
          <el-col :span="12">
            <el-form-item label="分类">
              <el-select v-model="form.category" style="width: 100%">
                <el-option label="政策解读" value="POLICY" />
                <el-option label="就业资讯" value="EMPLOYMENT" />
                <el-option label="反诈警示" value="FRAUD" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="适用省份">
              <el-input v-model="form.province" placeholder="留空表示全国" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="正文">
          <el-input v-model="form.content" type="textarea" :rows="8" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">已发布</el-radio>
            <el-radio :value="0">草稿</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="readerVisible" :title="reader?.title" size="560px">
      <div class="article-meta">
        <el-tag :type="categoryType(reader?.category)" size="small">{{ categoryText(reader?.category) }}</el-tag>
        <span>{{ reader?.publishTime }}</span>
        <span>浏览 {{ reader?.viewCount }}</span>
      </div>
      <div class="article-content">{{ reader?.content }}</div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createArticle, deleteArticle, getArticle, pageArticle, updateArticle } from '../api'
import { isAdmin } from '../store/user'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const query = reactive({ current: 1, size: 10, category: '', keyword: '' })

const dialogVisible = ref(false)
const readerVisible = ref(false)
const reader = ref(null)
const formRef = ref()
const form = reactive(emptyForm())

const rules = { title: [{ required: true, message: '请输入标题', trigger: 'blur' }] }

function emptyForm() {
  return { id: null, title: '', content: '', category: 'POLICY', province: '', status: 1 }
}

async function load() {
  loading.value = true
  try {
    const res = await pageArticle({ ...query })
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
  query.category = ''
  query.keyword = ''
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

async function openRead(row) {
  const res = await getArticle(row.id)
  reader.value = res.data
  readerVisible.value = true
  load()
}

async function save() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (form.id) {
      await updateArticle(form.id, { ...form })
      ElMessage.success('保存成功')
    } else {
      await createArticle({ ...form })
      ElMessage.success('发布成功')
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确定删除「${row.title}」吗？`, '删除确认', { type: 'warning' })
  await deleteArticle(row.id)
  ElMessage.success('删除成功')
  load()
}

const categoryText = (c) => ({ POLICY: '政策', EMPLOYMENT: '就业', FRAUD: '反诈' }[c] || c)
const categoryType = (c) => ({ POLICY: 'primary', EMPLOYMENT: 'success', FRAUD: 'danger' }[c] || 'info')

onMounted(load)
</script>

<style scoped>
.pager {
  margin-top: 14px;
  display: flex;
  justify-content: flex-end;
}

.article-meta {
  display: flex;
  gap: 10px;
  align-items: center;
  color: #909399;
  font-size: 12px;
  margin-bottom: 16px;
}

.article-content {
  white-space: pre-wrap;
  line-height: 1.9;
  color: #303133;
}
</style>
