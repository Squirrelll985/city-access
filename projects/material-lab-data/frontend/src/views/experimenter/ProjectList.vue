<template>
  <el-card>
    <div class="toolbar">
      <el-input v-model="q.projectName" placeholder="项目名称" clearable style="width:200px;margin-right:8px" />
      <el-select v-model="q.status" placeholder="状态" clearable style="width:140px;margin-right:8px">
        <el-option label="草稿" value="DRAFT" />
        <el-option label="待审核" value="PENDING_AUDIT" />
        <el-option label="通过" value="APPROVED" />
        <el-option label="驳回" value="REJECTED" />
        <el-option label="已归档" value="ARCHIVED" />
      </el-select>
      <el-button type="primary" @click="load">查询</el-button>
      <el-button type="success" @click="$router.push('/projects/edit')">新建项目</el-button>
    </div>
    <el-table :data="rows" v-loading="loading" border style="margin-top:16px">
      <el-table-column prop="projectNo" label="项目编号" width="160" />
      <el-table-column prop="projectName" label="名称" />
      <el-table-column prop="status" label="状态" width="110" />
      <el-table-column label="操作" width="320" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="$router.push('/projects/edit?id=' + row.id)">编辑</el-button>
          <el-button link @click="$router.push('/projects/' + row.id + '/data')">数据</el-button>
          <el-button link @click="$router.push('/projects/' + row.id + '/analysis')">分析</el-button>
          <el-button link v-if="row.status==='DRAFT'||row.status==='REJECTED'" @click="submit(row)">提交审核</el-button>
          <el-button link v-if="row.status==='APPROVED'" @click="archive(row)">归档</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination
      v-model:current-page="page.current"
      v-model:page-size="page.size"
      :total="page.total"
      layout="total, prev, pager, next"
      @current-change="load"
    />
  </el-card>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import http from '@/api/http'
import { ElMessage, ElMessageBox } from 'element-plus'

const loading = ref(false)
const rows = ref([])
const q = reactive({ projectName: '', status: '' })
const page = reactive({ current: 1, size: 10, total: 0 })

async function load() {
  loading.value = true
  try {
    const data = await http.get('/projects', {
      params: { current: page.current, size: page.size, projectName: q.projectName || undefined, status: q.status || undefined }
    })
    rows.value = data.records
    page.total = data.total
  } finally {
    loading.value = false
  }
}

async function submit(row) {
  await ElMessageBox.confirm('确定提交项目审核？')
  await http.post('/projects/' + row.id + '/submit')
  ElMessage.success('已提交')
  load()
}

async function archive(row) {
  await ElMessageBox.confirm('归档后不可再编辑，确定？')
  await http.post('/projects/' + row.id + '/archive')
  ElMessage.success('已归档')
  load()
}

onMounted(load)
</script>

<style scoped>
.toolbar { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; }
</style>
