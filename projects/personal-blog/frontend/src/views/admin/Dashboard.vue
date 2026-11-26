<template>
  <div class="admin-page dashboard">
    <div class="page-head">
      <div>
        <h1>数据概览</h1>
        <p>欢迎回来，{{ userStore.displayName }}。这里汇总了博客的关键数据。</p>
      </div>
      <div class="page-head__actions">
        <el-button :loading="refreshing" @click="loadAll">
          <el-icon><Refresh /></el-icon>刷新数据
        </el-button>
      </div>
    </div>

    <section class="stat-grid">
      <div v-for="card in statCards" :key="card.key" class="stat-card">
        <div class="stat-card__top">
          <span
            class="stat-card__icon"
            :style="{ color: card.color, background: card.background }"
          >
            <el-icon><component :is="card.icon" /></el-icon>
          </span>
          <span class="stat-card__label">{{ card.label }}</span>
        </div>
        <strong class="stat-card__value">{{ formatNumber(card.value) }}</strong>
        <p class="stat-card__foot">{{ card.foot }}</p>
      </div>
    </section>

    <div class="dashboard-grid">
      <section class="panel chart-panel">
        <div class="panel-head">
          <div class="panel-head__text">
            <h2>访问趋势</h2>
            <p>最近 {{ days }} 天的访问量与独立访客数</p>
          </div>
          <el-radio-group v-model="days" size="small" @change="loadTrend">
            <el-radio-button :value="7">7 天</el-radio-button>
            <el-radio-button :value="14">14 天</el-radio-button>
            <el-radio-button :value="30">30 天</el-radio-button>
          </el-radio-group>
        </div>
        <div v-if="trendLoading" class="chart-skeleton">
          <div v-for="index in 7" :key="index" class="chart-skeleton__bar" :style="{ height: `${28 + (index % 4) * 16}%` }"></div>
        </div>
        <div v-else class="chart-wrap">
          <div ref="chartRef" class="chart"></div>
          <div v-if="!trendData.length" class="chart-empty">
            <el-icon><DataLine /></el-icon>
            <span>暂无访问趋势数据</span>
          </div>
        </div>
      </section>

      <section class="panel hot-panel">
        <div class="panel-head">
          <div class="panel-head__text">
            <h2>热门文章 Top10</h2>
            <p>按阅读量排序</p>
          </div>
          <router-link to="/admin/articles" class="panel-link">全部文章</router-link>
        </div>

        <div v-if="hotLoading" class="hot-skeleton">
          <div v-for="index in 6" :key="index" class="hot-skeleton__row">
            <span class="hot-skeleton__rank"></span>
            <span class="hot-skeleton__line"></span>
          </div>
        </div>

        <ol v-else-if="hotArticles.length" class="hot-list">
          <li v-for="(item, index) in hotArticles" :key="item.articleId" class="hot-item">
            <span class="hot-rank" :class="`is-${index + 1}`">{{ index + 1 }}</span>
            <router-link
              :to="`/article/${item.articleId}`"
              target="_blank"
              class="hot-title"
              :title="item.title"
            >
              {{ item.title }}
            </router-link>
            <span class="hot-views">
              <el-icon><View /></el-icon>{{ formatNumber(item.viewCount) }}
            </span>
          </li>
        </ol>

        <el-empty v-else description="暂无热门文章" :image-size="72" />
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts/core'
import { LineChart } from 'echarts/charts'
import {
  GridComponent,
  LegendComponent,
  TooltipComponent
} from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { getHotArticles, getOverview, getTrend } from '@/api/statistics'
import { useUserStore } from '@/stores/user'
import { formatNumber } from '@/utils/format'

echarts.use([
  LineChart,
  GridComponent,
  TooltipComponent,
  LegendComponent,
  CanvasRenderer
])

const userStore = useUserStore()

const overview = ref({})
const trendData = ref([])
const hotArticles = ref([])
const trendLoading = ref(true)
const hotLoading = ref(true)
const refreshing = ref(false)
const days = ref(7)
const chartRef = ref(null)

let chart = null

const statCards = computed(() => [
  {
    key: 'articles',
    label: '文章数',
    icon: 'Document',
    color: '#2f5597',
    background: '#eaf0f9',
    value: overview.value.articleCount ?? 0,
    foot: `其中已发布 ${overview.value.publishedCount ?? 0} 篇`
  },
  {
    key: 'comments',
    label: '评论数',
    icon: 'ChatDotRound',
    color: '#2f855a',
    background: '#eaf6ef',
    value: overview.value.commentCount ?? 0,
    foot: `待审核 ${overview.value.pendingCommentCount ?? 0} 条`
  },
  {
    key: 'views',
    label: '总访问量',
    icon: 'View',
    color: '#b7791f',
    background: '#fdf5e8',
    value: overview.value.totalViews ?? 0,
    foot: `今日 ${formatNumber(overview.value.todayViews ?? 0)} 次浏览`
  },
  {
    key: 'today',
    label: '今日访问',
    icon: 'TrendCharts',
    color: '#6b5bb5',
    background: '#f1eefb',
    value: overview.value.todayViews ?? 0,
    foot: `独立访客 ${formatNumber(overview.value.todayUv ?? 0)} 人`
  }
])

function normalizeTrend(data) {
  const list = Array.isArray(data) ? data : data?.records || []
  return list.map((item) => ({
    date:
      typeof item.date === 'string'
        ? item.date.slice(5)
        : item.date || '',
    fullDate: item.date,
    views: Number(item.views || 0),
    uv: Number(item.uv || 0)
  }))
}

async function loadOverview() {
  try {
    const data = await getOverview()
    overview.value = data || {}
  } catch (error) {
    overview.value = {}
  }
}

async function loadTrend() {
  const requestedDays = days.value
  trendLoading.value = true
  disposeChart()
  try {
    const data = await getTrend(requestedDays)
    if (requestedDays !== days.value) return
    trendData.value = normalizeTrend(data)
  } catch (error) {
    trendData.value = []
  } finally {
    trendLoading.value = false
    await nextTick()
    renderChart()
  }
}

async function loadHot() {
  hotLoading.value = true
  try {
    const data = await getHotArticles(10)
    hotArticles.value = Array.isArray(data) ? data : data?.records || []
  } catch (error) {
    hotArticles.value = []
  } finally {
    hotLoading.value = false
  }
}

function disposeChart() {
  if (chart) {
    chart.dispose()
    chart = null
  }
}

function renderChart() {
  if (!chartRef.value || !trendData.value.length) return
  if (!chart) {
    chart = echarts.init(chartRef.value)
  }
  const labels = trendData.value.map((item) => item.date)
  const views = trendData.value.map((item) => item.views)
  const uv = trendData.value.map((item) => item.uv)

  chart.setOption(
    {
      color: ['#2f5597', '#8aa9d3'],
      tooltip: {
        trigger: 'axis',
        backgroundColor: '#ffffff',
        borderColor: '#e6eaf1',
        borderWidth: 1,
        padding: [10, 14],
        textStyle: { color: '#1d2733', fontSize: 12 },
        extraCssText: 'box-shadow: 0 8px 24px rgba(24,39,75,.1); border-radius: 8px;',
        axisPointer: {
          type: 'line',
          lineStyle: { color: '#c9d6e8', type: 'dashed' }
        }
      },
      legend: {
        right: 6,
        top: 0,
        icon: 'roundRect',
        itemWidth: 10,
        itemHeight: 10,
        itemGap: 18,
        textStyle: { color: '#6b788b', fontSize: 11.5 }
      },
      grid: { left: 6, right: 14, top: 44, bottom: 4, containLabel: true },
      xAxis: {
        type: 'category',
        boundaryGap: false,
        data: labels,
        axisLine: { lineStyle: { color: '#e6eaf1' } },
        axisTick: { show: false },
        axisLabel: { color: '#8792a4', fontSize: 11, margin: 12 }
      },
      yAxis: {
        type: 'value',
        minInterval: 1,
        axisLine: { show: false },
        axisTick: { show: false },
        axisLabel: { color: '#8792a4', fontSize: 11 },
        splitLine: { lineStyle: { color: '#eff2f7', type: 'dashed' } }
      },
      series: [
        {
          name: '访问量',
          type: 'line',
          smooth: true,
          symbol: 'circle',
          symbolSize: 6,
          showSymbol: false,
          data: views,
          lineStyle: { width: 2.5 },
          itemStyle: { borderWidth: 2, borderColor: '#fff' },
          emphasis: { focus: 'series', scale: 1.4 },
          areaStyle: {
            color: {
              type: 'linear',
              x: 0,
              y: 0,
              x2: 0,
              y2: 1,
              colorStops: [
                { offset: 0, color: 'rgba(47, 85, 151, 0.22)' },
                { offset: 1, color: 'rgba(47, 85, 151, 0.01)' }
              ]
            }
          }
        },
        {
          name: '访客数',
          type: 'line',
          smooth: true,
          symbol: 'circle',
          symbolSize: 6,
          showSymbol: false,
          data: uv,
          lineStyle: { width: 2.2 },
          itemStyle: { borderWidth: 2, borderColor: '#fff' },
          emphasis: { focus: 'series', scale: 1.4 },
          areaStyle: {
            color: {
              type: 'linear',
              x: 0,
              y: 0,
              x2: 0,
              y2: 1,
              colorStops: [
                { offset: 0, color: 'rgba(138, 169, 211, 0.16)' },
                { offset: 1, color: 'rgba(138, 169, 211, 0.01)' }
              ]
            }
          }
        }
      ],
      animationDuration: 700
    },
    true
  )
}

function handleResize() {
  chart?.resize()
}

async function loadAll() {
  refreshing.value = true
  await Promise.all([loadOverview(), loadTrend(), loadHot()])
  refreshing.value = false
}

onMounted(async () => {
  window.addEventListener('resize', handleResize)
  await loadAll()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  disposeChart()
})
</script>

<style scoped>
.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.stat-card {
  position: relative;
  overflow: hidden;
  padding: 19px 20px 17px;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow-xs);
  transition: all 0.22s ease;
}

.stat-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 2px;
  background: linear-gradient(90deg, var(--brand), #8aa9d3);
  opacity: 0;
  transition: opacity 0.22s ease;
}

.stat-card:hover {
  border-color: #d5e0ee;
  box-shadow: 0 10px 26px rgba(24, 39, 75, 0.07);
  transform: translateY(-2px);
}

.stat-card:hover::before {
  opacity: 1;
}

.stat-card__top {
  display: flex;
  align-items: center;
  gap: 9px;
}

.stat-card__icon {
  display: grid;
  width: 32px;
  height: 32px;
  place-items: center;
  border-radius: 8px;
  font-size: 16px;
}

.stat-card__label {
  font-size: 12.5px;
  color: var(--text-3);
}

.stat-card__value {
  display: block;
  margin-top: 13px;
  font-size: 27px;
  font-weight: 700;
  line-height: 1.15;
  letter-spacing: -0.5px;
  color: #16233b;
  font-variant-numeric: tabular-nums;
}

.stat-card__foot {
  margin-top: 5px;
  font-size: 11.5px;
  color: var(--text-3);
}

/* ---------- 面板 ---------- */
.dashboard-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.68fr) minmax(0, 1fr);
  gap: 16px;
  align-items: stretch;
}

.chart-panel,
.hot-panel {
  display: flex;
  flex-direction: column;
  padding: 0;
  overflow: hidden;
}

.panel-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 16px 20px 12px;
}

.panel-head__text h2 {
  font-size: 15.5px;
  font-weight: 700;
}

.panel-head__text p {
  margin-top: 2px;
  font-size: 11.5px;
  color: var(--text-3);
}

.panel-link {
  font-size: 12px;
  color: var(--text-3);
}

.panel-link:hover {
  color: var(--brand);
}

.chart-wrap {
  position: relative;
  flex: 1;
  min-height: 320px;
  padding: 0 10px 10px;
}

.chart {
  width: 100%;
  height: 320px;
}

.chart-empty {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  font-size: 12.5px;
  color: var(--text-3);
  background: #fff;
}

.chart-empty .el-icon {
  font-size: 30px;
  color: #c9d5e6;
}

.chart-skeleton {
  display: flex;
  flex: 1;
  align-items: flex-end;
  gap: 14px;
  min-height: 320px;
  padding: 28px 26px 34px;
  border-bottom: 1px solid #f4f6fa;
}

.chart-skeleton__bar {
  flex: 1;
  border-radius: 6px 6px 0 0;
  background: #eef2f7;
  animation: pulse 1.4s infinite;
}

/* ---------- 热门文章 ---------- */
.hot-list {
  flex: 1;
  max-height: 362px;
  padding: 0 10px 12px;
  overflow-y: auto;
}

.hot-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 10px;
  border-radius: 7px;
  transition: background 0.16s ease;
}

.hot-item:hover {
  background: #f8fafd;
}

.hot-item + .hot-item {
  border-top: 1px dashed #f1f4f9;
}

.hot-rank {
  display: grid;
  flex: none;
  width: 21px;
  height: 21px;
  place-items: center;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 700;
  color: #93a1b5;
  background: #f2f5f9;
  font-variant-numeric: tabular-nums;
}

.hot-rank.is-1 {
  color: #fff;
  background: #2f5597;
}

.hot-rank.is-2 {
  color: #fff;
  background: #6285b7;
}

.hot-rank.is-3 {
  color: #fff;
  background: #92aacb;
}

.hot-title {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  font-size: 12.5px;
  color: #3b485c;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.hot-title:hover {
  color: var(--brand);
}

.hot-views {
  display: inline-flex;
  flex: none;
  align-items: center;
  gap: 3px;
  font-size: 11px;
  color: var(--text-3);
  font-variant-numeric: tabular-nums;
}

.hot-skeleton {
  padding: 6px 20px 20px;
}

.hot-skeleton__row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 0;
}

.hot-skeleton__rank,
.hot-skeleton__line {
  border-radius: 5px;
  background: #eef2f7;
  animation: pulse 1.4s infinite;
}

.hot-skeleton__rank {
  width: 21px;
  height: 21px;
}

.hot-skeleton__line {
  flex: 1;
  height: 11px;
}

@keyframes pulse {
  0%,
  100% {
    opacity: 0.65;
  }
  50% {
    opacity: 1;
  }
}

@media (max-width: 1280px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 1100px) {
  .dashboard-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .hot-list {
    max-height: none;
  }
}

@media (max-width: 600px) {
  .stat-grid {
    grid-template-columns: minmax(0, 1fr);
    gap: 12px;
  }

  .stat-card__value {
    font-size: 24px;
  }

  .chart,
  .chart-wrap {
    height: 270px;
    min-height: 270px;
  }
}
</style>
