<template>
  <div class="page-container dashboard">
    <!-- 欢迎横幅 -->
    <section class="hero">
      <div class="hero-left">
        <div class="hero-title">
          {{ greeting }}，{{ userStore.displayName }}
          <span class="wave">👋</span>
        </div>
        <div class="hero-sub">
          <el-icon><Calendar /></el-icon>
          <span>{{ todayText }}</span>
          <span class="dot-sep"></span>
          <span>实验室开放时间 08:00 - 20:00</span>
          <span class="dot-sep"></span>
          <span>{{ isAdmin ? '管理员工作台' : '学生工作台' }}</span>
        </div>
      </div>
      <div class="hero-right">
        <div v-if="!isAdmin" class="credit-chip">
          <span class="credit-label">信用分</span>
          <span class="credit-value" :class="{ low: userStore.creditScore < 60 }">
            {{ userStore.creditScore }}
          </span>
        </div>
        <el-button type="primary" @click="router.push(isAdmin ? '/admin/reservations' : '/devices')">
          <el-icon><Tickets /></el-icon>
          {{ isAdmin ? '处理待审批' : '去预约设备' }}
        </el-button>
        <el-button @click="router.push(isAdmin ? '/admin/stats' : '/my-reservations')">
          {{ isAdmin ? '查看数据统计' : '我的预约' }}
        </el-button>
      </div>
    </section>

    <!-- 统计卡片 -->
    <div v-loading="loading" class="stat-grid">
      <StatCard
        v-for="card in statCards"
        :key="card.label"
        :label="card.label"
        :value="card.value"
        :suffix="card.suffix"
        :icon="card.icon"
        :color="card.color"
        :tip="card.tip"
      />
    </div>

    <!-- 图表区 -->
    <div class="chart-grid">
      <PageCard title="近 7 天预约趋势" class="span-2">
        <template #extra>
          <span class="legend-tip"><span class="legend-dot"></span>预约量（单）</span>
        </template>
        <div class="chart-box">
          <div ref="trendRef" class="chart"></div>
          <div v-if="!hasTrend" class="chart-empty">暂无趋势数据</div>
        </div>
      </PageCard>

      <PageCard title="预约状态分布">
        <template #extra>
          <span class="text-muted">共 {{ statusTotal }} 条</span>
        </template>
        <div class="chart-box">
          <div ref="pieRef" class="chart"></div>
          <div v-if="!hasPie" class="chart-empty">暂无状态数据</div>
        </div>
      </PageCard>
    </div>

    <!-- 排行榜与快捷入口 -->
    <div class="bottom-grid">
      <PageCard title="设备使用 Top5">
        <template #extra>
          <span class="text-muted">按预约次数排序</span>
        </template>
        <div v-if="!hasUsage" class="rank-empty">
          <EmptyState description="暂无设备使用记录" compact />
        </div>
        <ul v-else class="rank-list">
          <li v-for="(item, index) in usage" :key="item.name" class="rank-item">
            <span class="rank-no" :class="`rank-${index + 1}`">{{ index + 1 }}</span>
            <div class="rank-main">
              <div class="rank-head">
                <span class="rank-name">{{ item.name }}</span>
                <span class="rank-count">{{ item.count }} 次</span>
              </div>
              <div class="rank-bar">
                <div
                  class="rank-bar-inner"
                  :style="{ width: barWidth(item.count), background: barColor(index) }"
                ></div>
              </div>
            </div>
          </li>
        </ul>
      </PageCard>

      <PageCard title="快捷入口">
        <template #extra>
          <span class="text-muted">{{ isAdmin ? '管理工作台' : '常用功能' }}</span>
        </template>
        <div class="quick-grid">
          <button
            v-for="item in quickLinks"
            :key="item.path"
            type="button"
            class="quick-item"
            @click="router.push(item.path)"
          >
            <span class="quick-icon" :style="{ background: item.soft, color: item.color }">
              <el-icon><component :is="item.icon" /></el-icon>
            </span>
            <span class="quick-text">
              <b>{{ item.label }}</b>
              <small>{{ item.desc }}</small>
            </span>
            <el-icon class="quick-arrow"><ArrowRight /></el-icon>
          </button>
        </div>
      </PageCard>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import PageCard from '@/components/PageCard.vue'
import StatCard from '@/components/StatCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import { useChart, baseOption } from '@/utils/chart'
import { getOverview, getTrend, getDeviceUsage, getStatusDistribution } from '@/api/stats'

const router = useRouter()
const userStore = useUserStore()

const isAdmin = computed(() => userStore.isAdmin)

const loading = ref(false)
const overview = ref({})
const trend = ref([])
const usage = ref([])
const statusDist = ref([])

const trendRef = ref(null)
const pieRef = ref(null)
const trendChart = useChart(trendRef)
const pieChart = useChart(pieRef)

const hasTrend = computed(() => trend.value.length > 0)
const hasPie = computed(() => statusDist.value.length > 0)
const hasUsage = computed(() => usage.value.length > 0)
const statusTotal = computed(() =>
  statusDist.value.reduce((sum, item) => sum + Number(item.value || 0), 0)
)
const maxUsage = computed(() =>
  usage.value.reduce((max, item) => Math.max(max, Number(item.count || 0)), 1)
)

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '夜深了'
  if (hour < 12) return '上午好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const todayText = computed(() => {
  const now = new Date()
  const week = ['日', '一', '二', '三', '四', '五', '六'][now.getDay()]
  return `${now.getFullYear()} 年 ${now.getMonth() + 1} 月 ${now.getDate()} 日 星期${week}`
})

const statCards = computed(() => {
  const data = overview.value || {}
  if (isAdmin.value) {
    return [
      {
        label: '设备总数',
        value: data.deviceCount || 0,
        suffix: '台',
        icon: 'Monitor',
        color: '#2f6bff',
        tip: '全部在册实验设备'
      },
      {
        label: '今日预约',
        value: data.todayCount || 0,
        suffix: '条',
        icon: 'Calendar',
        color: '#36c5a5',
        tip: '今日有效预约数量'
      },
      {
        label: '待审批预约',
        value: data.pendingCount || 0,
        suffix: '条',
        icon: 'Clock',
        color: '#f6b73c',
        tip: '等待管理员处理的申请'
      },
      {
        label: '低库存耗材',
        value: data.lowStockCount || 0,
        suffix: '项',
        icon: 'Box',
        color: '#ff7a7a',
        tip: '库存低于预警线的耗材'
      }
    ]
  }
  return [
    {
      label: '设备总数',
      value: data.deviceCount || 0,
      suffix: '台',
      icon: 'Monitor',
      color: '#2f6bff',
      tip: '当前可预约设备总数'
    },
    {
      label: '今日预约',
      value: data.todayCount || 0,
      suffix: '条',
      icon: 'Calendar',
      color: '#36c5a5',
      tip: '今天实验室的预约量'
    },
    {
      label: '我的待审批',
      value: data.myPending || 0,
      suffix: '条',
      icon: 'Clock',
      color: '#f6b73c',
      tip: '等待老师审批的预约'
    },
    {
      label: '我的预约',
      value: data.myTotal || 0,
      suffix: '条',
      icon: 'Tickets',
      color: '#8b6bff',
      tip: `使用中 ${data.myUsing || 0} · 已完成 ${data.myFinished || 0}`
    }
  ]
})

const quickLinks = computed(() => {
  if (isAdmin.value) {
    return [
      { label: '预约审核', desc: '审批学生预约', path: '/admin/reservations', icon: 'Tickets', color: '#2f6bff', soft: '#eaf1ff' },
      { label: '设备管理', desc: '维护设备信息', path: '/admin/devices', icon: 'Monitor', color: '#36c5a5', soft: '#e6f9f4' },
      { label: '用户管理', desc: '账号与权限', path: '/admin/users', icon: 'User', color: '#f6b73c', soft: '#fff6e3' },
      { label: '数据统计', desc: '查看运营数据', path: '/admin/stats', icon: 'DataAnalysis', color: '#8b6bff', soft: '#f1ecff' }
    ]
  }
  return [
    { label: '设备预约', desc: '挑选设备与时段', path: '/devices', icon: 'Monitor', color: '#2f6bff', soft: '#eaf1ff' },
    { label: '我的预约', desc: '签到 / 归还 / 取消', path: '/my-reservations', icon: 'Calendar', color: '#36c5a5', soft: '#e6f9f4' },
    { label: '耗材领用', desc: '申领实验耗材', path: '/consumables', icon: 'Box', color: '#f6b73c', soft: '#fff6e3' },
    { label: '我的消息', desc: '查看审批通知', path: '/notices', icon: 'Bell', color: '#8b6bff', soft: '#f1ecff' }
  ]
})

function barWidth(count) {
  const percent = (Number(count || 0) / maxUsage.value) * 100
  return `${Math.max(percent, 6)}%`
}

function barColor(index) {
  const colors = ['#2f6bff', '#36c5a5', '#f6b73c', '#8b6bff', '#4bb8f0']
  return colors[index % colors.length]
}

function renderTrend() {
  trendChart.setOption({
    ...baseOption(),
    grid: { left: 8, right: 18, top: 26, bottom: 4, containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: trend.value.map((item) => item.date),
      axisLine: { lineStyle: { color: '#e6ecf5' } },
      axisTick: { show: false },
      axisLabel: { color: '#8a97a5', fontSize: 11 }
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
        symbolSize: 7,
        showSymbol: true,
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
              { offset: 0, color: 'rgba(47,107,255,0.30)' },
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
        radius: ['46%', '68%'],
        center: ['50%', '43%'],
        avoidLabelOverlap: true,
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

async function loadData() {
  loading.value = true
  const results = await Promise.allSettled([
    getOverview(),
    getTrend(7),
    getDeviceUsage(5),
    getStatusDistribution()
  ])
  const [overviewRes, trendRes, usageRes, statusRes] = results
  if (overviewRes.status === 'fulfilled') overview.value = overviewRes.value || {}
  if (trendRes.status === 'fulfilled') trend.value = trendRes.value || []
  if (usageRes.status === 'fulfilled') usage.value = usageRes.value || []
  if (statusRes.status === 'fulfilled') statusDist.value = statusRes.value || []
  renderTrend()
  renderPie()
  loading.value = false
}

onMounted(loadData)
</script>

<style scoped>
.hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  padding: 20px 24px;
  border-radius: var(--radius);
  border: 1px solid #e2ecff;
  background: linear-gradient(120deg, #ffffff 0%, #f3f8ff 55%, #eaf1ff 100%);
  box-shadow: var(--shadow-sm);
  position: relative;
  overflow: hidden;
}

.hero::after {
  content: '';
  position: absolute;
  right: -40px;
  top: -60px;
  width: 200px;
  height: 200px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(47, 107, 255, 0.13), transparent 70%);
}

.hero-left {
  position: relative;
  z-index: 1;
  min-width: 0;
}

.hero-title {
  font-size: 21px;
  font-weight: 700;
  color: #17253d;
  letter-spacing: 0.5px;
}

.wave {
  margin-left: 4px;
}

.hero-sub {
  margin-top: 9px;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  font-size: 12px;
  color: var(--text-sub);
}

.hero-sub .el-icon {
  color: var(--brand);
}

.dot-sep {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: #c6d3e6;
}

.hero-right {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.credit-chip {
  display: flex;
  align-items: baseline;
  gap: 6px;
  padding: 7px 14px;
  border-radius: 20px;
  background: #fff;
  border: 1px solid #e1ebfa;
  box-shadow: 0 2px 8px rgba(31, 45, 61, 0.04);
}

.credit-label {
  font-size: 12px;
  color: var(--text-sub);
}

.credit-value {
  font-size: 18px;
  font-weight: 700;
  color: #21a675;
}

.credit-value.low {
  color: #f56c6c;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.chart-grid {
  display: grid;
  grid-template-columns: 2fr 1fr;
  gap: 16px;
}

.span-2 {
  min-width: 0;
}

.chart-box {
  position: relative;
  height: 280px;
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

.bottom-grid {
  display: grid;
  grid-template-columns: 1.15fr 1fr;
  gap: 16px;
}

.rank-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.rank-item {
  display: flex;
  align-items: center;
  gap: 12px;
}

.rank-no {
  width: 24px;
  height: 24px;
  border-radius: 7px;
  background: #f2f5fa;
  color: #74839a;
  font-size: 12px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.rank-1 {
  background: linear-gradient(135deg, #ffd666, #f6a623);
  color: #fff;
  box-shadow: 0 3px 8px rgba(246, 166, 35, 0.35);
}

.rank-2 {
  background: linear-gradient(135deg, #cfd8e6, #9fb0c8);
  color: #fff;
}

.rank-3 {
  background: linear-gradient(135deg, #f0c39a, #d99a63);
  color: #fff;
}

.rank-main {
  flex: 1;
  min-width: 0;
}

.rank-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 6px;
}

.rank-name {
  font-size: 13px;
  color: #2c3e57;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.rank-count {
  font-size: 12px;
  color: var(--text-sub);
  flex-shrink: 0;
}

.rank-bar {
  height: 7px;
  border-radius: 6px;
  background: #f1f4f9;
  overflow: hidden;
}

.rank-bar-inner {
  height: 100%;
  border-radius: 6px;
  transition: width 0.6s ease;
}

.quick-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.quick-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px;
  border-radius: 9px;
  border: 1px solid var(--border);
  background: #fbfcfe;
  cursor: pointer;
  text-align: left;
  transition: all 0.2s ease;
  font-family: inherit;
}

.quick-item:hover {
  border-color: #c9dafb;
  background: #fff;
  transform: translateY(-2px);
  box-shadow: 0 8px 18px rgba(31, 45, 61, 0.08);
}

.quick-icon {
  width: 36px;
  height: 36px;
  border-radius: 9px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 17px;
  flex-shrink: 0;
}

.quick-text {
  min-width: 0;
  flex: 1;
}

.quick-text b {
  display: block;
  font-size: 13px;
  color: #24334b;
  font-weight: 600;
}

.quick-text small {
  display: block;
  margin-top: 2px;
  font-size: 11px;
  color: var(--text-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.quick-arrow {
  color: #c2cddd;
  font-size: 12px;
}

@media (max-width: 1200px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .chart-grid,
  .bottom-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .stat-grid {
    grid-template-columns: 1fr;
  }
  .hero {
    padding: 16px;
  }
  .hero-title {
    font-size: 18px;
  }
  .quick-grid {
    grid-template-columns: 1fr;
  }
}
</style>
