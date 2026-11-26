<template>
  <div class="rank-page">
    <div class="panel">
      <div class="panel-head">
        <span class="panel-title">一分一段表</span>
        <span class="panel-sub">按分数查累计人数（位次），支持浙江物理类 / 历史类</span>
      </div>

      <div class="filter-bar">
        <el-select v-model="query.province" placeholder="省份" style="width: 120px" @change="reload">
          <el-option v-for="p in options.provinces" :key="p" :label="p" :value="p" />
        </el-select>
        <el-select v-model="query.year" placeholder="年份" style="width: 110px" @change="reload">
          <el-option v-for="y in options.years" :key="y" :label="`${y} 年`" :value="y" />
        </el-select>
        <el-select v-model="query.subjectGroup" placeholder="科类" style="width: 120px" @change="reload">
          <el-option v-for="g in options.subjectGroups" :key="g" :label="g" :value="g" />
        </el-select>
        <el-input-number v-model="query.minScore" :min="0" :max="750" placeholder="最低分"
                         controls-position="right" style="width: 130px" />
        <span class="dash">—</span>
        <el-input-number v-model="query.maxScore" :min="0" :max="750" placeholder="最高分"
                         controls-position="right" style="width: 130px" />
        <el-button type="primary" @click="reload">查询</el-button>
        <el-button v-if="isAdmin" type="success" @click="openCreate">新增记录</el-button>
      </div>

      <div class="lookup">
        <div class="lookup-box">
          <div class="lookup-title">分数换算位次</div>
          <div class="lookup-input">
            <el-input-number v-model="lookupScore" :min="0" :max="750" controls-position="right"
                             style="width: 140px" />
            <el-button type="primary" @click="doLookup">换算</el-button>
          </div>
          <div v-if="lookupResult" class="lookup-result">
            <div class="lookup-big">{{ lookupResult.cumulative }}<span>名</span></div>
            <div class="lookup-desc">
              {{ lookupResult.province }} {{ lookupResult.year }} 年 {{ lookupResult.subjectGroup }}
              · {{ lookupResult.queryScore }} 分累计人数
            </div>
            <div class="lookup-tip">同分人数约 {{ lookupResult.sameScoreCount }} 人</div>
          </div>
        </div>

        <div class="lookup-chart">
          <Chart v-if="chartData.length" :option="chartOption" height="220px" />
          <el-empty v-else description="选择条件后显示曲线" :image-size="60" />
        </div>
      </div>
    </div>

    <div class="panel">
      <div class="panel-head">
        <span class="panel-title">分数段明细</span>
        <span class="panel-sub">共 {{ total }} 条</span>
      </div>
      <el-table v-loading="loading" :data="rows" border stripe size="small" max-height="520">
        <el-table-column prop="score" label="分数" width="100" sortable />
        <el-table-column prop="personCount" label="本段人数" width="140" />
        <el-table-column prop="cumulative" label="累计人数（位次）" width="180" />
        <el-table-column prop="year" label="年份" width="100" />
        <el-table-column prop="province" label="省份" width="100" />
        <el-table-column prop="subjectGroup" label="科类" width="110" />
        <el-table-column v-if="isAdmin" label="操作" width="140">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, sizes, prev, pager, next" :total="total"
                       v-model:current-page="query.current" v-model:page-size="query.size"
                       :page-sizes="[20, 50, 100]" @current-change="load" @size-change="load" />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑记录' : '新增记录'" width="460px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="年份">
          <el-input-number v-model="form.year" :min="2015" :max="2035" style="width: 100%" />
        </el-form-item>
        <el-form-item label="省份">
          <el-input v-model="form.province" />
        </el-form-item>
        <el-form-item label="科类">
          <el-input v-model="form.subjectGroup" placeholder="如：物理类" />
        </el-form-item>
        <el-form-item label="分数">
          <el-input-number v-model="form.score" :min="0" :max="750" style="width: 100%" />
        </el-form-item>
        <el-form-item label="本段人数">
          <el-input-number v-model="form.personCount" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="累计人数">
          <el-input-number v-model="form.cumulative" :min="0" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, h, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createRank, deleteRank, pageRank, rankChart, rankLookup, rankOptions, updateRank } from '../api'
import { isAdmin } from '../store/user'
import Chart from '../components/Chart.vue'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const options = ref({ provinces: [], years: [], subjectGroups: [] })
const chartData = ref([])
const lookupScore = ref(null)
const lookupResult = ref(null)

const query = reactive({
  current: 1, size: 20, province: '浙江', year: null, subjectGroup: '物理类',
  minScore: null, maxScore: null
})

const dialogVisible = ref(false)
const form = reactive({ id: null, year: null, province: '', subjectGroup: '', score: null, personCount: null, cumulative: null })

async function load() {
  loading.value = true
  try {
    const res = await pageRank({ ...query })
    rows.value = res.data.records || []
    total.value = Number(res.data.total || 0)
  } finally {
    loading.value = false
  }
}

async function loadChart() {
  const res = await rankChart({
    province: query.province, year: query.year, subjectGroup: query.subjectGroup
  })
  chartData.value = res.data || []
}

function reload() {
  query.current = 1
  load()
  loadChart()
}

async function doLookup() {
  if (lookupScore.value == null) {
    ElMessage.warning('请先输入分数')
    return
  }
  const res = await rankLookup({
    province: query.province, year: query.year,
    subjectGroup: query.subjectGroup, score: lookupScore.value
  })
  lookupResult.value = res.data
}

const chartOption = computed(() => {
  const list = [...chartData.value].sort((a, b) => a.score - b.score)
  return {
    grid: { left: 60, right: 20, top: 24, bottom: 30 },
    tooltip: { trigger: 'axis', formatter: (p) => `${p[0].axisValue} 分<br/>累计 ${p[0].value} 人` },
    xAxis: {
      type: 'value', name: '分数', min: 'dataMin', max: 'dataMax',
      axisLabel: { color: '#7a8699' }, splitLine: { lineStyle: { color: '#f0f3f8' } }
    },
    yAxis: {
      type: 'value', name: '累计人数',
      axisLabel: { color: '#7a8699' }, splitLine: { lineStyle: { color: '#f0f3f8' } }
    },
    series: [{
      type: 'line', smooth: true, showSymbol: false,
      data: list.map((i) => [i.score, i.cumulative]),
      lineStyle: { width: 3, color: '#7c5cff' },
      areaStyle: {
        color: {
          type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [
            { offset: 0, color: 'rgba(124,92,255,0.30)' },
            { offset: 1, color: 'rgba(124,92,255,0.02)' }
          ]
        }
      }
    }]
  }
})

function openCreate() {
  Object.assign(form, {
    id: null, year: query.year, province: query.province,
    subjectGroup: query.subjectGroup, score: null, personCount: null, cumulative: null
  })
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, row)
  dialogVisible.value = true
}

async function save() {
  if (form.id) {
    await updateRank(form.id, { ...form })
    ElMessage.success('保存成功')
  } else {
    await createRank({ ...form })
    ElMessage.success('新增成功')
  }
  dialogVisible.value = false
  reload()
}

async function remove(row) {
  await ElMessageBox.confirm(`确定删除 ${row.year} 年 ${row.score} 分这条记录吗？`, '删除确认', { type: 'warning' })
  await deleteRank(row.id)
  ElMessage.success('删除成功')
  reload()
}

onMounted(async () => {
  const res = await rankOptions()
  options.value = res.data || {}
  query.year = options.value.years?.[0] || 2025
  query.province = options.value.provinces?.[0] || '浙江'
  await reload()
})
</script>

<style scoped>
.rank-page {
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
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 14px;
}

.dash {
  color: #b6bfcd;
}

.lookup {
  display: flex;
  gap: 18px;
  align-items: stretch;
  flex-wrap: wrap;
}

.lookup-box {
  width: 300px;
  background: linear-gradient(135deg, #eef2ff, #f7f4ff);
  border-radius: 12px;
  padding: 16px 18px;
}

.lookup-title {
  font-size: 13px;
  color: #5b6678;
  margin-bottom: 10px;
}

.lookup-input {
  display: flex;
  gap: 8px;
}

.lookup-result {
  margin-top: 14px;
}

.lookup-big {
  font-size: 34px;
  font-weight: 700;
  color: #4f6ef7;
}

.lookup-big span {
  font-size: 13px;
  color: #7a8699;
  margin-left: 4px;
}

.lookup-desc {
  font-size: 12px;
  color: #5b6678;
  margin-top: 2px;
}

.lookup-tip {
  font-size: 12px;
  color: #9aa5b5;
  margin-top: 4px;
}

.lookup-chart {
  flex: 1;
  min-width: 320px;
}

.pager {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}
</style>
