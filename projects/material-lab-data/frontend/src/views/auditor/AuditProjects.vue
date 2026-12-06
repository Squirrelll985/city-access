<template>
  <div class="audit-page">
    <div class="mp-page-head">
      <h1 class="page-title">待审核项目</h1>
      <p class="mp-page-desc">查看提交项、数据规模与异常情况，并完成通过或驳回。</p>
    </div>

    <el-card class="mp-card-border hover-lift" shadow="hover">
      <template #header>
        <div class="card-h">
          <span>待审队列</span>
          <el-tag type="warning" effect="light" size="small">待处理 {{ page.total }}</el-tag>
        </div>
      </template>
      <el-table :data="rows" v-loading="loading" stripe class="mp-table">
        <el-table-column prop="projectNo" label="编号" width="168" />
        <el-table-column prop="projectName" label="项目名称" min-width="200" show-overflow-tooltip />
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="submitTime" label="提交时间" width="170">
          <template #default="{ row }">{{ row.submitTime || '—' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button class="btn-float" link type="primary" @click="view(row)">详情</el-button>
            <el-button class="btn-float" link type="success" @click="audit(row, true)">通过</el-button>
            <el-button class="btn-float" link type="danger" @click="audit(row, false)">驳回</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-model:current-page="page.current"
        :page-size="page.size"
        :total="page.total"
        layout="total, prev, pager, next"
        class="pag"
        @current-change="load"
      />
    </el-card>

    <el-dialog v-model="dlg" title="项目审核详情" width="720px" destroy-on-close class="audit-dlg">
      <template v-if="fullDetail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="项目编号">{{ fullDetail.project?.projectNo }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="statusType(fullDetail.project?.status)" size="small">{{ statusText(fullDetail.project?.status) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="项目名称" :span="2">{{ fullDetail.project?.projectName }}</el-descriptions-item>
          <el-descriptions-item label="创建人">{{ fullDetail.creatorName }}</el-descriptions-item>
          <el-descriptions-item label="实验类型">{{ fullDetail.typeName }}</el-descriptions-item>
          <el-descriptions-item label="数据条数">
            <el-tag type="info" effect="plain">{{ fullDetail.dataCount }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="异常数据">
            <el-tag :type="fullDetail.abnormalCount > 0 ? 'danger' : 'success'" effect="plain">
              {{ fullDetail.abnormalCount }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="说明" :span="2">{{ fullDetail.project?.description || '—' }}</el-descriptions-item>
        </el-descriptions>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import http from '@/api/http'
import { ElMessage, ElMessageBox } from 'element-plus'

const loading = ref(false)
const rows = ref([])
const page = reactive({ current: 1, size: 10, total: 0 })
const dlg = ref(false)
const fullDetail = ref(null)

function statusText(s) {
  const m = { DRAFT: '草稿', PENDING_AUDIT: '待审核', APPROVED: '已通过', REJECTED: '已驳回', ARCHIVED: '已归档' }
  return m[s] || s || '—'
}

function statusType(s) {
  const m = { DRAFT: 'info', PENDING_AUDIT: 'warning', APPROVED: 'success', REJECTED: 'danger', ARCHIVED: '' }
  return m[s] || ''
}

async function load() {
  loading.value = true
  try {
    const data = await http.get('/audit/projects/pending', { params: { current: page.current, size: page.size } })
    rows.value = data.records
    page.total = data.total
  } finally {
    loading.value = false
  }
}

async function view(row) {
  fullDetail.value = await http.get('/audit/projects/' + row.id + '/full')
  dlg.value = true
}

async function audit(row, approve) {
  let value = ''
  try {
    const ret = await ElMessageBox.prompt(approve ? '审核意见（可空）' : '请填写驳回原因', '审核', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputPlaceholder: '审核意见'
    })
    value = ret.value || ''
  } catch {
    return
  }
  await http.post('/audit/projects/' + row.id, { approve, opinion: value || '' })
  ElMessage.success('已处理')
  load()
}

onMounted(load)
</script>

<style scoped>
.audit-page {
  padding-bottom: 8px;
}

.card-h {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-weight: 600;
}

.pag {
  margin-top: 16px;
  justify-content: flex-end;
}

.btn-float {
  transition: transform 0.15s ease;
}

.btn-float:hover {
  transform: translateY(-1px);
}

.mp-table {
  border-radius: var(--mp-radius-sm);
}

:deep(.audit-dlg .el-dialog__body) {
  padding-top: 8px;
}
</style>
