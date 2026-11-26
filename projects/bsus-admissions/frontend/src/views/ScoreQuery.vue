<template>
  <div class="score-page">
    <div class="panel">
      <div class="panel-head">
        <span class="panel-title">历年录取分数线</span>
        <span class="panel-sub">各院校 2022—2025 年在浙江的投档最低分与位次（示例数据）</span>
      </div>

      <div class="filter-bar">
        <el-select v-model="query.universityId" placeholder="全部院校" clearable filterable
                   style="width: 220px" @change="onUniversityChange">
          <el-option v-for="u in universities" :key="u.id" :label="u.name" :value="u.id" />
        </el-select>
        <el-select v-model="query.year" placeholder="全部年份" clearable style="width: 130px" @change="reload">
          <el-option v-for="y in years" :key="y" :label="`${y} 年`" :value="y" />
        </el-select>
        <el-select v-model="query.subjectGroup" placeholder="科类" clearable style="width: 130px" @change="reload">
          <el-option label="物理类" value="物理类" />
          <el-option label="历史类" value="历史类" />
        </el-select>
        <el-button type="primary" @click="reload">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <div v-if="query.universityId" class="trend">
        <Chart :option="trendOption" height="260px" />
      </div>
    </div>

    <div class="panel">
      <div class="panel-head">
        <span class="panel-title">分数线明细</span>
        <span class="panel-sub">共 {{ total }} 条</span>
      </div>
      <el-table v-loading="loading" :data="rows" border stripe size="default">
        <el-table-column prop="year" label="年份" width="90" />
        <el-table-column prop="universityName" label="院校" min-width="170" show-overflow-tooltip>
          <template #default="{ row }">
            <el-link type="primary" :underline="false" @click="goDetail(row.universityId)">
              {{ row.universityName }}
            </el-link>
          </template>
        </el-table-column>
        <el-table-column label="专业" min-width="170" show-overflow-tooltip>
          <template #default="{ row }">{{ row.majorName || '（院校投档线）' }}</template>
        </el-table-column>
        <el-table-column prop="batch" label="批次" width="100" />
        <el-table-column prop="subjectGroup" label="科类" width="90" />
        <el-table-column prop="minScore" label="最低分" width="90" sortable />
        <el-table-column prop="avgScore" label="平均分" width="90" />
        <el-table-column prop="minRank" label="最低位次" width="110" />
        <el-table-column prop="planNum" label="计划数" width="90" />
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, sizes, prev, pager, next" :total="total"
                       v-model:current-page="query.current" v-model:page-size="query.size"
                       :page-sizes="[10, 20, 50]" @current-change="load" @size-change="load" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { pageScore, scoreTrend, scoreYears, universityOptions } from '../api'
import Chart from '../components/Chart.vue'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const universities = ref([])
const years = ref([])
const trendData = ref([])

const query = reactive({
  current: 1, size: 10, universityId: null, year: null, subjectGroup: '物理类'
})

async function load() {
  loading.value = true
  try {
    const res = await pageScore({ ...query })
    rows.value = res.data.records || []
    total.value = Number(res.data.total || 0)
  } finally {
    loading.value = false
  }
}

async function loadTrend() {
  if (!query.universityId) {
    trendData.value = []
    return
  }
  const res = await scoreTrend({ universityId: query.universityId, province: '浙江' })
  trendData.value = res.data || []
}

function reload() {
  query.current = 1
  load()
  loadTrend()
}

async function onUniversityChange(id) {
  if (id) {
    const res = await scoreTrend({ universityId: id, province: '浙江' })
    trendData.value = res.data || []
  } else {
    trendData.value = []
  }
  reload()
}

function reset() {
  query.universityId = null
  query.year = null
  query.subjectGroup = '物理类'
  trendData.value = []
  reload()
}

function goDetail(id) {
  router.push(`/college/${id}`)
}

const trendOption = computed(() => {
  // 图表只看物理类，避免和物理类 / 历史类混在一起
  const src = trendData.value.filter((r) => !r.subjectGroup || r.subjectGroup === '物理类')
  const byYear = {}
  src.forEach((r) => {
    if (!r.year) return
    const cur = byYear[r.year] || { min: r.minScore, rank: r.minRank }
    cur.min = Math.min(cur.min ?? r.minScore, r.minScore ?? cur.min)
    cur.rank = Math.min(cur.rank ?? r.minRank, r.minRank ?? cur.rank)
    byYear[r.year] = cur
  })
  const list = Object.keys(byYear).sort()
  return {
    grid: { left: 56, right: 60, top: 40, bottom: 34 },
    tooltip: { trigger: 'axis' },
    legend: { top: 6, textStyle: { color: '#5b6678' } },
    xAxis: {
      type: 'category',
      data: list.map((y) => `${y}年`),
      axisLine: { lineStyle: { color: '#dfe4ee' } },
      axisLabel: { color: '#7a8699' }
    },
    yAxis: [
      {
        type: 'value', name: '最低分', scale: true,
        splitLine: { lineStyle: { color: '#f0f3f8' } },
        axisLabel: { color: '#7a8699' }
      },
      {
        type: 'value', name: '位次', scale: true, inverse: true,
        splitLine: { show: false },
        axisLabel: { color: '#7a8699' }
      }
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

onMounted(async () => {
  const [uRes, yRes] = await Promise.all([universityOptions(), scoreYears()])
  universities.value = uRes.data || []
  years.value = yRes.data || []
  if (route.query.universityId) {
    query.universityId = Number(route.query.universityId)
    await onUniversityChange(query.universityId)
  } else {
    await load()
  }
})
</script>

<style scoped>
.score-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.panel {
  background: #fff;
  border-radius: 12px;
  padding: 16px 18px;
  box-shadow: 0 2px 10px rgba(31, 45, 61, 0.05);
}

.panel-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin-bottom: 12px;
}

.panel-title {
  font-size: 15px;
  font-weight: 600;
}

.panel-sub {
  font-size: 12px;
  color: #9aa5b5;
}

.filter-bar {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  align-items: center;
  margin-bottom: 10px;
}

.trend {
  border-top: 1px dashed #eef1f6;
  padding-top: 10px;
}

.pager {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}
</style>
