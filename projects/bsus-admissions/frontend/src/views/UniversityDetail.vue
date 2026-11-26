<template>
  <div v-loading="loading" class="detail-page">
    <div v-if="uni" class="hero">
      <div class="hero-bg"></div>
      <div class="hero-inner">
        <div class="logo">{{ uni.name?.slice(0, 1) }}</div>
        <div class="hero-main">
          <div class="hero-title">
            {{ uni.name }}
            <el-tag v-if="uni.level" :type="levelType(uni.level)" effect="dark" size="small">{{ uni.level }}</el-tag>
            <el-tag v-if="uni.isDoubleFirst === 1" type="warning" effect="dark" size="small">双一流</el-tag>
          </div>
          <div class="hero-meta">
            <span><el-icon><Location /></el-icon>{{ uni.province }} · {{ uni.city }}</span>
            <span><el-icon><Collection /></el-icon>{{ uni.type }}</span>
            <span v-if="uni.website">
              <el-icon><Link /></el-icon>
              <a :href="uni.website" target="_blank" rel="noopener">{{ uni.website }}</a>
            </span>
          </div>
          <div class="hero-intro">{{ uni.intro }}</div>
        </div>
        <el-button class="back-btn" @click="$router.back()">返回</el-button>
      </div>
    </div>

    <div class="panel">
      <el-tabs v-model="tab">
        <el-tab-pane label="历年分数线" name="score">
          <div class="score-toolbar">
            <el-select v-model="province" size="small" style="width: 130px" @change="reloadProfile">
              <el-option v-for="p in provinceList" :key="p" :label="p" :value="p" />
            </el-select>
            <el-radio-group v-model="scoreFilter" size="small">
              <el-radio-button value="all">全部</el-radio-button>
              <el-radio-button value="college">院校投档线</el-radio-button>
              <el-radio-button value="major">专业分数线</el-radio-button>
            </el-radio-group>
            <span class="muted">共 {{ filteredScores.length }} 条 · 专业线 {{ majorScoreCount }} 条</span>
          </div>
          <Chart v-if="collegeScores.length" :option="trendOption" height="260px" />
          <el-table :data="filteredScores" border stripe size="default" style="margin-top: 8px" max-height="520">
            <el-table-column prop="year" label="年份" width="80" sortable />
            <el-table-column label="类别" width="110">
              <template #default="{ row }">
                <el-tag v-if="row.majorId" type="primary" size="small" effect="light">专业线</el-tag>
                <el-tag v-else type="info" size="small" effect="plain">院校投档线</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="专业" min-width="170">
              <template #default="{ row }">
                <span v-if="row.majorId">{{ row.majorName }}</span>
                <span v-else class="muted">— 全校最低投档 —</span>
              </template>
            </el-table-column>
            <el-table-column prop="batch" label="批次" width="90" />
            <el-table-column prop="subjectGroup" label="科类" width="80" />
            <el-table-column prop="minScore" label="最低分" width="85" sortable />
            <el-table-column prop="avgScore" label="平均分" width="85" />
            <el-table-column prop="minRank" label="最低位次" width="100" />
            <el-table-column prop="planNum" label="计划数" width="80" />
          </el-table>
          <el-empty v-if="!filteredScores.length" description="暂无分数线数据" />
        </el-tab-pane>

        <el-tab-pane :label="`专业设置 (${majors.length})`" name="major">
          <el-table :data="majors" border stripe size="default" max-height="640">
            <el-table-column type="expand">
              <template #default="{ row }">
                <div class="major-detail">
                  <div><b>专业简介：</b>{{ row.intro || '暂未录入专业简介' }}</div>
                  <div><b>选科要求：</b>{{ row.subjectRequire || '不限' }}　<b>学制：</b>{{ row.duration || '四年' }}　<b>授予学位：</b>{{ row.degree || '—' }}</div>
                  <div><b>学费：</b>{{ row.tuition ? row.tuition + ' 元/年' : '—' }}　<b>招生计划：</b>{{ row.planCount || '—' }} 人</div>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="majorName" label="专业名称" min-width="170" />
            <el-table-column prop="category" label="门类" width="90" />
            <el-table-column prop="subjectRequire" label="选科要求" width="140" />
            <el-table-column prop="degree" label="授予学位" width="120" />
            <el-table-column prop="duration" label="学制" width="80" />
            <el-table-column prop="tuition" label="学费" width="90" />
            <el-table-column prop="planCount" label="计划数" width="90" />
            <el-table-column label="标记" width="110">
              <template #default="{ row }">
                <el-tag v-if="row.isNew === 1" type="success" size="small">新增</el-tag>
                <el-tag v-if="row.isStopped === 1" type="danger" size="small" style="margin-left: 4px">停招</el-tag>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!majors.length" description="暂未录入专业" />
        </el-tab-pane>

        <el-tab-pane :label="`宿舍条件 (${dorms.length})`" name="dorm">
          <div class="dorm-tip">
            <el-icon><InfoFilled /></el-icon>
            以下为学校常见房型示意图，实际宿舍由学校统一分配；管理员可在「宿舍管理」中上传实景照片。
          </div>
          <el-row :gutter="14">
            <el-col :xs="24" :sm="12" :md="12" v-for="d in dorms" :key="d.id">
              <div class="dorm-card">
                <div class="dorm-gallery">
                  <el-image v-if="d.imageList?.length" :src="d.imageList[0]"
                            :preview-src-list="d.imageList" :initial-index="0" fit="cover"
                            class="dorm-img" preview-teleported hide-on-click-modal />
                  <div v-else class="dorm-img empty">
                    <el-icon :size="26"><Picture /></el-icon>
                    <span>暂无图片</span>
                  </div>
                  <span v-if="d.imageList?.length > 1" class="img-count">
                    <el-icon><Camera /></el-icon>{{ d.imageList.length }} 张
                  </span>
                </div>
                <div class="dorm-body">
                  <div class="dorm-title">
                    {{ d.roomType }}
                    <span class="dorm-price">￥{{ d.price ?? '-' }}/年</span>
                  </div>
                  <div class="dorm-sub">{{ d.campus }} · {{ d.bedCount }} 人间</div>
                  <div class="dorm-tags">
                    <el-tag v-for="f in d.facilityList" :key="f" size="small" effect="plain" type="info">{{ f }}</el-tag>
                  </div>
                  <div class="dorm-desc">{{ d.description }}</div>
                </div>
              </div>
            </el-col>
          </el-row>
          <el-empty v-if="!dorms.length" description="暂无宿舍信息" />
        </el-tab-pane>
        <el-tab-pane label="招生简章" name="brochure">
          <div v-for="b in brochures" :key="b.id" class="brochure">
            <div class="brochure-head">
              <b>{{ b.title }}</b>
              <el-tag size="small" effect="plain">{{ b.year }} 年</el-tag>
            </div>
            <div class="brochure-summary">{{ b.summary }}</div>
          </div>
          <el-empty v-if="!brochures.length" description="暂未上传招生简章" />
        </el-tab-pane>

        <el-tab-pane label="联系方式 / 招生计划" name="contact">
          <el-descriptions :column="2" border size="small" style="margin-bottom: 16px">
            <el-descriptions-item label="招生办电话">{{ contact?.phone || '—' }}</el-descriptions-item>
            <el-descriptions-item label="电子邮箱">{{ contact?.email || '—' }}</el-descriptions-item>
            <el-descriptions-item label="通讯地址">{{ contact?.address || '—' }}</el-descriptions-item>
            <el-descriptions-item label="邮政编码">{{ contact?.postcode || '—' }}</el-descriptions-item>
          </el-descriptions>
          <el-table :data="plans" border stripe size="small">
            <el-table-column prop="province" label="省份" width="120" />
            <el-table-column prop="year" label="年份" width="100" />
            <el-table-column prop="subjectGroup" label="科类" width="110" />
            <el-table-column prop="planNum" label="招生计划" width="120" />
            <el-table-column prop="tuition" label="学费" width="120" />
          </el-table>
          <el-empty v-if="!plans.length" description="暂无招生计划" />
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { universityProfile } from '../api'
import Chart from '../components/Chart.vue'

const route = useRoute()
const loading = ref(false)
const tab = ref('score')
const uni = ref(null)
const dorms = ref([])
const majors = ref([])
const scoreRows = ref([])
const province = ref('浙江')
const provinceList = ref(['浙江'])
const scoreFilter = ref('all')
const brochures = ref([])
const contact = ref(null)
const plans = ref([])

const loadingData = async () => {
  loading.value = true
  try {
    const res = await universityProfile(route.params.id, province.value)
    provinceList.value = res.data.provinces || ['浙江']
    scoreRows.value = res.data.scores || []
    uni.value = res.data.university
    dorms.value = res.data.dorms || []
    majors.value = res.data.majors || []
    brochures.value = res.data.brochures || []
    contact.value = res.data.contact || null
    plans.value = res.data.plans || []
  } finally {
    loading.value = false
  }
}

const collegeScores = computed(() => scoreRows.value.filter((r) => !r.majorId))
const majorScoreCount = computed(() => scoreRows.value.filter((r) => r.majorId).length)
const filteredScores = computed(() => {
  let list = scoreRows.value
  if (scoreFilter.value === 'college') list = list.filter((r) => !r.majorId)
  if (scoreFilter.value === 'major') list = list.filter((r) => r.majorId)
  return [...list].sort((a, b) => (b.year - a.year) || (a.majorId ? 1 : -1))
})

async function reloadProfile() {
  await loadingData()
}

const levelType = (l) => (l === '985' || l === '211' ? 'danger' : l === '双一流' ? 'warning' : 'info')

const trendOption = computed(() => {
  const byYear = {}
  // 只看物理类，避免不同科类的分数混在一条线上
  scoreRows.value.filter((r) => !r.subjectGroup || r.subjectGroup === '物理类').forEach((r) => {
    if (!r.year) return
    const cur = byYear[r.year] || { min: r.minScore, avg: r.avgScore, rank: r.minRank }
    if (r.minScore != null) cur.min = Math.min(cur.min ?? r.minScore, r.minScore)
    if (r.minRank != null) cur.rank = Math.min(cur.rank ?? r.minRank, r.minRank)
    byYear[r.year] = cur
  })
  const list = Object.keys(byYear).sort()
  return {
    grid: { left: 56, right: 60, top: 40, bottom: 34 },
    tooltip: { trigger: 'axis' },
    legend: { top: 6, textStyle: { color: '#5b6678' } },
    xAxis: {
      type: 'category', data: list.map((y) => `${y}年`),
      axisLine: { lineStyle: { color: '#dfe4ee' } }, axisLabel: { color: '#7a8699' }
    },
    yAxis: [
      { type: 'value', name: '分数', scale: true, splitLine: { lineStyle: { color: '#f0f3f8' } }, axisLabel: { color: '#7a8699' } },
      { type: 'value', name: '位次', scale: true, inverse: true, splitLine: { show: false }, axisLabel: { color: '#7a8699' } }
    ],
    series: [
      {
        name: '最低分', type: 'line', smooth: true, symbolSize: 7,
        data: list.map((y) => byYear[y].min),
        itemStyle: { color: '#4f6ef7' }, lineStyle: { width: 3 }
      },
      {
        name: '最低位次', type: 'line', smooth: true, symbolSize: 7, yAxisIndex: 1,
        data: list.map((y) => byYear[y].rank),
        itemStyle: { color: '#ff9f43' }, lineStyle: { width: 3, type: 'dashed' }
      }
    ]
  }
})

watch(() => route.params.id, loadingData)
onMounted(loadingData)
</script>

<style scoped>
.detail-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.hero {
  position: relative;
  border-radius: 14px;
  overflow: hidden;
  color: #fff;
}

.hero-bg {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(700px 260px at 90% -30%, rgba(124, 92, 255, 0.8), transparent 60%),
    linear-gradient(120deg, #1d2b53, #2f3f7a 55%, #43336e);
}

.hero-inner {
  position: relative;
  display: flex;
  gap: 18px;
  padding: 26px 30px;
  align-items: flex-start;
}

.logo {
  width: 64px;
  height: 64px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.25);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
  font-weight: 700;
  flex: none;
}

.hero-main {
  flex: 1;
  min-width: 0;
}

.hero-title {
  font-size: 24px;
  font-weight: 700;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.hero-meta {
  display: flex;
  gap: 16px;
  margin: 10px 0 8px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.78);
  flex-wrap: wrap;
}

.hero-meta span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.hero-meta a {
  color: #ffd04b;
  text-decoration: none;
}

.hero-intro {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.72);
  max-width: 760px;
  line-height: 1.7;
}

.back-btn {
  background: rgba(255, 255, 255, 0.9);
  border: none;
  color: #2b3a67;
  flex: none;
}

.panel {
  background: #fff;
  border-radius: 12px;
  padding: 10px 18px 18px;
  box-shadow: 0 2px 10px rgba(31, 45, 61, 0.05);
}

.score-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 8px;
}

.major-detail {
  padding: 8px 16px 12px 48px;
  font-size: 13px;
  line-height: 2;
  color: var(--text-2);
}

.major-detail b {
  color: var(--text);
}

.dorm-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  background: #eef2ff;
  color: #5468b8;
  border-radius: 8px;
  padding: 10px 14px;
  font-size: 13px;
  margin-bottom: 14px;
}

.dorm-card {
  background: #fff;
  border: 1px solid #eef1f6;
  border-radius: 12px;
  overflow: hidden;
  margin-bottom: 14px;
  transition: box-shadow 0.2s;
}

.dorm-card:hover {
  box-shadow: 0 8px 22px rgba(31, 45, 61, 0.1);
}

.dorm-gallery {
  position: relative;
}

.dorm-img {
  width: 100%;
  height: 210px;
  display: block;
}

.dorm-img.empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  background: #f5f7fb;
  color: #a7b1c2;
  font-size: 12px;
}

.img-count {
  position: absolute;
  right: 10px;
  bottom: 10px;
  background: rgba(0, 0, 0, 0.55);
  color: #fff;
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.dorm-body {
  padding: 12px 14px 14px;
}

.dorm-title {
  font-size: 15px;
  font-weight: 600;
  color: #25324a;
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.dorm-price {
  font-size: 13px;
  color: #ff7a45;
  font-weight: 600;
}

.dorm-sub {
  font-size: 12px;
  color: #9aa5b5;
  margin-top: 2px;
}

.dorm-tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  margin: 8px 0;
}

.dorm-desc {
  font-size: 12px;
  color: #6b7788;
  line-height: 1.7;
}
</style>
