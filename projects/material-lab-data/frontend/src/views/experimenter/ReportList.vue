<template>
  <el-card>
    <template #header>
      实验报告
      <el-button style="float:right" type="primary" @click="genDlg=true">生成报告</el-button>
    </template>
    <el-table :data="rows" border v-loading="loading">
      <el-table-column prop="reportNo" label="报告编号" width="160" />
      <el-table-column prop="title" label="标题" />
      <el-table-column prop="status" label="状态" width="120" />
      <el-table-column label="操作" width="200">
        <template #default="{ row }">
          <el-button link type="primary" @click="$router.push('/reports/' + row.id)">编辑/预览</el-button>
          <el-button link v-if="row.status==='DRAFT'||row.status==='REJECTED'" @click="submit(row)">提交审核</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="page.current" :total="page.total" layout="total, prev, pager, next" @current-change="load" />

    <el-dialog v-model="genDlg" title="选择项目生成报告初稿" width="400px">
      <el-select v-model="genProjectId" placeholder="项目" style="width:100%">
        <el-option v-for="p in projects" :key="p.id" :label="p.projectName" :value="p.id" />
      </el-select>
      <template #footer>
        <el-button @click="genDlg=false">取消</el-button>
        <el-button type="primary" @click="generate">生成</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import http from '@/api/http'
import { ElMessage, ElMessageBox } from 'element-plus'

const router = useRouter()
const loading = ref(false)
const rows = ref([])
const page = reactive({ current: 1, size: 10, total: 0 })
const genDlg = ref(false)
const genProjectId = ref(null)
const projects = ref([])

async function load() {
  loading.value = true
  try {
    const data = await http.get('/reports', { params: { current: page.current, size: page.size } })
    rows.value = data.records
    page.total = data.total
  } finally {
    loading.value = false
  }
}

async function loadProjects() {
  const data = await http.get('/projects', { params: { current: 1, size: 100 } })
  projects.value = data.records
}

async function generate() {
  if (!genProjectId.value) return
  const r = await http.post('/reports/generate', {}, { params: { projectId: genProjectId.value } })
  ElMessage.success('已生成')
  genDlg.value = false
  router.push('/reports/' + r.id)
}

async function submit(row) {
  await ElMessageBox.confirm('提交报告审核？')
  await http.post('/reports/' + row.id + '/submit')
  ElMessage.success('已提交')
  load()
}

onMounted(() => { load(); loadProjects() })
</script>
