<template>
  <div class="page-card">
    <div class="toolbar">
      <el-input
        v-model="query.keyword"
        placeholder="公告标题"
        style="width: 220px"
        clearable
        @keyup.enter="search"
      />
      <el-button type="primary" :icon="Search" @click="search">查询</el-button>
      <div class="spacer"></div>
      <el-button type="success" :icon="Plus" @click="openEdit()">发布公告</el-button>
    </div>

    <el-table :data="list" v-loading="loading" style="width: 100%">
      <el-table-column prop="title" label="标题" min-width="240" show-overflow-tooltip />
      <el-table-column label="类型" width="110">
        <template #default="{ row }">
          <el-tag :type="typeTag(row.type)" effect="plain" size="small">{{ typeText(row.type) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain" size="small">
            {{ row.status === 1 ? '已发布' : '草稿' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="publishTime" label="发布时间" width="170" />
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button text type="primary" size="small" @click="openEdit(row)">编辑</el-button>
          <el-button v-if="row.status !== 1" text type="success" size="small" @click="publish(row)">发布</el-button>
          <el-button text type="danger" size="small" @click="del(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        layout="total, prev, pager, next"
        background
        @current-change="load"
      />
    </div>

    <el-dialog v-model="visible" :title="form.id ? '编辑公告' : '发布公告'" width="560px">
      <el-form :model="form" label-width="70px">
        <el-form-item label="标题">
          <el-input v-model="form.title" />
        </el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="form.type">
            <el-radio :value="1">系统公告</el-radio>
            <el-radio :value="2">促销活动</el-radio>
            <el-radio :value="3">帮助中心</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="form.content" type="textarea" :rows="5" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { getNoticePage, saveNotice, publishNotice, deleteNotice } from '../../api'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const visible = ref(false)
const query = reactive({ pageNum: 1, pageSize: 10, keyword: '' })
const form = ref({})

function typeText(t) {
  return { 1: '系统公告', 2: '促销活动', 3: '帮助中心' }[t] || '公告'
}

function typeTag(t) {
  return { 1: 'primary', 2: 'warning', 3: 'success' }[t] || 'info'
}

async function load() {
  loading.value = true
  try {
    const res = await getNoticePage(query)
    list.value = res.data.records
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

function search() {
  query.pageNum = 1
  load()
}

function openEdit(row) {
  form.value = row ? { ...row } : { title: '', type: 1, content: '' }
  visible.value = true
}

async function save() {
  await saveNotice(form.value)
  ElMessage.success('保存成功')
  visible.value = false
  load()
}

async function publish(row) {
  await publishNotice(row.id)
  ElMessage.success('已发布')
  load()
}

async function del(row) {
  await ElMessageBox.confirm('确定删除公告「' + row.title + '」吗？', '提示', { type: 'warning' })
  await deleteNotice(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}

.spacer {
  flex: 1;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
