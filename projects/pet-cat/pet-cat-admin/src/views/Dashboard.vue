<template>
  <div class="dashboard">
    <div class="page-head head-row">
      <div>
        <h2>数据看板</h2>
        <p>今日概览与近七日的运营走势</p>
      </div>
      <span class="head-date">{{ today }}</span>
    </div>

    <div class="stats">
      <div v-for="card in statCards" :key="card.label" class="stat-card">
        <div class="label">{{ card.label }}</div>
        <div class="value">{{ card.value }}</div>
        <div class="sub">{{ card.sub }}</div>
        <div class="icon" :style="{ background: card.bg, color: card.color }">
          <el-icon><component :is="card.icon" /></el-icon>
        </div>
      </div>
    </div>

    <div class="grid-2">
      <div class="panel">
        <div class="panel-head">
          <h3>近七日订单趋势</h3>
          <span class="hint">订单笔数 · 成交金额（元）</span>
        </div>
        <div class="panel-body chart-body">
          <div ref="orderChartRef" class="chart"></div>
        </div>
      </div>

      <div class="panel">
        <div class="panel-head">
          <h3>商品分类销量</h3>
          <span class="hint">按分类统计已售件数</span>
        </div>
        <div class="panel-body chart-body">
          <div ref="categoryChartRef" class="chart"></div>
        </div>
      </div>
    </div>

    <div class="grid-2 second">
      <div class="panel">
        <div class="panel-head">
          <h3>猫咪领养状态分布</h3>
          <span class="hint">共 {{ overview.catCount }} 只在册</span>
        </div>
        <div class="panel-body chart-body">
          <div ref="catChartRef" class="chart"></div>
        </div>
      </div>

      <div class="panel todo-panel">
        <div class="panel-head">
          <h3>待办事项</h3>
          <span class="hint">共 {{ todoTotal }} 项待处理</span>
        </div>
        <div class="panel-body todo-body">
          <div v-for="item in todoList" :key="item.title" class="todo-item">
            <div class="todo-main">
              <div class="todo-title">
                {{ item.title }}
                <span class="todo-count">{{ item.count }}</span>
              </div>
              <p class="todo-desc">{{ item.desc }}</p>
            </div>
            <el-button link type="primary" @click="go(item.path)">去处理</el-button>
          </div>

          <div class="todo-tip">
            <el-icon><InfoFilled /></el-icon>
            <span>及时处理领养申请与待发货订单，避免用户等待时间过长。</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import { InfoFilled, Sunny, Tickets, User, Wallet } from '@element-plus/icons-vue'
import { getOverview } from '../api'

defineOptions({ name: 'AdminDashboard' })

const router = useRouter()

const COLORS = {
  orange: '#E8703A',
  sage: '#6F9C7C',
  gold: '#C9973F',
  ink: '#4B443C',
  ink3: '#857C70',
  ink4: '#B5AC9E',
  line: '#ECE5DA'
}

const overview = ref({
  userCount: 0,
  catCount: 0,
  adoptedCount: 0,
  orderCount: 0,
  postCount: 0,
  adoptionPending: 0,
  appointmentPending: 0,
  shipPending: 0,
  totalAmount: 0,
  todayOrder: 0,
  todayAmount: 0,
  orderTrend: [],
  userTrend: [],
  categorySales: [],
  catStatus: [],
  topProducts: []
})

const orderChartRef = ref(null)
const categoryChartRef = ref(null)
const catChartRef = ref(null)

let orderChart = null
let categoryChart = null
let catChart = null

const today = new Date().toLocaleDateString('zh-CN', {
  year: 'numeric',
  month: 'long',
  day: 'numeric',
  weekday: 'long'
})

const money = (value) =>
  Number(value || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })

const todayUser = computed(() => {
  const trend = overview.value.userTrend || []
  return trend.length ? Number(trend[trend.length - 1].count || 0) : 0
})

const statCards = computed(() => [
  {
    label: '用户总数',
    value: Number(overview.value.userCount || 0).toLocaleString('zh-CN'),
    sub: `今日新增 ${todayUser.value} 人`,
    icon: User,
    bg: 'rgba(232,112,58,.12)',
    color: '#CF5A27'
  },
  {
    label: '待领养猫咪',
    value: Number(overview.value.catCount || 0).toLocaleString('zh-CN'),
    sub: `已成功领养 ${overview.value.adoptedCount || 0} 只`,
    icon: Sunny,
    bg: 'rgba(111,156,124,.14)',
    color: '#5C8768'
  },
  {
    label: '累计订单',
    value: Number(overview.value.orderCount || 0).toLocaleString('zh-CN'),
    sub: `今日新增 ${overview.value.todayOrder || 0} 笔`,
    icon: Tickets,
    bg: 'rgba(201,151,63,.14)',
    color: '#A87C2C'
  },
  {
    label: '累计成交额',
    value: '¥' + money(overview.value.totalAmount),
    sub: `今日成交 ¥${money(overview.value.todayAmount)}`,
    icon: Wallet,
    bg: 'rgba(75,68,60,.1)',
    color: '#4B443C'
  }
])

const todoList = computed(() => [
  {
    title: '待审核领养申请',
    desc: '核对申请人资料，尽快给出审核结果',
    count: overview.value.adoptionPending || 0,
    path: '/adoptions'
  },
  {
    title: '待发货订单',
    desc: '已付款订单需安排打包与物流',
    count: overview.value.shipPending || 0,
    path: '/orders'
  },
  {
    title: '待确认预约',
    desc: '到店服务预约等待确认时间',
    count: overview.value.appointmentPending || 0,
    path: '/services'
  }
])

const todoTotal = computed(() =>
  todoList.value.reduce((sum, item) => sum + Number(item.count || 0), 0)
)

function go(path) {
  router.push(path)
}

function orderOption() {
  const trend = overview.value.orderTrend || []
  const dates = trend.map((item) => item.date)
  const counts = trend.map((item) => Number(item.count || 0))
  const amounts = trend.map((item) => Number(item.amount || 0))
  return {
    grid: { left: 4, right: 12, top: 42, bottom: 2, containLabel: true },
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow', shadowStyle: { color: 'rgba(201,151,63,.06)' } },
      backgroundColor: '#fff',
      borderColor: COLORS.line,
      borderWidth: 1,
      padding: [10, 14],
      textStyle: { color: COLORS.ink, fontSize: 12 },
      extraCssText: 'box-shadow:0 6px 20px rgba(60,46,32,.1);border-radius:10px;'
    },
    legend: {
      top: 4,
      right: 4,
      icon: 'roundRect',
      itemWidth: 9,
      itemHeight: 9,
      itemGap: 16,
      textStyle: { color: COLORS.ink3, fontSize: 12 }
    },
    xAxis: {
      type: 'category',
      data: dates,
      axisLine: { lineStyle: { color: COLORS.line } },
      axisTick: { show: false },
      axisLabel: { color: COLORS.ink4, fontSize: 11 }
    },
    yAxis: [
      {
        type: 'value',
        minInterval: 1,
        splitLine: { lineStyle: { color: '#F4EEE5' } },
        axisLabel: { color: COLORS.ink4, fontSize: 11 }
      },
      {
        type: 'value',
        splitLine: { show: false },
        axisLabel: {
          color: COLORS.ink4,
          fontSize: 11,
          formatter: (value) => (value >= 1000 ? value / 1000 + 'k' : value)
        }
      }
    ],
    series: [
      {
        name: '订单数',
        type: 'bar',
        barWidth: 16,
        itemStyle: { color: COLORS.orange, borderRadius: [4, 4, 0, 0] },
        data: counts
      },
      {
        name: '成交金额',
        type: 'line',
        yAxisIndex: 1,
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        lineStyle: { width: 2.4, color: COLORS.sage },
        itemStyle: { color: COLORS.sage, borderColor: '#fff', borderWidth: 1.5 },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(111,156,124,.2)' },
            { offset: 1, color: 'rgba(111,156,124,0)' }
          ])
        },
        data: amounts
      }
    ]
  }
}

function categoryOption() {
  const list = (overview.value.categorySales || []).map((item) => ({
    name: item.name || '其它',
    value: Number(item.value || 0)
  }))
  const total = list.reduce((sum, item) => sum + item.value, 0)
  return {
    color: [COLORS.orange, COLORS.sage, COLORS.gold, COLORS.ink, '#D8A98C', '#A9BFB0'],
    title: {
      text: String(total),
      subtext: '累计销量',
      left: '49%',
      top: '32%',
      textAlign: 'center',
      textStyle: {
        color: COLORS.ink,
        fontSize: 24,
        fontWeight: 700,
        fontFamily: '"Times New Roman", Georgia, serif'
      },
      subtextStyle: { color: COLORS.ink4, fontSize: 11 }
    },
    tooltip: {
      trigger: 'item',
      formatter: '{b}<br/>销量 {c} 件（{d}%）',
      backgroundColor: '#fff',
      borderColor: COLORS.line,
      borderWidth: 1,
      padding: [10, 14],
      textStyle: { color: COLORS.ink, fontSize: 12 },
      extraCssText: 'box-shadow:0 6px 20px rgba(60,46,32,.1);border-radius:10px;'
    },
    legend: {
      bottom: 0,
      left: 'center',
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      itemGap: 14,
      textStyle: { color: COLORS.ink3, fontSize: 11.5 }
    },
    series: [
      {
        type: 'pie',
        radius: ['48%', '68%'],
        center: ['50%', '44%'],
        avoidLabelOverlap: true,
        itemStyle: { borderColor: '#fff', borderWidth: 3 },
        label: { show: false },
        labelLine: { show: false },
        emphasis: { scale: true, scaleSize: 4 },
        data: list
      }
    ]
  }
}

function catOption() {
  const list = overview.value.catStatus || []
  const names = list.map((item) => item.name)
  const values = list.map((item) => Number(item.value || 0))
  const palette = [COLORS.sage, COLORS.gold, COLORS.orange, COLORS.ink]
  return {
    grid: { left: 4, right: 34, top: 12, bottom: 2, containLabel: true },
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow', shadowStyle: { color: 'rgba(201,151,63,.06)' } },
      backgroundColor: '#fff',
      borderColor: COLORS.line,
      borderWidth: 1,
      padding: [10, 14],
      textStyle: { color: COLORS.ink, fontSize: 12 },
      extraCssText: 'box-shadow:0 6px 20px rgba(60,46,32,.1);border-radius:10px;'
    },
    xAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: '#F4EEE5' } },
      axisLabel: { color: COLORS.ink4, fontSize: 11 }
    },
    yAxis: {
      type: 'category',
      inverse: true,
      data: names,
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: COLORS.ink, fontSize: 12 }
    },
    series: [
      {
        type: 'bar',
        barWidth: 15,
        itemStyle: {
          color: (params) => palette[params.dataIndex % palette.length],
          borderRadius: [0, 7, 7, 0]
        },
        label: {
          show: true,
          position: 'right',
          distance: 8,
          color: COLORS.ink3,
          fontSize: 11.5
        },
        data: values
      }
    ]
  }
}

function renderCharts() {
  if (orderChartRef.value) {
    orderChart = orderChart || echarts.init(orderChartRef.value)
    orderChart.setOption(orderOption(), true)
  }
  if (categoryChartRef.value) {
    categoryChart = categoryChart || echarts.init(categoryChartRef.value)
    categoryChart.setOption(categoryOption(), true)
  }
  if (catChartRef.value) {
    catChart = catChart || echarts.init(catChartRef.value)
    catChart.setOption(catOption(), true)
  }
}

function resizeCharts() {
  orderChart && orderChart.resize()
  categoryChart && categoryChart.resize()
  catChart && catChart.resize()
}

onMounted(async () => {
  try {
    const res = await getOverview()
    if (res.data) {
      overview.value = { ...overview.value, ...res.data }
    }
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  }
  await nextTick()
  renderCharts()
  window.addEventListener('resize', resizeCharts)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeCharts)
  if (orderChart) orderChart.dispose()
  if (categoryChart) categoryChart.dispose()
  if (catChart) catChart.dispose()
  orderChart = null
  categoryChart = null
  catChart = null
})
</script>

<style scoped>
.head-row {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
}

.head-date {
  padding-bottom: 2px;
  color: var(--ink-3);
  font-size: 12.5px;
}

.stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 16px;
}

.stat-card {
  padding: 20px 22px 18px;
}

.stat-card .value {
  font-size: 27px;
  margin-top: 4px;
}

.stat-card .sub {
  margin-top: 6px;
}

.grid-2 {
  display: grid;
  grid-template-columns: 1.45fr 1fr;
  gap: 16px;
  margin-bottom: 16px;
}

.grid-2.second {
  grid-template-columns: 1.45fr 1fr;
  margin-bottom: 0;
}

.chart {
  width: 100%;
  height: 280px;
}

.chart-body {
  padding: 10px 12px 6px;
}

/* ---------------- 待办 ---------------- */
.todo-body {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 8px 20px 16px;
}

.todo-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  padding: 15px 0;
  border-bottom: 1px dashed var(--line);
}

.todo-item:last-of-type {
  border-bottom: none;
}

.todo-title {
  display: flex;
  align-items: center;
  gap: 9px;
  color: var(--ink);
  font-size: 13.5px;
  font-weight: 600;
}

.todo-count {
  min-width: 26px;
  padding: 1px 7px;
  border-radius: 20px;
  background: var(--orange-l);
  color: var(--orange-d);
  font-family: "Times New Roman", Georgia, serif;
  font-size: 13px;
  font-weight: 700;
  text-align: center;
}

.todo-desc {
  margin: 5px 0 0;
  color: var(--ink-3);
  font-size: 12px;
}

.todo-tip {
  display: flex;
  align-items: flex-start;
  gap: 7px;
  margin-top: 12px;
  padding: 11px 13px;
  border-radius: 10px;
  background: #fbf7f0;
  color: var(--ink-3);
  font-size: 11.5px;
  line-height: 1.7;
}

.todo-tip .el-icon {
  margin-top: 2px;
  color: var(--gold);
  font-size: 13px;
}

@media (max-width: 1280px) {
  .stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .grid-2,
  .grid-2.second {
    grid-template-columns: 1fr;
  }
}
</style>
