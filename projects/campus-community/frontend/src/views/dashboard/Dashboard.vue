<template>
  <div class="page-container" v-loading="loading">
    <div
      v-motion
      :initial="{ opacity: 0, y: -20 }"
      :enter="{ opacity: 1, y: 0, transition: { duration: 500 } }"
      class="mb-6"
    >
      <h1 class="text-2xl font-bold gradient-text">工作台</h1>
      <p class="text-gray-500 dark:text-gray-400 mt-1">欢迎回来，{{ authStore.user?.nickname }}！这是今日社区数据概览</p>
    </div>

    <div class="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4 mb-6">
      <div
        v-for="(card, i) in statCards"
        :key="card.title"
        v-motion
        :initial="{ opacity: 0, y: 20 }"
        :enter="{ opacity: 1, y: 0, transition: { delay: i * 80, duration: 400 } }"
        class="stat-card glass-card p-5 relative overflow-hidden"
      >
        <div class="absolute top-0 right-0 w-24 h-24 rounded-full opacity-20 -translate-y-1/2 translate-x-1/4" :class="card.bg" />
        <div class="flex items-center justify-between">
          <div>
            <p class="text-sm text-gray-500 dark:text-gray-400">{{ card.title }}</p>
            <p class="text-3xl font-bold mt-1">{{ formatNumber(card.value) }}</p>
            <p class="text-xs mt-2" :class="card.trend >= 0 ? 'text-green-500' : 'text-red-500'">
              {{ card.trend >= 0 ? '↑' : '↓' }} {{ Math.abs(card.trend) }}% 较昨日
            </p>
          </div>
          <div class="w-12 h-12 rounded-xl flex items-center justify-center text-white text-xl" :class="card.bg">
            <el-icon :size="24"><component :is="card.icon" /></el-icon>
          </div>
        </div>
      </div>
    </div>

    <div class="grid grid-cols-1 lg:grid-cols-3 gap-4 mb-6">
      <div
        v-motion
        :initial="{ opacity: 0, x: -20 }"
        :enter="{ opacity: 1, x: 0, transition: { delay: 200, duration: 500 } }"
        class="glass-card p-5 lg:col-span-2 min-h-0"
      >
        <h3 class="font-semibold mb-4 flex items-center gap-2">
          <el-icon class="text-indigo-500"><TrendCharts /></el-icon>
          用户与帖子趋势
        </h3>
        <div v-if="lineOption" class="chart-box">
          <v-chart :option="lineOption" autoresize />
        </div>
        <el-empty v-else description="暂无趋势数据" :image-size="80" />
      </div>

      <div
        v-motion
        :initial="{ opacity: 0, x: 20 }"
        :enter="{ opacity: 1, x: 0, transition: { delay: 300, duration: 500 } }"
        class="glass-card p-5 min-h-0"
      >
        <h3 class="font-semibold mb-4 flex items-center gap-2">
          <el-icon class="text-pink-500"><PieChart /></el-icon>
          建议状态分布
        </h3>
        <div v-if="pieOption" class="chart-box">
          <v-chart :option="pieOption" autoresize />
        </div>
        <el-empty v-else description="暂无分布数据" :image-size="80" />
      </div>
    </div>

    <div class="grid grid-cols-1 lg:grid-cols-2 gap-4">
      <div
        v-motion
        :initial="{ opacity: 0, y: 20 }"
        :enter="{ opacity: 1, y: 0, transition: { delay: 400, duration: 500 } }"
        class="glass-card p-5"
      >
        <h3 class="font-semibold mb-4 flex items-center gap-2">
          <el-icon class="text-orange-500"><HotWater /></el-icon>
          热门帖子
        </h3>
        <div v-if="data?.hotPosts?.length" class="space-y-3">
          <div
            v-for="(post, i) in data.hotPosts"
            :key="i"
            class="flex items-center gap-3 p-3 rounded-xl hover:bg-indigo-50/50 dark:hover:bg-indigo-900/20 transition-colors cursor-pointer"
            @click="goPost(post)"
          >
            <span class="w-7 h-7 rounded-lg flex items-center justify-center text-sm font-bold text-white" :class="rankColor(i)">
              {{ i + 1 }}
            </span>
            <div class="flex-1 min-w-0">
              <p class="font-medium truncate">{{ post.title || '无标题' }}</p>
              <p class="text-xs text-gray-400 mt-0.5">
                {{ post.authorName || '匿名' }} · {{ formatNumber(Number(post.viewCount) || 0) }} 浏览
              </p>
            </div>
          </div>
        </div>
        <el-empty v-else description="暂无热门帖子" :image-size="80" />
      </div>

      <div
        v-motion
        :initial="{ opacity: 0, y: 20 }"
        :enter="{ opacity: 1, y: 0, transition: { delay: 500, duration: 500 } }"
        class="glass-card p-5"
      >
        <h3 class="font-semibold mb-4 flex items-center gap-2">
          <el-icon class="text-green-500"><Clock /></el-icon>
          最近动态
        </h3>
        <el-timeline v-if="data?.recentActivities?.length">
          <el-timeline-item
            v-for="(act, i) in data.recentActivities"
            :key="i"
            :timestamp="formatTime(act.time)"
            placement="top"
            :type="i === 0 ? 'primary' : undefined"
          >
            <span class="font-medium">{{ act.user }}</span>
            <span class="text-gray-500"> {{ act.operation }}</span>
          </el-timeline-item>
        </el-timeline>
        <el-empty v-else description="暂无动态" :image-size="80" />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { User, Document, EditPen, Message, TrendCharts, PieChart, HotWater, Clock } from '@element-plus/icons-vue'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { LineChart, PieChart as EchartsPieChart } from 'echarts/charts'
import { TitleComponent, TooltipComponent, LegendComponent, GridComponent } from 'echarts/components'
import VChart from 'vue-echarts'
import { getStatistics } from '@/api/dashboard'
import { useAuthStore } from '@/stores/auth'
import { formatTime, formatNumber } from '@/utils/format'
import type { DashboardData } from '@/types'

use([CanvasRenderer, LineChart, EchartsPieChart, TitleComponent, TooltipComponent, LegendComponent, GridComponent])

const router = useRouter()
const authStore = useAuthStore()
const loading = ref(false)
const data = ref<DashboardData | null>(null)

const statCards = computed(() => {
  const d = data.value
  return [
    { title: '今日活跃用户', value: d?.todayUsers ?? 0, trend: d?.userTrend ?? 0, icon: User, bg: 'bg-indigo-500' },
    { title: '今日新帖', value: d?.todayPosts ?? 0, trend: d?.postTrend ?? 0, icon: Document, bg: 'bg-purple-500' },
    { title: '待处理建议', value: d?.pendingSuggestions ?? 0, trend: d?.suggestionTrend ?? 0, icon: EditPen, bg: 'bg-pink-500' },
    { title: '未读消息', value: d?.unreadMessages ?? 0, trend: d?.messageTrend ?? 0, icon: Message, bg: 'bg-amber-500' },
  ]
})

const lineOption = computed(() => {
  const trends = data.value?.userTrends
  if (!trends?.length) return null
  return {
    tooltip: { trigger: 'axis' },
    legend: { data: ['用户', '帖子'], bottom: 0 },
    grid: { left: '3%', right: '4%', bottom: '15%', top: '10%', containLabel: true },
    xAxis: { type: 'category', data: trends.map((t) => t.date), boundaryGap: false },
    yAxis: { type: 'value', minInterval: 1, splitNumber: 5 },
    series: [
      {
        name: '用户',
        type: 'line',
        smooth: true,
        data: trends.map((t) => t.users),
        areaStyle: { color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [
          { offset: 0, color: 'rgba(99,102,241,0.3)' },
          { offset: 1, color: 'rgba(99,102,241,0.02)' },
        ]}},
        lineStyle: { color: '#6366f1', width: 2 },
        itemStyle: { color: '#6366f1' },
      },
      {
        name: '帖子',
        type: 'line',
        smooth: true,
        data: trends.map((t) => t.posts),
        areaStyle: { color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [
          { offset: 0, color: 'rgba(168,85,247,0.3)' },
          { offset: 1, color: 'rgba(168,85,247,0.02)' },
        ]}},
        lineStyle: { color: '#a855f7', width: 2 },
        itemStyle: { color: '#a855f7' },
      },
    ],
  }
})

const pieOption = computed(() => {
  const status = data.value?.suggestionStatus
  if (!status?.length) return null
  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0 },
    color: ['#f59e0b', '#6366f1', '#10b981', '#ef4444', '#94a3b8'],
    series: [{
      type: 'pie',
      radius: ['40%', '70%'],
      center: ['50%', '45%'],
      itemStyle: { borderRadius: 8, borderColor: '#fff', borderWidth: 2 },
      label: { show: false },
      emphasis: { label: { show: true, fontSize: 14, fontWeight: 'bold' } },
      data: status,
    }],
  }
})

function rankColor(i: number) {
  return ['bg-red-500', 'bg-orange-500', 'bg-amber-500'][i] || 'bg-gray-400'
}

function goPost(post: Record<string, unknown>) {
  if (post.id) router.push(`/forum/${post.id}`)
}

async function loadData() {
  loading.value = true
  try {
    const res = await getStatistics()
    data.value = res.data
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.chart-box {
  height: 288px;
  min-height: 288px;
  max-height: 288px;
  width: 100%;
  overflow: hidden;
  position: relative;
}

.chart-box :deep(> div) {
  height: 100% !important;
  width: 100% !important;
}
</style>
