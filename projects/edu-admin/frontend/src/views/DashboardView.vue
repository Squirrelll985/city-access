<template>
  <div v-loading="loading">
    <div class="page-head">
      <div>
        <h1>数据看板</h1>
        <p>{{ today }} · 全校教务数据总览</p>
      </div>
      <div class="actions">
        <el-button :icon="'Refresh'" @click="load">刷新数据</el-button>
        <el-button type="primary" :icon="'Plus'" @click="goStudents">学生管理</el-button>
      </div>
    </div>

    <div class="stat-grid fade-up">
      <StatCard
        label="学生总数"
        :value="overview.studentCount"
        suffix="人"
        icon="UserFilled"
        tone="blue"
        :foot="`累计成绩记录 ${overview.scoreCount} 条`"
      />
      <StatCard
        label="开班数量"
        :value="overview.classCount"
        suffix="个"
        icon="OfficeBuilding"
        tone="green"
        :foot="`平均每班 ${perClass} 人`"
      />
      <StatCard
        label="开设课程"
        :value="overview.courseCount"
        suffix="门"
        icon="Reading"
        tone="violet"
        foot="覆盖必修与选修课程"
      />
      <StatCard
        label="平均成绩"
        :value="overview.avgScore"
        suffix="分"
        icon="Medal"
        tone="amber"
        :foot="`及格率 ${overview.passRate}%`"
      />
    </div>

    <div class="chart-grid">
      <div class="panel">
        <div class="panel-head">
          <el-icon><TrendCharts /></el-icon>
          <h3>入学年份趋势</h3>
          <span class="sub">按入学日期统计新生人数</span>
        </div>
        <ChartBox :option="trendOption" height="276px" />
      </div>
      <div class="panel">
        <div class="panel-head">
          <el-icon><PieChart /></el-icon>
          <h3>专业分布</h3>
          <span class="sub">各专业在读学生占比</span>
        </div>
        <ChartBox :option="majorOption" height="276px" />
      </div>
    </div>

    <div class="chart-grid-3" style="margin-top: 18px">
      <div class="panel">
        <div class="panel-head">
          <el-icon><Histogram /></el-icon>
          <h3>成绩分布</h3>
          <span class="sub">全部成绩分数段</span>
        </div>
        <ChartBox :option="scoreOption" height="236px" />
      </div>
      <div class="panel">
        <div class="panel-head">
          <el-icon><User /></el-icon>
          <h3>性别构成</h3>
          <span class="sub">男生 / 女生比例</span>
        </div>
        <ChartBox :option="genderOption" height="236px" />
      </div>
      <div class="panel">
        <div class="panel-head">
          <el-icon><CircleCheck /></el-icon>
          <h3>学籍状态</h3>
          <span class="sub">学生当前学籍分布</span>
        </div>
        <div class="status-list" style="padding-top: 6px">
          <div v-for="item in overview.statusDist" :key="item.name" class="status-row">
            <span style="width: 44px">{{ item.name }}</span>
            <div class="bar"><i :style="{ width: statusPercent(item.amount) + '%' }" /></div>
            <span class="num">{{ item.amount }}</span>
          </div>
          <el-empty v-if="!overview.statusDist.length" :image-size="60" description="暂无数据" />
        </div>
      </div>
    </div>

    <div class="dash-bottom">
      <div class="panel">
        <div class="panel-head">
          <el-icon><Trophy /></el-icon>
          <h3>成绩排行榜</h3>
          <span class="sub">按平均分排序 · 前 8 名</span>
          <el-button link type="primary" class="ext" @click="goScores">查看全部</el-button>
        </div>
        <div class="rank-list">
          <div v-for="(item, index) in overview.topStudents" :key="item.studentId" class="rank-item">
            <div class="rank-no">{{ index + 1 }}</div>
            <div>
              <div class="rank-name">{{ item.name }}</div>
              <div class="rank-sub">{{ item.className || '未分班' }} · {{ item.courseCount }} 门课程</div>
            </div>
            <div class="rank-score">
              <b>{{ Number(item.avgScore).toFixed(1) }}</b>
              <span>GPA {{ Number(item.gpa).toFixed(2) }}</span>
            </div>
          </div>
          <el-empty v-if="!overview.topStudents.length" :image-size="60" description="暂无成绩数据" />
        </div>
      </div>

      <div class="panel">
        <div class="panel-head">
          <el-icon><Clock /></el-icon>
          <h3>最近操作</h3>
          <span class="sub">系统审计日志</span>
          <el-button link type="primary" class="ext" @click="goLogs">全部日志</el-button>
        </div>
        <ul class="timeline-simple">
          <li v-for="log in overview.recentLogs" :key="log.id">
            <div class="t-top">
              <b>{{ log.action }}</b>
              <el-tag size="small" effect="plain">{{ log.module }}</el-tag>
              <span class="t-time">{{ shortTime(log.createdAt) }}</span>
            </div>
            <div class="t-detail">{{ log.detail || log.username }}</div>
          </li>
        </ul>
        <el-empty v-if="!overview.recentLogs.length" :image-size="60" description="暂无操作记录" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { dashboardApi } from '../api'
import { formatDateTime } from '../utils'
import StatCard from '../components/StatCard.vue'
import ChartBox from '../components/ChartBox.vue'

const router = useRouter()
const loading = ref(false)

const emptyOverview = {
  studentCount: 0,
  classCount: 0,
  courseCount: 0,
  scoreCount: 0,
  avgScore: 0,
  passRate: 0,
  admissionTrend: [],
  genderDist: [],
  majorDist: [],
  statusDist: [],
  scoreDistribution: [],
  topStudents: [],
  recentLogs: []
}

const overview = ref({ ...emptyOverview })

const today = computed(() => {
  const now = new Date()
  const week = ['日', '一', '二', '三', '四', '五', '六'][now.getDay()]
  return `${now.getFullYear()} 年 ${now.getMonth() + 1} 月 ${now.getDate()} 日 星期${week}`
})

const perClass = computed(() => {
  if (!overview.value.classCount) return 0
  return Math.round(overview.value.studentCount / overview.value.classCount)
})

const statusPercent = (amount) => {
  const total = overview.value.studentCount || 1
  return Math.round((amount / total) * 100)
}

const trendOption = computed(() => {
  const list = overview.value.admissionTrend || []
  return {
    color: ['#2f6fed'],
    tooltip: { trigger: 'axis' },
    grid: { left: 6, right: 16, top: 30, bottom: 4, containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: list.map((item) => item.name),
      axisLine: { lineStyle: { color: '#e3eaf5' } },
      axisTick: { show: false },
      axisLabel: { color: '#8494a8', fontSize: 11 }
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: '#eef3fa' } },
      axisLabel: { color: '#8494a8', fontSize: 11 }
    },
    series: [
      {
        name: '入学人数',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 8,
        data: list.map((item) => item.amount),
        lineStyle: { width: 3 },
        itemStyle: { color: '#2f6fed', borderColor: '#fff', borderWidth: 2 },
        areaStyle: { color: 'rgba(47,111,237,0.10)' }
      }
    ]
  }
})

const majorOption = computed(() => {
  const list = overview.value.majorDist || []
  return {
    color: ['#2f6fed', '#5b95ff', '#8ab4ff', '#b9d2ff', '#16a34a', '#f59e0b', '#8b5cf6'],
    tooltip: { trigger: 'item', formatter: '{b}<br/>{c} 人（{d}%）' },
    legend: {
      bottom: 0,
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      textStyle: { color: '#7f8fa6', fontSize: 11 }
    },
    series: [
      {
        type: 'pie',
        radius: ['44%', '68%'],
        center: ['50%', '44%'],
        avoidLabelOverlap: true,
        itemStyle: { borderColor: '#fff', borderWidth: 2, borderRadius: 6 },
        label: { show: false },
        emphasis: { label: { show: true, fontSize: 13, fontWeight: 600, formatter: '{b}\n{d}%' } },
        data: list.map((item) => ({ name: item.name, value: item.amount }))
      }
    ]
  }
})

const scoreOption = computed(() => {
  const list = overview.value.scoreDistribution || []
  const colors = ['#16a34a', '#2f6fed', '#5b95ff', '#f59e0b', '#ef4444']
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 4, right: 10, top: 26, bottom: 2, containLabel: true },
    xAxis: {
      type: 'category',
      data: list.map((item) => item.label),
      axisLine: { lineStyle: { color: '#e3eaf5' } },
      axisTick: { show: false },
      axisLabel: { color: '#8494a8', fontSize: 11 }
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: '#eef3fa' } },
      axisLabel: { color: '#8494a8', fontSize: 11 }
    },
    series: [
      {
        type: 'bar',
        barWidth: 22,
        data: list.map((item, index) => ({
          value: item.total,
          itemStyle: { color: colors[index] || '#2f6fed', borderRadius: [6, 6, 0, 0] }
        })),
        label: { show: true, position: 'top', color: '#62748c', fontSize: 11 }
      }
    ]
  }
})

const genderOption = computed(() => {
  const list = overview.value.genderDist || []
  return {
    color: ['#2f6fed', '#f472b6'],
    tooltip: { trigger: 'item', formatter: '{b}：{c} 人（{d}%）' },
    legend: { bottom: 0, icon: 'circle', itemWidth: 8, itemHeight: 8, textStyle: { color: '#7f8fa6', fontSize: 11 } },
    series: [
      {
        type: 'pie',
        radius: ['50%', '72%'],
        center: ['50%', '46%'],
        itemStyle: { borderColor: '#fff', borderWidth: 3 },
        label: { show: true, formatter: '{d}%', color: '#62748c', fontSize: 12, fontWeight: 600 },
        labelLine: { length: 8, length2: 6 },
        data: list.map((item) => ({ name: item.name, value: item.amount }))
      }
    ]
  }
})

const shortTime = (value) => {
  const text = formatDateTime(value)
  return text.length > 11 ? text.slice(5) : text
}

const goStudents = () => router.push('/students')
const goScores = () => router.push('/scores')
const goLogs = () => router.push('/logs')

async function load() {
  loading.value = true
  try {
    const result = await dashboardApi.overview()
    overview.value = { ...emptyOverview, ...result.data }
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>
