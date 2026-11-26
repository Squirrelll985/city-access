<template>
  <div v-loading="loading" class="dashboard">
    <!-- 顶部横幅 -->
    <section class="hero">
      <div class="hero-bg"></div>
      <div class="hero-inner">
        <div class="hero-left">
          <div class="hero-tag">2026 高考志愿填报辅助系统</div>
          <h2>Hi，{{ me?.realName || '同学' }}，今天想看看哪所学校？</h2>
          <p>查院校 · 看位次 · 比分数线 · 看宿舍，只做辅助决策，不替代你和家人的判断。</p>
          <div class="hero-search">
            <el-input v-model="searchKey" size="large" placeholder="输入院校名称，如：浙江大学"
                      clearable @keyup.enter="doSearch">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-button type="primary" size="large" @click="doSearch">搜索院校</el-button>
          </div>
          <div class="hero-quick">
            <span class="quick-item" @click="$router.push('/rank')">一分一段换算 <el-icon><ArrowRight /></el-icon></span>
            <span class="quick-item" @click="$router.push('/score-query')">历年分数线 <el-icon><ArrowRight /></el-icon></span>
            <span class="quick-item" @click="$router.push('/university')">院校查询 <el-icon><ArrowRight /></el-icon></span>
          </div>
        </div>
        <div class="hero-right">
          <div class="hero-card" v-if="!isAdmin">
            <div class="hero-card-title">我的高考信息</div>
            <div class="hero-score">{{ me?.score ?? '--' }}<span>分</span></div>
            <div class="hero-rank">全省位次 {{ me?.rankNo ?? '--' }}</div>
            <div class="hero-meta">
              <span>{{ me?.province || '未填省份' }}</span>
              <span>{{ me?.subjects || '未填选科' }}</span>
            </div>
            <el-button class="hero-btn" @click="$router.push('/profile')">完善信息</el-button>
          </div>
          <div class="hero-card" v-else>
            <div class="hero-card-title">数据维护概览</div>
            <div class="hero-score">{{ summary.universityCount ?? 0 }}<span>所院校</span></div>
            <div class="hero-rank">共 {{ summary.majorCount ?? 0 }} 个专业 · {{ summary.scoreRecordCount ?? 0 }} 条分数线</div>
            <div class="hero-meta">
              <span>一分一段 {{ summary.scoreRankCount ?? 0 }} 条</span>
              <span>待处理反馈 {{ summary.pendingFeedback ?? 0 }}</span>
            </div>
            <el-button class="hero-btn" @click="$router.push('/data/university')">进入数据维护</el-button>
          </div>
        </div>
      </div>
    </section>

    <!-- 数据概览 -->
    <el-row :gutter="14" class="stat-row">
      <el-col :xs="12" :sm="6" v-for="card in cards" :key="card.label">
        <div class="stat" :style="{ background: card.bg }">
          <div class="stat-top">
            <el-icon :size="20"><component :is="card.icon" /></el-icon>
            <span>{{ card.label }}</span>
          </div>
          <div class="stat-value">{{ card.value }}</div>
          <div class="stat-foot">{{ card.foot }}</div>
        </div>
      </el-col>
    </el-row>

    <!-- 图表 -->
    <el-row :gutter="14">
      <el-col :xs="24" :md="16">
        <div class="panel">
          <div class="panel-head">
            <span class="panel-title">各年平均最低分趋势</span>
            <span class="panel-sub">按年份统计全部院校在浙江的最低投档分</span>
          </div>
          <Chart :option="trendOption" height="300px" />
        </div>
      </el-col>
      <el-col :xs="24" :md="8">
        <div class="panel">
          <div class="panel-head">
            <span class="panel-title">院校层次分布</span>
            <span class="panel-sub">共 {{ summary.universityCount || 0 }} 所</span>
          </div>
          <Chart :option="levelOption" height="300px" />
        </div>
      </el-col>
    </el-row>

    <!-- 热门院校 + 资讯 -->
    <el-row :gutter="14">
      <el-col :xs="24" :md="14">
        <div class="panel">
          <div class="panel-head">
            <span class="panel-title">2025 年热门院校</span>
            <span class="panel-sub">按最低投档分排序（示例数据）</span>
          </div>
          <div class="hot-list">
            <div v-for="(u, i) in summary.hotUniversities || []" :key="u.universityId" class="hot-item"
                 @click="goDetail(u.universityId)">
              <div class="hot-rank" :class="`rank-${i + 1}`">{{ i + 1 }}</div>
              <div class="hot-main">
                <div class="hot-name">
                  {{ u.name }}
                  <el-tag v-if="u.level" size="small" :type="levelType(u.level)" effect="plain">
                    {{ u.level }}
                  </el-tag>
                </div>
                <div class="hot-meta">{{ u.province }} · 招生计划 {{ u.planNum ?? '-' }} 人 · 位次 {{ u.minRank ?? '-' }}</div>
              </div>
              <div class="hot-score">{{ u.minScore }}<span>分</span></div>
            </div>
            <el-empty v-if="!(summary.hotUniversities || []).length" description="暂无数据" :image-size="70" />
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :md="10">
        <div class="panel">
          <div class="panel-head">
            <span class="panel-title">最新资讯</span>
            <el-button link type="primary" @click="$router.push('/info')">查看全部</el-button>
          </div>
          <div class="news-list">
            <div v-for="a in articles" :key="a.id" class="news-item">
              <el-tag :type="categoryType(a.category)" size="small" effect="light">
                {{ categoryText(a.category) }}
              </el-tag>
              <span class="news-title">{{ a.title }}</span>
              <span class="news-time">{{ (a.publishTime || '').slice(0, 10) }}</span>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <div class="next-tip">
      <el-icon><InfoFilled /></el-icon>
      智能推荐、志愿风险评估、职业测评、模拟填报等模块将在下一阶段上线，数据库表已预留。
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getSummary } from '../api'
import { isAdmin, userStore } from '../store/user'
import Chart from '../components/Chart.vue'

const router = useRouter()
const loading = ref(false)
const summary = ref({})
const articles = ref([])
const searchKey = ref('')

const me = computed(() => summary.value.currentUser || userStore.user)

const cards = computed(() => [
  {
    label: '院校总数', value: summary.value.universityCount ?? 0, icon: 'School',
    bg: 'linear-gradient(135deg,#4f6ef7,#7c5cff)', foot: '覆盖本科与专科'
  },
  {
    label: '专业总数', value: summary.value.majorCount ?? 0, icon: 'Reading',
    bg: 'linear-gradient(135deg,#12b886,#37d39a)', foot: '含新增 / 停招标记'
  },
  {
    label: '分数线记录', value: summary.value.scoreRecordCount ?? 0, icon: 'TrendCharts',
    bg: 'linear-gradient(135deg,#ff9f43,#ffc078)', foot: '2022—2025 年'
  },
  {
    label: '一分一段记录', value: summary.value.scoreRankCount ?? 0, icon: 'DataLine',
    bg: 'linear-gradient(135deg,#5c7cfa,#8fa4ff)', foot: '浙江物理类 / 历史类'
  }
])

const trendOption = computed(() => {
  const list = summary.value.scoreTrend || []
  return {
    grid: { left: 52, right: 24, top: 36, bottom: 32 },
    tooltip: { trigger: 'axis' },
    xAxis: {
      type: 'category',
      data: list.map((i) => `${i.year}年`),
      axisLine: { lineStyle: { color: '#dfe4ee' } },
      axisLabel: { color: '#7a8699' }
    },
    yAxis: {
      type: 'value',
      name: '平均分',
      scale: true,
      splitLine: { lineStyle: { color: '#f0f3f8' } },
      axisLabel: { color: '#7a8699' }
    },
    series: [
      {
        name: '平均最低分',
        type: 'line',
        smooth: true,
        symbolSize: 8,
        data: list.map((i) => i.avgMinScore),
        itemStyle: { color: '#4f6ef7' },
        lineStyle: { width: 3, color: '#4f6ef7' },
        areaStyle: {
          color: {
            type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(79,110,247,0.28)' },
              { offset: 1, color: 'rgba(79,110,247,0.02)' }
            ]
          }
        }
      }
    ]
  }
})

const levelOption = computed(() => {
  const palette = ['#4f6ef7', '#7c5cff', '#12b886', '#ff9f43', '#5c7cfa', '#ff8787']
  return {
    tooltip: { trigger: 'item', formatter: '{b}：{c} 所（{d}%）' },
    legend: { bottom: 0, icon: 'circle', itemWidth: 8, itemHeight: 8, textStyle: { color: '#5b6678' } },
    series: [
      {
        type: 'pie',
        radius: ['46%', '68%'],
        center: ['50%', '44%'],
        avoidLabelOverlap: true,
        itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 6 },
        label: { show: false },
        data: (summary.value.levelDistribution || []).map((i, idx) => ({
          ...i,
          itemStyle: { color: palette[idx % palette.length] }
        }))
      }
    ]
  }
})

const categoryText = (c) => ({ POLICY: '政策', EMPLOYMENT: '就业', FRAUD: '反诈' }[c] || c)
const categoryType = (c) => ({ POLICY: 'primary', EMPLOYMENT: 'success', FRAUD: 'danger' }[c] || 'info')
const levelType = (l) => (l === '985' || l === '211' ? 'danger' : l === '双一流' ? 'warning' : 'info')

function doSearch() {
  router.push({ path: '/university', query: { keyword: searchKey.value || undefined } })
}

function goDetail(id) {
  router.push(`/college/${id}`)
}

onMounted(async () => {
  loading.value = true
  try {
    const res = await getSummary()
    summary.value = res.data || {}
    articles.value = res.data?.latestArticles || []
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

/* ---------------- 横幅 ---------------- */
.hero {
  position: relative;
  border-radius: 14px;
  overflow: hidden;
  color: #fff;
  background: #2b3a67;
}

.hero-bg {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(900px 320px at 88% -20%, rgba(124, 92, 255, 0.75), transparent 60%),
    radial-gradient(700px 300px at 10% 120%, rgba(79, 110, 247, 0.75), transparent 62%),
    linear-gradient(120deg, #1d2b53 0%, #2f3f7a 45%, #3b2f6e 100%);
}

.hero-inner {
  position: relative;
  display: flex;
  gap: 24px;
  padding: 30px 34px;
  align-items: center;
  flex-wrap: wrap;
}

.hero-left {
  flex: 1;
  min-width: 320px;
}

.hero-tag {
  display: inline-block;
  font-size: 12px;
  padding: 4px 10px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.16);
  letter-spacing: 1px;
  margin-bottom: 12px;
}

.hero-left h2 {
  margin: 0 0 8px;
  font-size: 24px;
  font-weight: 700;
}

.hero-left p {
  margin: 0 0 18px;
  color: rgba(255, 255, 255, 0.75);
  font-size: 13px;
}

.hero-search {
  display: flex;
  gap: 10px;
  max-width: 520px;
}

.hero-search :deep(.el-input__wrapper) {
  border-radius: 10px;
  box-shadow: none;
  padding: 4px 14px;
}

.hero-search .el-button {
  border-radius: 10px;
  background: #ffd04b;
  border-color: #ffd04b;
  color: #1d2b53;
  font-weight: 600;
}

.hero-quick {
  display: flex;
  gap: 18px;
  margin-top: 16px;
  flex-wrap: wrap;
}

.quick-item {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.82);
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  transition: color 0.2s;
}

.quick-item:hover {
  color: #ffd04b;
}

.hero-right {
  width: 240px;
}

.hero-card {
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.18);
  border-radius: 12px;
  padding: 18px;
  backdrop-filter: blur(6px);
}

.hero-card-title {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.72);
}

.hero-score {
  font-size: 40px;
  font-weight: 700;
  line-height: 1.1;
  margin-top: 6px;
}

.hero-score span {
  font-size: 14px;
  font-weight: 400;
  margin-left: 4px;
  color: rgba(255, 255, 255, 0.72);
}

.hero-rank {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.8);
  margin-top: 4px;
}

.hero-meta {
  display: flex;
  gap: 8px;
  margin: 12px 0;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.72);
  flex-wrap: wrap;
}

.hero-meta span {
  background: rgba(255, 255, 255, 0.12);
  padding: 2px 8px;
  border-radius: 6px;
}

.hero-btn {
  width: 100%;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.92);
  border: none;
  color: #2b3a67;
  font-weight: 600;
}

/* ---------------- 统计卡 ---------------- */
.stat {
  border-radius: 12px;
  padding: 18px 20px;
  color: #fff;
  height: 100%;
  box-shadow: 0 8px 20px rgba(31, 45, 61, 0.12);
}

.stat-top {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  opacity: 0.92;
}

.stat-value {
  font-size: 30px;
  font-weight: 700;
  margin: 8px 0 2px;
}

.stat-foot {
  font-size: 12px;
  opacity: 0.78;
}

/* ---------------- 面板 ---------------- */
.panel {
  background: #fff;
  border-radius: 12px;
  padding: 16px 18px 10px;
  height: 100%;
  box-shadow: 0 2px 10px rgba(31, 45, 61, 0.05);
}

.panel-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin-bottom: 6px;
}

.panel-title {
  font-size: 15px;
  font-weight: 600;
  color: #1f2d3d;
}

.panel-sub {
  font-size: 12px;
  color: #9aa5b5;
  margin-right: auto;
}

/* ---------------- 热门院校 ---------------- */
.hot-list {
  min-height: 120px;
}

.hot-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 8px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.2s;
}

.hot-item:hover {
  background: #f5f7fb;
}

.hot-rank {
  width: 24px;
  height: 24px;
  border-radius: 8px;
  background: #eef1f8;
  color: #8492ab;
  font-size: 12px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
}

.rank-1 { background: #ffe9c7; color: #d98600; }
.rank-2 { background: #e8ebf3; color: #6b7688; }
.rank-3 { background: #fbe3d4; color: #c96a2b; }

.hot-main {
  flex: 1;
  min-width: 0;
}

.hot-name {
  font-size: 14px;
  font-weight: 600;
  color: #25324a;
  display: flex;
  align-items: center;
  gap: 6px;
}

.hot-meta {
  font-size: 12px;
  color: #9aa5b5;
  margin-top: 2px;
}

.hot-score {
  font-size: 20px;
  font-weight: 700;
  color: #4f6ef7;
}

.hot-score span {
  font-size: 12px;
  color: #9aa5b5;
  margin-left: 2px;
}

/* ---------------- 资讯 ---------------- */
.news-list {
  display: flex;
  flex-direction: column;
}

.news-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 9px 0;
  border-bottom: 1px dashed #eef1f6;
}

.news-item:last-child {
  border-bottom: none;
}

.news-title {
  flex: 1;
  font-size: 13px;
  color: #3c4a63;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.news-time {
  font-size: 12px;
  color: #a7b1c2;
}

.next-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  background: #eef2ff;
  color: #5468b8;
  border-radius: 10px;
  padding: 12px 16px;
  font-size: 13px;
}
</style>
