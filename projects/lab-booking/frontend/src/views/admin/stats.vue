<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <div class="page-title">数据统计</div>
        <div class="page-desc">从预约趋势、状态分布、设备使用与分类占比多维度了解实验室运行情况</div>
      </div>
      <div class="header-extra">
        <el-radio-group v-model="days" @change="handleRangeChange">
          <el-radio-button :value="7">近 7 天</el-radio-button>
          <el-radio-button :value="30">近 30 天</el-radio-button>
        </el-radio-group>
        <el-button :loading="loading" @click="loadAll">
          <el-icon><Refresh /></el-icon>刷新
        </el-button>
      </div>
    </div>

    <div class="summary-grid">
      <div v-for="item in summary" :key="item.label" class="summary-item">
        <div class="summary-icon" :style="{ background: item.soft, color: item.color }">
          <el-icon><component :is="item.icon" /></el-icon>
        </div>
        <div class="summary-main">
          <div class="summary-label">{{ item.label }}</div>
          <div class="summary-value">
            {{ item.value }}<small>{{ item.suffix }}</small>
          </div>
        </div>
      </div>
    </div>

    <div class="stats-grid">
      <PageCard :title="`预约趋势（近 ${days} 天）`">
        <template #extra>
          <span class="legend-tip"><i class="legend-dot"></i>预约数量</span>
        </template>
        <div class="chart-box">
          <div ref="trendRef" class="chart"></div>
          <div v-if="!hasTrend" class="chart-empty">暂无趋势数据</div>
        </div>
      </PageCard>

      <PageCard title="预约状态分布">
        <template #extra>
          <span class="text-muted">按状态统计</span>
        </template>
        <div class="chart-box">
          <div ref="pieRef" class="chart"></div>
          <div v-if="!hasPie" class="chart-empty">暂无状态数据</div>
        </div>
      </PageCard>

      <PageCard title="设备使用 Top8">
        <template #extra>
          <span class="text-muted">按预约次数</span>
        </template>
        <div class="chart-box">
          <div ref="barRef" class="chart"></div>
          <div v-if="!hasUsage" class="chart-empty">暂无设备使用数据</div>
        </div>
      </PageCard>

      <PageCard title="设备分类占比">
        <template #extra>
          <span class="text-muted">共 {{ categoryTotal }} 台</span>
        </template>
        <div class="chart-box">
          <div ref="categoryRef" class="chart"></div>
          <div v-if="!hasCategory" class="chart-empty">暂无分类数据</div>
        </div>
      </PageCard>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import PageCard from '@/components/PageCard.vue'
import { useChart, baseOption } from '@/utils/chart'
import {
  getOverview,
  getTrend,
  getDeviceUsage,
  getStatusDistribution,
  getCategoryStats
} from '@/api/stats'

const days = ref(7)
const loading = ref(false)
const overview = ref({})
const trend = ref([])
const usage = ref([])
const statusDist = ref([])
const categoryStats = ref([])

const trendRef = ref(null)
const pieRef = ref(null)
const barRef = ref(null)
const categoryRef = ref(null)

const trendChart = useChart(trendRef)
const pieChart = useChart(pieRef)
const barChart = useChart(barRef)
const categoryChart = useChart(categoryRef)

const hasTrend = computed(() => trend.value.length > 0)
const hasPie = computed(() => statusDist.value.length > 0)
const hasUsage = computed(() => usage.value.length > 0)
const hasCategory = computed(() => categoryStats.value.length > 0)
const categoryTotal = computed(() =>
  categoryStats.value.reduce((sum, item) => sum + Number(item.value || 0), 0)
)

const summary = computed(() => [
  {
    label: '设备总数',
    value: overview.value.deviceCount || 0,
    suffix: '台',
    icon: 'Monitor',
    color: '#2f6bff',
    soft: '#eaf1ff'
  },
  {
    label: '用户总数',
    value: overview.value.userCount || 0,
    suffix: '人',
    icon: 'User',
    color: '#36c5a5',
    soft: '#e6f9f4'
  },
  {
    label: '今日预约',
    value: overview.value.todayCount || 0,
    suffix: '条',
    icon: 'Calendar',
    color: '#f6b73c',
    soft: '#fff6e3'
  },
  {
    label: '待审批',
    value: overview.value.pendingCount || 0,
    suffix: '条',
    icon: 'Clock',
    color: '#ff7a7a',
    soft: '#fff0f0'
  }
])

function renderTrend() {
  trendChart.setOption({
    ...baseOption(),
    grid: { left: 8, right: 20, top: 28, bottom: 4, containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: trend.value.map((item) => item.date),
      axisLine: { lineStyle: { color: '#e6ecf5' } },
      axisTick: { show: false },
      axisLabel: { color: '#8a97a5', fontSize: 11, interval: days.value > 14 ? 2 : 0 }
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: '#eef2f8', type: 'dashed' } },
      axisLabel: { color: '#8a97a5', fontSize: 11 }
    },
    series: [
      {
        name: '预约量',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        data: trend.value.map((item) => item.count),
        lineStyle: { width: 3, color: '#2f6bff' },
        itemStyle: { color: '#2f6bff', borderWidth: 2, borderColor: '#fff' },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(47,107,255,0.28)' },
              { offset: 1, color: 'rgba(47,107,255,0.02)' }
            ]
          }
        }
      }
    ]
  })
}

function renderPie() {
  pieChart.setOption({
    ...baseOption(),
    color: ['#2f6bff', '#36c5a5', '#f6b73c', '#ff7a7a', '#8b6bff', '#4bb8f0', '#7a8ca8'],
    tooltip: { trigger: 'item', formatter: '{b}：{c} 条（{d}%）' },
    legend: {
      bottom: 0,
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      textStyle: { color: '#6b7c93', fontSize: 11 }
    },
    series: [
      {
        name: '预约状态',
        type: 'pie',
        radius: ['45%', '66%'],
        center: ['50%', '44%'],
        itemStyle: { borderColor: '#fff', borderWidth: 2, borderRadius: 6 },
        label: { show: false },
        emphasis: {
          scale: true,
          scaleSize: 6,
          label: { show: true, fontSize: 13, fontWeight: 'bold', color: '#1f2d3d', formatter: '{b}\n{d}%' }
        },
        data: statusDist.value
      }
    ]
  })
}

function renderBar() {
  const names = usage.value.map((item) => item.name)
  const values = usage.value.map((item) => item.count)
  barChart.setOption({
    ...baseOption(),
    grid: { left: 8, right: 30, top: 14, bottom: 6, containLabel: true },
    xAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: '#eef2f8', type: 'dashed' } },
      axisLabel: { color: '#8a97a5', fontSize: 11 }
    },
    yAxis: {
      type: 'category',
      data: names,
      inverse: true,
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: '#5c6b7a', fontSize: 11, width: 110, overflow: 'truncate' }
    },
    series: [
      {
        name: '使用次数',
        type: 'bar',
        barWidth: 14,
        itemStyle: {
          borderRadius: [0, 7, 7, 0],
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 1,
            y2: 0,
            colorStops: [
              { offset: 0, color: '#8fb4ff' },
              { offset: 1, color: '#2f6bff' }
            ]
          }
        },
        label: { show: true, position: 'right', color: '#5c6b7a', fontSize: 11 },
        data: values
      }
    ]
  })
}

function renderCategory() {
  categoryChart.setOption({
    ...baseOption(),
    color: ['#2f6bff', '#36c5a5', '#f6b73c', '#8b6bff', '#4bb8f0', '#ff9f7f', '#7a8ca8'],
    tooltip: { trigger: 'item', formatter: '{b}：{c} 台（{d}%）' },
    legend: {
      bottom: 0,
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      textStyle: { color: '#6b7c93', fontSize: 11 }
    },
    series: [
      {
        name: '分类占比',
        type: 'pie',
        radius: ['50%', '70%'],
        center: ['50%', '44%'],
        itemStyle: { borderColor: '#fff', borderWidth: 2, borderRadius: 6 },
        label: {
          show: true,
          formatter: '{d}%',
          fontSize: 11,
          color: '#5c6b7a'
        },
        labelLine: { length: 6, length2: 8, lineStyle: { color: '#dbe5f2' } },
        data: categoryStats.value
      }
    ]
  })
}

function renderAll() {
  renderTrend()
  renderPie()
  renderBar()
  renderCategory()
}

async function loadAll() {
  loading.value = true
  const results = await Promise.allSettled([
    getOverview(),
    getTrend(days.value),
    getDeviceUsage(8),
    getStatusDistribution(),
    getCategoryStats()
  ])
  const [overviewRes, trendRes, usageRes, statusRes, categoryRes] = results
  if (overviewRes.status === 'fulfilled') overview.value = overviewRes.value || {}
  if (trendRes.status === 'fulfilled') trend.value = trendRes.value || []
  if (usageRes.status === 'fulfilled') usage.value = usageRes.value || []
  if (statusRes.status === 'fulfilled') statusDist.value = statusRes.value || []
  if (categoryRes.status === 'fulfilled') categoryStats.value = categoryRes.value || []
  renderAll()
  loading.value = false
}

function handleRangeChange() {
  getTrend(days.value)
    .then((data) => {
      trend.value = data || []
      renderTrend()
    })
    .catch(() => {
      trend.value = []
      renderTrend()
    })
}

onMounted(loadAll)
</script>

<style scoped>
.header-extra {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.summary-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow-sm);
}

.summary-icon {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 19px;
  flex-shrink: 0;
}

.summary-label {
  font-size: 12px;
  color: var(--text-sub);
}

.summary-value {
  margin-top: 4px;
  font-size: 21px;
  font-weight: 700;
  color: #17253d;
  line-height: 1;
}

.summary-value small {
  margin-left: 4px;
  font-size: 11px;
  color: var(--text-muted);
  font-weight: 400;
}

.stats-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.chart-box {
  position: relative;
  height: 300px;
}

.chart {
  width: 100%;
  height: 100%;
}

.chart-empty {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  color: var(--text-muted);
  background: rgba(255, 255, 255, 0.86);
}

.legend-tip {
  display: inline-flex;
  align-items: center;
  font-size: 12px;
  color: var(--text-muted);
}

.legend-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #2f6bff;
  margin-right: 6px;
}

@media (max-width: 1200px) {
  .summary-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .stats-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 600px) {
  .summary-grid {
    grid-template-columns: 1fr;
  }
  .chart-box {
    height: 260px;
  }
}
</style>
