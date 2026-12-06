<template>
  <div class="audit-page">
    <div class="mp-page-head">
      <h1 class="page-title">待审核报告</h1>
      <p class="mp-page-desc">浏览报告正文并完成审核；支持富文本展示的结论与附件说明。</p>
    </div>

    <el-card class="mp-card-border hover-lift" shadow="hover">
      <template #header>
        <div class="card-h">
          <span>待审报告</span>
          <el-tag type="warning" effect="light" size="small">待处理 {{ page.total }}</el-tag>
        </div>
      </template>
      <el-table :data="rows" v-loading="loading" stripe class="mp-table">
        <el-table-column prop="reportNo" label="编号" width="168" />
        <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="reportStatusType(row.status)" size="small">{{ reportStatusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="submitTime" label="提交时间" width="170">
          <template #default="{ row }">{{ row.submitTime || '—' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button class="btn-float" link type="primary" @click="view(row)">查看</el-button>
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

    <el-dialog v-model="dlg" title="报告内容" width="820px" destroy-on-close class="report-dlg">
      <div v-if="cur" class="report-meta">
        <el-tag size="small">{{ cur.reportNo }}</el-tag>
        <span class="meta-title">{{ cur.title }}</span>
      </div>
      <div class="html-body" v-html="cur?.content"></div>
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
const cur = ref(null)

function reportStatusText(s) {
  const m = { DRAFT: '草稿', PENDING_AUDIT: '待审核', APPROVED: '已通过', REJECTED: '已驳回' }
  return m[s] || s || '—'
}

function reportStatusType(s) {
  const m = { DRAFT: 'info', PENDING_AUDIT: 'warning', APPROVED: 'success', REJECTED: 'danger' }
  return m[s] || ''
}

async function load() {
  loading.value = true
  try {
    const data = await http.get('/audit/reports/pending', { params: { current: page.current, size: page.size } })
    rows.value = data.records
    page.total = data.total
  } finally {
    loading.value = false
  }
}

async function view(row) {
  cur.value = await http.get('/audit/reports/detail/' + row.id)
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
  await http.post('/audit/reports/' + row.id, { approve, opinion: value || '' })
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

.report-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid rgba(15, 23, 42, 0.08);
}

.meta-title {
  font-weight: 600;
  color: #0f172a;
}

.html-body {
  max-height: 520px;
  overflow: auto;
  padding: 16px 20px;
  border-radius: var(--mp-radius-sm);
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.95), #f8fafc);
  border: 1px solid rgba(15, 23, 42, 0.06);
  line-height: 1.65;
  font-size: 14px;
  color: #334155;
}

.html-body :deep(h2) {
  margin-top: 0;
  color: #0f172a;
  font-size: 1.15rem;
}

.html-body :deep(p) {
  margin: 0.65em 0;
}
</style>
