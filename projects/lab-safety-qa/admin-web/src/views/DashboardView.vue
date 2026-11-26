<template>
  <div class="page" v-loading="loading">
    <div class="page-head">
      <div>
        <h1 class="page-title">工作台</h1>
        <p class="page-desc">掌握知识库运行状态、文档同步进度与近期问答情况。</p>
      </div>
      <div class="head-actions">
        <el-button @click="load">
          <el-icon><Refresh /></el-icon>刷新数据
        </el-button>
        <el-button type="primary" @click="rebuild">
          <el-icon><MagicStick /></el-icon>重建向量索引
        </el-button>
      </div>
    </div>

    <div class="stat-grid">
      <div v-for="item in stats" :key="item.key" class="stat-card panel">
        <div class="stat-icon" :class="item.tone">
          <el-icon :size="20"><component :is="item.icon" /></el-icon>
        </div>
        <div class="stat-copy">
          <span>{{ item.label }}</span>
          <strong>{{ item.value }}</strong>
          <small>{{ item.hint }}</small>
        </div>
      </div>
    </div>

    <div class="chart-grid">
      <div class="panel chart-card">
        <div class="panel-head">
          <div>
            <h3 class="panel-title">近 7 天问答量</h3>
            <span class="panel-sub">按 AI 回答消息统计</span>
          </div>
          <div class="chart-total"><b>{{ dashboard.todayQa }}</b><span>今日问答</span></div>
        </div>
        <div ref="trendRef" class="chart"></div>
      </div>

      <div class="panel chart-card">
        <div class="panel-head">
          <div>
            <h3 class="panel-title">分类文档分布</h3>
            <span class="panel-sub">仅统计已上架文档</span>
          </div>
          <span class="vector-pill"><i></i>索引 {{ dashboard.vectorCount }} 条</span>
        </div>
        <div ref="categoryRef" class="chart"></div>
      </div>
    </div>

    <div class="bottom-grid">
      <div class="panel recent">
        <div class="panel-head">
          <div>
            <h3 class="panel-title">最近提问</h3>
            <span class="panel-sub">来自移动端用户的最新问题</span>
          </div>
          <router-link to="/qa" class="more-link">查看全部<el-icon><Right /></el-icon></router-link>
        </div>
        <div v-if="dashboard.recentQuestions?.length" class="question-list">
          <div v-for="(item, index) in dashboard.recentQuestions" :key="index" class="question-row">
            <div class="q-avatar">{{ (item.nickname || '访').slice(0, 1) }}</div>
            <div class="q-main">
              <div class="q-text">{{ item.question }}</div>
              <div class="q-meta">{{ item.nickname || '用户' }} · {{ formatTime(item.createdAt) }}</div>
            </div>
            <span class="q-badge">AI 问答</span>
          </div>
        </div>
        <div v-else class="empty-hint">暂无问答记录。可登录移动端提出第一个问题。</div>
      </div>

      <div class="panel health">
        <div class="panel-head">
          <h3 class="panel-title">系统健康度</h3>
          <span class="health-state">运行正常</span>
        </div>
        <div class="health-body">
          <div class="health-row">
            <span>文档上架率</span>
            <b>{{ onlineRate }}%</b>
          </div>
          <el-progress :percentage="onlineRate" :stroke-width="7" :show-text="false" color="#2f8b72" />
          <div class="health-row">
            <span>同步成功</span>
            <b>{{ dashboard.docTotal - dashboard.pendingSync - dashboard.failedSync }} 篇</b>
          </div>
          <div class="health-row">
            <span>待同步 / 失败</span>
            <b class="warn">{{ dashboard.pendingSync }} / {{ dashboard.failedSync }}</b>
          </div>
          <div class="health-row">
            <span>注册用户</span>
            <b>{{ dashboard.userTotal }} 人</b>
          </div>
          <div class="health-note">
            <el-icon><InfoFilled /></el-icon>
            <span>向量存储于本地 Lucene HNSW 索引，MySQL 不保存向量字段。</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import * as echarts from 'echarts'
import { ElMessage, ElMessageBox } from 'element-plus'
import { dashboardApi, opApi } from '../api'

const loading = ref(false)
const trendRef = ref()
const categoryRef = ref()
const dashboard = reactive({
  docTotal: 0,
  docOnline: 0,
  todayNew: 0,
  todayQa: 0,
  pendingSync: 0,
  failedSync: 0,
  userTotal: 0,
  qaTotal: 0,
  vectorCount: 0,
  trend: [],
  categoryStats: [],
  recentQuestions: []
})
let trendChart = null
let categoryChart = null

const stats = computed(() => [
  { key: 'doc', label: '文档总数', value: dashboard.docTotal, hint: `已上架 ${dashboard.docOnline} 篇`, icon: 'Document', tone: 'green' },
  { key: 'new', label: '今日新增', value: dashboard.todayNew, hint: '今日入库文档', icon: 'DocumentAdd', tone: 'blue' },
  { key: 'qa', label: '今日问答', value: dashboard.todayQa, hint: `累计 ${dashboard.qaTotal} 次`, icon: 'ChatDotRound', tone: 'amber' },
  { key: 'sync', label: '待同步 / 失败', value: `${dashboard.pendingSync} / ${dashboard.failedSync}`, hint: 'RAG 索引状态', icon: 'Refresh', tone: 'rose' }
])

const onlineRate = computed(() => {
  if (!dashboard.docTotal) return 0
  return Math.round((dashboard.docOnline / dashboard.docTotal) * 100)
})

async function load() {
  loading.value = true
  try {
    const data = await dashboardApi.get()
    Object.assign(dashboard, data)
    await nextTick()
    renderCharts()
  } catch (error) {
    ElMessage.error(error.message || '工作台数据加载失败')
  } finally {
    loading.value = false
  }
}

function renderCharts() {
  if (trendRef.value) {
    if (!trendChart) trendChart = echarts.init(trendRef.value)
    trendChart.setOption({
      grid: { left: 38, right: 18, top: 34, bottom: 28 },
      tooltip: { trigger: 'axis' },
      xAxis: {
        type: 'category',
        boundaryGap: false,
        data: dashboard.trend.map((item) => item.date),
        axisLine: { lineStyle: { color: '#dce7e1' } },
        axisTick: { show: false },
        axisLabel: { color: '#7b8c84', fontSize: 11 }
      },
      yAxis: {
        type: 'value',
        minInterval: 1,
        splitLine: { lineStyle: { color: '#edf3ef' } },
        axisLabel: { color: '#90a098', fontSize: 11 }
      },
      series: [{
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 7,
        data: dashboard.trend.map((item) => item.count),
        lineStyle: { width: 3, color: '#2b8069' },
        itemStyle: { color: '#2b8069', borderColor: '#fff', borderWidth: 2 },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(43,128,105,.24)' },
            { offset: 1, color: 'rgba(43,128,105,.01)' }
          ])
        }
      }]
    })
  }
  if (categoryRef.value) {
    if (!categoryChart) categoryChart = echarts.init(categoryRef.value)
    categoryChart.setOption({
      grid: { left: 42, right: 20, top: 30, bottom: 24 },
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      xAxis: {
        type: 'category',
        data: dashboard.categoryStats.map((item) => item.name),
        axisTick: { show: false },
        axisLine: { lineStyle: { color: '#dce7e1' } },
        axisLabel: { color: '#7b8c84', fontSize: 10, interval: 0, width: 72, overflow: 'truncate' }
      },
      yAxis: {
        type: 'value',
        minInterval: 1,
        splitLine: { lineStyle: { color: '#edf3ef' } },
        axisLabel: { color: '#90a098', fontSize: 11 }
      },
      series: [{
        type: 'bar',
        data: dashboard.categoryStats.map((item) => item.count),
        barWidth: 20,
        itemStyle: {
          borderRadius: [5, 5, 0, 0],
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#5aa98f' },
            { offset: 1, color: '#bfe1d4' }
          ])
        }
      }]
    })
  }
}

async function rebuild() {
  try {
    await ElMessageBox.confirm('重建会清空本地向量索引并重新切片、向量化全部文档，期间问答检索可能暂时不可用。是否继续？',
      '重建向量索引', { confirmButtonText: '开始重建', cancelButtonText: '取消', type: 'warning' })
    await opApi.rebuildRag()
    ElMessage.success('重建任务已提交，请稍后刷新查看向量数量')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.message || '提交失败')
    }
  }
}

function formatTime(value) {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 16)
}

function resize() {
  trendChart?.resize()
  categoryChart?.resize()
}

onMounted(() => {
  load()
  window.addEventListener('resize', resize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resize)
  trendChart?.dispose()
  categoryChart?.dispose()
})
</script>

<style scoped>
.head-actions {
  display: flex;
  gap: 10px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.stat-card {
  display: flex;
  gap: 15px;
  align-items: center;
  padding: 19px;
}

.stat-icon {
  display: grid;
  width: 46px;
  height: 46px;
  border-radius: 12px;
  place-items: center;
}

.stat-icon.green {
  color: #23725e;
  background: #e6f3ed;
}

.stat-icon.blue {
  color: #346c8b;
  background: #eaf2f7;
}

.stat-icon.amber {
  color: #9b6b25;
  background: #f9f1e2;
}

.stat-icon.rose {
  color: #a05252;
  background: #f8ebeb;
}

.stat-copy {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.stat-copy span {
  color: #788a82;
  font-size: 12px;
}

.stat-copy strong {
  margin-top: 4px;
  font-family: "Times New Roman", "PingFang SC", serif;
  font-size: 27px;
  font-weight: 600;
  line-height: 1.2;
}

.stat-copy small {
  margin-top: 4px;
  color: #98a69f;
  font-size: 10px;
}

.chart-grid {
  display: grid;
  grid-template-columns: 1.35fr 1fr;
  gap: 16px;
  margin-top: 16px;
}

.chart-card {
  padding-bottom: 8px;
}

.chart {
  height: 278px;
}

.chart-total {
  display: flex;
  align-items: baseline;
  gap: 5px;
}

.chart-total b {
  color: #1f6f5f;
  font-family: "Times New Roman", serif;
  font-size: 24px;
}

.chart-total span {
  color: #93a29b;
  font-size: 10px;
}

.vector-pill {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #5b776d;
  font-size: 11px;
}

.vector-pill i {
  width: 6px;
  height: 6px;
  background: #44a17e;
  border-radius: 50%;
}

.bottom-grid {
  display: grid;
  grid-template-columns: 1.6fr 1fr;
  gap: 16px;
  margin-top: 16px;
}

.more-link {
  display: flex;
  align-items: center;
  gap: 2px;
  color: #2b7a67;
  font-size: 12px;
}

.question-list {
  padding: 6px 20px 12px;
}

.question-row {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 12px 0;
  border-bottom: 1px solid #f0f4f2;
}

.question-row:last-child {
  border-bottom: none;
}

.q-avatar {
  display: grid;
  flex: 0 0 32px;
  width: 32px;
  height: 32px;
  color: #2c6f5e;
  font-size: 12px;
  background: #e8f4ee;
  border-radius: 9px;
  place-items: center;
}

.q-main {
  min-width: 0;
  flex: 1;
}

.q-text {
  overflow: hidden;
  font-size: 13px;
  line-height: 1.5;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.q-meta {
  margin-top: 3px;
  color: #9aa7a1;
  font-size: 10px;
}

.q-badge {
  padding: 3px 7px;
  color: #6f8179;
  font-size: 9px;
  background: #f2f6f4;
  border-radius: 4px;
}

.health-state {
  padding: 3px 8px;
  color: #23725e;
  font-size: 10px;
  background: #e8f5ef;
  border-radius: 10px;
}

.health-body {
  padding: 20px;
}

.health-row {
  display: flex;
  justify-content: space-between;
  margin: 15px 0 7px;
  color: #6f8179;
  font-size: 12px;
}

.health-row:first-child {
  margin-top: 0;
}

.health-row b {
  color: #2d3e37;
  font-family: "Times New Roman", serif;
  font-size: 15px;
  font-weight: 600;
}

.health-row b.warn {
  color: #a06b36;
}

.health-note {
  display: flex;
  gap: 7px;
  align-items: flex-start;
  margin-top: 18px;
  padding: 11px;
  color: #778a81;
  font-size: 10px;
  line-height: 1.65;
  background: #f6f9f7;
  border-radius: 7px;
}

.health-note .el-icon {
  flex: 0 0 auto;
  margin-top: 2px;
  color: #4d8f7b;
}

@media (max-width: 1280px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 900px) {
  .chart-grid,
  .bottom-grid {
    grid-template-columns: 1fr;
  }
}
</style>
