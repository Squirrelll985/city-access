<template>
  <div class="dashboard" v-loading="loading">
    <div class="hero">
      <div class="hero-left">
        <div class="hero-title">
          <span>门店经营数据看板</span>
          <el-tag size="small" effect="dark" type="success">数据实时同步</el-tag>
        </div>
        <div class="hero-sub">南开白堤路店 · 统计口径为已支付订单 · 数据截止 {{ now }}</div>
      </div>
      <div class="hero-right">
        <el-radio-group v-model="range" size="small" @change="loadTrend">
          <el-radio-button :value="7">近 7 天</el-radio-button>
          <el-radio-button :value="30">近 30 天</el-radio-button>
          <el-radio-button :value="90">近 90 天</el-radio-button>
        </el-radio-group>
        <el-button size="small" :icon="Refresh" @click="loadAll">刷新</el-button>
      </div>
    </div>

    <div class="stat-grid">
      <div class="stat-card" v-for="s in statCards" :key="s.key">
        <div class="stat-icon" :style="{ background: s.bg, color: s.color }">
          <el-icon :size="22"><component :is="s.icon" /></el-icon>
        </div>
        <div class="stat-main">
          <div class="stat-label">{{ s.label }}</div>
          <div class="stat-value">
            <span v-if="s.prefix" class="prefix">{{ s.prefix }}</span>{{ s.value }}
          </div>
          <div class="stat-trend" v-if="s.rate !== undefined">
            <span v-if="Number(s.rate) === 0" class="flat">与昨日持平</span>
            <span v-else :class="Number(s.rate) > 0 ? 'up' : 'down'">
              <el-icon><component :is="Number(s.rate) > 0 ? 'Top' : 'Bottom'" /></el-icon>
              {{ Math.abs(Number(s.rate)) }}%
            </span>
            <span class="cmp" v-if="Number(s.rate) !== 0">较昨日</span>
          </div>
          <div class="stat-trend" v-else-if="s.extra">{{ s.extra }}</div>
        </div>
      </div>
    </div>

    <div class="row row-1">
      <div class="card chart-main">
        <div class="card-head">
          <h3>销售额与订单量趋势</h3>
          <span class="legend-tip">柱子为订单量，折线为销售额（元）</span>
        </div>
        <BaseChart :option="trendOption" :height="300" />
      </div>
      <div class="card chart-side">
        <div class="card-head">
          <h3>品类销售占比</h3>
        </div>
        <BaseChart :option="categoryOption" :height="300" />
      </div>
    </div>

    <div class="row row-2">
      <div class="card">
        <div class="card-head">
          <h3>热销商品排行 TOP 8</h3>
          <span class="legend-tip">按销售额排序</span>
        </div>
        <BaseChart :option="topOption" :height="300" />
      </div>
      <div class="card">
        <div class="card-head">
          <h3>全天时段客流分布</h3>
          <span class="legend-tip">近 30 天订单数</span>
        </div>
        <BaseChart :option="hourlyOption" :height="300" />
      </div>
    </div>

    <div class="row row-3">
      <div class="card">
        <div class="card-head">
          <h3>支付方式构成</h3>
        </div>
        <BaseChart :option="payOption" :height="250" />
      </div>
      <div class="card">
        <div class="card-head">
          <h3>会员增长情况</h3>
        </div>
        <BaseChart :option="memberOption" :height="250" />
      </div>
      <div class="card">
        <div class="card-head">
          <h3>库存预警商品</h3>
          <el-tag size="small" type="danger" effect="plain">{{ warnList.length }} 项</el-tag>
        </div>
        <div class="warn-list">
          <div class="warn-item" v-for="w in warnList" :key="w.name">
            <div class="warn-name">{{ w.name }}</div>
            <div class="warn-bar">
              <div class="bar-inner" :style="{ width: barWidth(w) }"></div>
            </div>
            <div class="warn-num">{{ w.stock }} / {{ w.warnStock }}</div>
          </div>
          <el-empty v-if="warnList.length === 0" description="库存状态良好" :image-size="60" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import BaseChart from '../../components/BaseChart.vue'
import { getDashboard, getSalesTrend } from '../../api'

const loading = ref(false)
const range = ref(30)
const data = ref({})
const trend = ref([])
const now = ref('')

const PALETTE = ['#2f9e44', '#4dabf7', '#ffa94d', '#f06595', '#845ef7', '#20c997', '#fcc419', '#ff8787']

const statCards = computed(() => {
  const o = data.value.overview || {}
  return [
    {
      key: 'amount',
      label: '今日销售额',
      value: Number(o.todayAmount || 0).toFixed(2),
      prefix: '¥',
      rate: o.amountRate,
      icon: 'Money',
      bg: '#e9f7ec',
      color: '#2f9e44'
    },
    {
      key: 'orders',
      label: '今日订单量',
      value: o.todayOrders || 0,
      rate: o.orderRate,
      icon: 'Tickets',
      bg: '#e7f1ff',
      color: '#1c7ed6'
    },
    {
      key: 'member',
      label: '注册会员',
      value: o.memberCount || 0,
      extra: '累计消费 ¥' + Number(o.totalAmount || 0).toFixed(0),
      icon: 'User',
      bg: '#fff4e6',
      color: '#e8590c'
    },
    {
      key: 'warn',
      label: '库存预警',
      value: o.warnCount || 0,
      extra: '在售商品 ' + (o.productCount || 0) + ' 种',
      icon: 'Warning',
      bg: '#ffe9ec',
      color: '#e5484d'
    }
  ]
})

const trendOption = computed(() => {
  const labels = trend.value.map((i) => i.label)
  const amounts = trend.value.map((i) => Number(i.amount))
  const orders = trend.value.map((i) => Number(i.orderCount))
  return {
    color: PALETTE,
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 10, right: 16, top: 40, bottom: 6, containLabel: true },
    legend: { top: 4, right: 8, itemWidth: 10, itemHeight: 10, textStyle: { color: '#64748b', fontSize: 12 } },
    xAxis: {
      type: 'category',
      data: labels,
      axisLine: { lineStyle: { color: '#e2e8f0' } },
      axisLabel: { color: '#94a3b8', fontSize: 11 },
      axisTick: { show: false }
    },
    yAxis: [
      {
        type: 'value',
        name: '销售额',
        nameTextStyle: { color: '#94a3b8', fontSize: 11 },
        splitLine: { lineStyle: { color: '#f1f5f9' } },
        axisLabel: { color: '#94a3b8', fontSize: 11 }
      },
      {
        type: 'value',
        name: '订单量',
        nameTextStyle: { color: '#94a3b8', fontSize: 11 },
        splitLine: { show: false },
        axisLabel: { color: '#94a3b8', fontSize: 11 }
      }
    ],
    series: [
      {
        name: '订单量',
        type: 'bar',
        yAxisIndex: 1,
        barWidth: '42%',
        itemStyle: { color: 'rgba(77,171,247,0.55)', borderRadius: [4, 4, 0, 0] },
        data: orders
      },
      {
        name: '销售额',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 5,
        lineStyle: { width: 2.6, color: '#2f9e44' },
        itemStyle: { color: '#2f9e44' },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(47,158,68,0.22)' },
              { offset: 1, color: 'rgba(47,158,68,0.02)' }
            ]
          }
        },
        data: amounts
      }
    ]
  }
})

const categoryOption = computed(() => {
  const rows = data.value.category || []
  const total = rows.reduce((s, i) => s + Number(i.amount), 0) || 1
  return {
    color: PALETTE,
    tooltip: {
      trigger: 'item',
      formatter: (p) => p.name + '<br/>销售额：¥' + p.value.toFixed(2) + '<br/>占比：' + p.percent + '%'
    },
    legend: {
      orient: 'vertical',
      right: 0,
      top: 'center',
      itemWidth: 9,
      itemHeight: 9,
      textStyle: { color: '#64748b', fontSize: 12 },
      formatter: (name) => {
        const row = rows.find((r) => r.name === name)
        const pct = row ? ((Number(row.amount) / total) * 100).toFixed(1) + '%' : ''
        return name + '  ' + pct
      }
    },
    series: [
      {
        type: 'pie',
        radius: ['46%', '70%'],
        center: ['34%', '50%'],
        avoidLabelOverlap: true,
        itemStyle: { borderColor: '#fff', borderWidth: 2 },
        label: { show: false },
        labelLine: { show: false },
        data: rows.map((r) => ({ name: r.name, value: Number(r.amount) }))
      }
    ]
  }
})

const topOption = computed(() => {
  const rows = [...(data.value.top || [])].reverse()
  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      formatter: (p) => {
        const item = rows[p[0].dataIndex]
        return item.name + '<br/>销售额：¥' + Number(item.amount).toFixed(2) + '<br/>销量：' + item.quantity + ' 件'
      }
    },
    grid: { left: 8, right: 40, top: 10, bottom: 6, containLabel: true },
    xAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#f1f5f9' } },
      axisLabel: { color: '#94a3b8', fontSize: 11 }
    },
    yAxis: {
      type: 'category',
      data: rows.map((r) => (r.name.length > 9 ? r.name.slice(0, 9) + '…' : r.name)),
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: '#475569', fontSize: 12 }
    },
    series: [
      {
        type: 'bar',
        barWidth: 13,
        itemStyle: {
          borderRadius: [0, 7, 7, 0],
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 1,
            y2: 0,
            colorStops: [
              { offset: 0, color: '#b2f2bb' },
              { offset: 1, color: '#2f9e44' }
            ]
          }
        },
        label: {
          show: true,
          position: 'right',
          color: '#64748b',
          fontSize: 11,
          formatter: (p) => '¥' + Number(p.value).toFixed(0)
        },
        data: rows.map((r) => Number(r.amount))
      }
    ]
  }
})

const hourlyOption = computed(() => {
  const rows = data.value.hourly || []
  const hours = Array.from({ length: 13 }, (_, i) => i + 9)
  const map = {}
  rows.forEach((r) => {
    map[Number(r.hour)] = Number(r.count)
  })
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 8, right: 16, top: 24, bottom: 6, containLabel: true },
    xAxis: {
      type: 'category',
      data: hours.map((h) => h + ':00'),
      boundaryGap: false,
      axisLine: { lineStyle: { color: '#e2e8f0' } },
      axisTick: { show: false },
      axisLabel: { color: '#94a3b8', fontSize: 11 }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#f1f5f9' } },
      axisLabel: { color: '#94a3b8', fontSize: 11 }
    },
    series: [
      {
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        data: hours.map((h) => map[h] || 0),
        lineStyle: { width: 2.6, color: '#ff922b' },
        itemStyle: { color: '#ff922b' },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(255,146,43,0.28)' },
              { offset: 1, color: 'rgba(255,146,43,0.02)' }
            ]
          }
        }
      }
    ]
  }
})

const payOption = computed(() => {
  const rows = data.value.payType || []
  const names = { 1: '微信支付', 2: '支付宝', 3: '银行卡', 4: '现金' }
  return {
    color: ['#2f9e44', '#4dabf7', '#ffa94d', '#b197fc'],
    tooltip: { trigger: 'item', formatter: '{b}<br/>订单数：{c}（{d}%）' },
    legend: { bottom: 0, itemWidth: 9, itemHeight: 9, textStyle: { color: '#64748b', fontSize: 12 } },
    series: [
      {
        type: 'pie',
        radius: ['40%', '64%'],
        center: ['50%', '44%'],
        itemStyle: { borderRadius: 4, borderColor: '#fff', borderWidth: 2 },
        label: { show: true, color: '#64748b', fontSize: 11, formatter: '{b}\n{d}%' },
        labelLine: { length: 8, length2: 8 },
        data: rows.map((r) => ({ name: names[r.payType] || '其他', value: Number(r.count) }))
      }
    ]
  }
})

const memberOption = computed(() => {
  const rows = data.value.member || []
  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 8, right: 16, top: 20, bottom: 6, containLabel: true },
    xAxis: {
      type: 'category',
      data: rows.map((r) => r.label),
      axisLine: { lineStyle: { color: '#e2e8f0' } },
      axisTick: { show: false },
      axisLabel: { color: '#94a3b8', fontSize: 11 }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#f1f5f9' } },
      axisLabel: { color: '#94a3b8', fontSize: 11 }
    },
    series: [
      {
        type: 'bar',
        barWidth: 18,
        itemStyle: {
          borderRadius: [6, 6, 0, 0],
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: '#74c0fc' },
              { offset: 1, color: '#1c7ed6' }
            ]
          }
        },
        data: rows.map((r) => Number(r.count))
      }
    ]
  }
})

const warnList = computed(() => data.value.warn || [])

function barWidth(item) {
  const ratio = Math.min(1, Number(item.stock) / Math.max(1, Number(item.warnStock)))
  return Math.max(6, ratio * 100) + '%'
}

async function loadTrend() {
  const res = await getSalesTrend(range.value)
  trend.value = res.data || []
}

async function loadAll() {
  loading.value = true
  try {
    const res = await getDashboard()
    data.value = res.data || {}
    trend.value = res.data.trend || []
    const d = new Date()
    now.value =
      d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0') +
      ' ' + String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0')
  } finally {
    loading.value = false
  }
}

onMounted(loadAll)
</script>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: linear-gradient(100deg, #12233a, #1d3b5c 60%, #2f9e44);
  border-radius: 12px;
  padding: 16px 22px;
  color: #fff;
}

.hero-title {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 19px;
  font-weight: 600;
  letter-spacing: 1px;
}

.hero-sub {
  margin-top: 6px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.62);
}

.hero-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}

.stat-card {
  background: #fff;
  border-radius: 12px;
  padding: 18px;
  display: flex;
  gap: 14px;
  align-items: center;
}

.stat-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.stat-label {
  font-size: 13px;
  color: #8a94a6;
}

.stat-value {
  font-size: 25px;
  font-weight: 600;
  color: #1f2937;
  margin: 5px 0 3px;
  line-height: 1.2;
}

.stat-value .prefix {
  font-size: 15px;
  margin-right: 2px;
}

.stat-trend {
  font-size: 12px;
  color: #94a3b8;
  display: flex;
  align-items: center;
  gap: 6px;
}

.stat-trend .up {
  color: #e5484d;
  display: flex;
  align-items: center;
  gap: 1px;
}

.stat-trend .down {
  color: #2f9e44;
  display: flex;
  align-items: center;
  gap: 1px;
}

.stat-trend .flat {
  color: #94a3b8;
}

.row {
  display: grid;
  gap: 14px;
}

.row-1 {
  grid-template-columns: 2fr 1fr;
}

.row-2 {
  grid-template-columns: 1fr 1fr;
}

.row-3 {
  grid-template-columns: 1fr 1fr 1fr;
}

.card {
  background: #fff;
  border-radius: 12px;
  padding: 16px 18px 10px;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.card-head h3 {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: #1f2937;
}

.legend-tip {
  font-size: 12px;
  color: #a0aec0;
}

.warn-list {
  padding: 6px 0 12px;
}

.warn-item {
  display: grid;
  grid-template-columns: 1fr 80px 62px;
  align-items: center;
  gap: 10px;
  padding: 9px 0;
  border-bottom: 1px dashed #f1f5f9;
}

.warn-name {
  font-size: 13px;
  color: #475569;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.warn-bar {
  height: 6px;
  border-radius: 4px;
  background: #f1f5f9;
  overflow: hidden;
}

.bar-inner {
  height: 100%;
  border-radius: 4px;
  background: linear-gradient(90deg, #ffa8a8, #e5484d);
}

.warn-num {
  font-size: 12px;
  color: #94a3b8;
  text-align: right;
}
</style>
