<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">问答记录</h1>
        <p class="page-desc">查看用户提问、AI 回答、引用数量与反馈结果，用于发现知识库盲区与 badcase。</p>
      </div>
      <el-button @click="load"><el-icon><Refresh /></el-icon>刷新</el-button>
    </div>

    <section class="panel">
      <div class="filter-bar">
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="至"
          start-placeholder="开始日期" end-placeholder="结束日期" style="width: 260px" />
        <el-input v-model="keyword" placeholder="搜索问题或回答" clearable style="width: 230px" @keyup.enter="search">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button type="primary" plain @click="search">查询</el-button>
        <el-button text @click="reset">重置</el-button>
        <span class="filter-summary">共 {{ total }} 条</span>
      </div>

      <div class="table-wrap">
        <el-table :data="records" v-loading="loading" row-key="messageId">
          <el-table-column label="提问" min-width="290">
            <template #default="{ row }">
              <div class="q-title two-line">{{ row.question || '（未找到对应问题）' }}</div>
              <div class="q-user">{{ row.nickname || '用户' }} · {{ formatTime(row.createdAt) }}</div>
            </template>
          </el-table-column>
          <el-table-column label="AI 回答摘要" min-width="330">
            <template #default="{ row }">
              <div class="answer two-line">{{ row.answer }}</div>
            </template>
          </el-table-column>
          <el-table-column label="引用" width="78" align="center">
            <template #default="{ row }"><span class="source-count">{{ row.sourcesCount }}</span></template>
          </el-table-column>
          <el-table-column label="反馈" width="84" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.rating === 'UP'" type="success" effect="light" size="small">点赞</el-tag>
              <el-tag v-else-if="row.rating === 'DOWN'" type="danger" effect="light" size="small">点踩</el-tag>
              <span v-else class="muted">-</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="86" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div v-if="!records.length" class="empty-hint">暂无符合条件的问答记录。</div>
      </div>
      <div class="pager">
        <el-pagination v-model:current-page="page" v-model:page-size="size" :total="total"
          :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background
          @current-change="load" @size-change="onSizeChange" />
      </div>
    </section>

    <el-drawer v-model="drawer" title="问答详情" size="560px">
      <template v-if="current">
        <div class="detail-meta">
          <span>{{ current.nickname }}</span>
          <span>{{ formatTime(current.createdAt) }}</span>
          <span>引用 {{ current.sourcesCount }} 条</span>
        </div>
        <div class="qa-block">
          <div class="block-label"><span class="mark user">问</span>用户问题</div>
          <p class="question">{{ current.question || '（未找到对应问题）' }}</p>
        </div>
        <div class="qa-block">
          <div class="block-label"><span class="mark ai">答</span>AI 回答</div>
          <p class="answer-full">{{ current.answer }}</p>
        </div>
        <div class="feedback-line">
          <span>用户反馈</span>
          <el-tag v-if="current.rating === 'UP'" type="success" effect="light" size="small">点赞</el-tag>
          <el-tag v-else-if="current.rating === 'DOWN'" type="danger" effect="light" size="small">点踩</el-tag>
          <span v-else class="muted">暂无反馈</span>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { opApi } from '../api'

const records = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const dateRange = ref([])
const keyword = ref('')
const loading = ref(false)
const drawer = ref(false)
const current = ref(null)

async function load() {
  loading.value = true
  try {
    const data = await opApi.qaPage({
      page: page.value,
      size: size.value,
      start: dateRange.value?.[0] || undefined,
      end: dateRange.value?.[1] || undefined,
      keyword: keyword.value.trim() || undefined
    })
    records.value = data.records
    total.value = data.total
  } catch (error) {
    ElMessage.error(error.message || '问答记录加载失败')
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function reset() {
  dateRange.value = []
  keyword.value = ''
  page.value = 1
  load()
}

function onSizeChange() {
  page.value = 1
  load()
}

function openDetail(row) {
  current.value = row
  drawer.value = true
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

onMounted(load)
</script>

<style scoped>
.filter-summary {
  margin-left: auto;
  color: #85968e;
  font-size: 12px;
}

.q-title {
  font-size: 13px;
  font-weight: 500;
  line-height: 1.55;
}

.q-user {
  margin-top: 4px;
  color: #95a39c;
  font-size: 10px;
}

.answer {
  color: #65776f;
  font-size: 12px;
  line-height: 1.6;
}

.source-count {
  display: inline-grid;
  min-width: 25px;
  height: 23px;
  color: #2b7a67;
  font-family: "Times New Roman", serif;
  font-size: 13px;
  background: #edf7f2;
  border-radius: 6px;
  place-items: center;
}

.detail-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 20px;
}

.detail-meta span {
  padding: 5px 9px;
  color: #6e8178;
  font-size: 10px;
  background: #f4f8f6;
  border-radius: 5px;
}

.qa-block {
  margin-bottom: 22px;
}

.block-label {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-bottom: 9px;
  color: #7a8c83;
  font-size: 11px;
}

.mark {
  display: grid;
  width: 22px;
  height: 22px;
  color: #fff;
  font-size: 10px;
  border-radius: 6px;
  place-items: center;
}

.mark.user {
  background: #6f8279;
}

.mark.ai {
  background: #2b7a67;
}

.question {
  margin: 0;
  padding: 14px;
  color: #30423a;
  font-size: 13px;
  line-height: 1.8;
  background: #f5f8f6;
  border-radius: 8px;
}

.answer-full {
  margin: 0;
  padding: 16px;
  color: #3d5148;
  font-size: 13px;
  line-height: 1.95;
  white-space: pre-wrap;
  background: #fbfdfc;
  border: 1px solid #e8f0ec;
  border-radius: 8px;
}

.feedback-line {
  display: flex;
  align-items: center;
  gap: 10px;
  padding-top: 16px;
  color: #7c8e85;
  font-size: 11px;
  border-top: 1px solid #eef3f0;
}

@media (max-width: 1000px) {
  .filter-summary {
    display: none;
  }
}
</style>
