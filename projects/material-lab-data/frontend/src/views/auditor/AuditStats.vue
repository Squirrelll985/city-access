<template>
  <div class="audit-stats">
    <div class="mp-page-head">
      <h1 class="page-title">审核统计</h1>
      <p class="mp-page-desc">项目与报告的审核结果分布、已通过项目按实验类型汇总。</p>
    </div>

    <el-row :gutter="16" class="metric-row">
      <el-col :xs="12" :sm="8" :md="6" v-for="m in metrics" :key="m.label">
        <el-card class="metric-card hover-lift" shadow="hover">
          <div class="metric-value">{{ m.value }}</div>
          <div class="metric-label">{{ m.label }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="chart-row">
      <el-col :xs="24" :lg="12">
        <el-card class="hover-lift mp-card-border" shadow="hover">
          <template #header><span class="chart-title">项目审核结果</span></template>
          <div ref="chartProjRef" class="chart-box"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="12">
        <el-card class="hover-lift mp-card-border" shadow="hover">
          <template #header><span class="chart-title">报告审核结果</span></template>
          <div ref="chartRepRef" class="chart-box"></div>
        </el-card>
      </el-col>
      <el-col :xs="24">
        <el-card class="hover-lift mp-card-border" shadow="hover">
          <template #header><span class="chart-title">已通过项目 · 按实验类型</span></template>
          <div ref="chartTypeRef" class="chart-box chart-wide"></div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import http from '@/api/http'
import * as echarts from 'echarts'

const dash = ref(null)
const chartProjRef = ref(null)
const chartRepRef = ref(null)
const chartTypeRef = ref(null)
let chartProj
let chartRep
let chartType

const palette = ['#0d9488', '#0891b2', '#6366f1', '#ea580c', '#be123c', '#64748b', '#10b981']

const metrics = computed(() => {
  const d = dash.value || {}
  return [
    { label: '待审项目', value: d.pendingProjectCount ?? '—' },
    { label: '待审报告', value: d.pendingReportCount ?? '—' },
    { label: '近30日我的审核', value: d.myAuditCountLast30Days ?? '—' },
    { label: '项目通过 / 驳回', value: `${d.projectApprovedCount ?? 0} / ${d.projectRejectedCount ?? 0}` }
  ]
})

function pieOption(title, data) {
  return {
    color: palette,
    tooltip: { trigger: 'item' },
    legend: { bottom: 0 },
    series: [
      {
        type: 'pie',
        radius: ['40%', '68%'],
        avoidLabelOverlap: true,
        itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
        label: { formatter: '{b}\n{d}%' },
        data: data.filter((x) => x.value > 0)
      }
    ]
  }
}

function barOption(categories) {
  return {
    color: palette,
    tooltip: { trigger: 'axis' },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', data: categories.map((c) => c.name), axisLabel: { rotate: categories.length > 5 ? 28 : 0 } },
    yAxis: { type: 'value', minInterval: 1 },
    series: [{ type: 'bar', data: categories.map((c) => c.value), barMaxWidth: 48, itemStyle: { borderRadius: [6, 6, 0, 0] } }]
  }
}

function renderCharts() {
  const d = dash.value
  if (!d) return

  const projData = [
    { name: '项目通过', value: Number(d.projectApprovedCount) || 0 },
    { name: '项目驳回', value: Number(d.projectRejectedCount) || 0 }
  ]
  const repData = [
    { name: '报告通过', value: Number(d.reportApprovedCount) || 0 },
    { name: '报告驳回', value: Number(d.reportRejectedCount) || 0 }
  ]
  const typeList = d.approvedProjectsByTypeChart || []

  if (!chartProj) chartProj = echarts.init(chartProjRef.value)
  else chartProj.resize()
  chartProj.setOption(pieOption('', projData.some((x) => x.value > 0) ? projData : [{ name: '暂无记录', value: 1 }]), true)

  if (!chartRep) chartRep = echarts.init(chartRepRef.value)
  else chartRep.resize()
  chartRep.setOption(pieOption('', repData.some((x) => x.value > 0) ? repData : [{ name: '暂无记录', value: 1 }]), true)

  if (!chartType) chartType = echarts.init(chartTypeRef.value)
  else chartType.resize()
  chartType.setOption(barOption(typeList.length ? typeList : [{ name: '暂无', value: 0 }]), true)
}

function onResize() {
  chartProj?.resize()
  chartRep?.resize()
  chartType?.resize()
}

onMounted(async () => {
  dash.value = await http.get('/statistics/auditor-dashboard')
  await nextTick()
  renderCharts()
  window.addEventListener('resize', onResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', onResize)
  chartProj?.dispose()
  chartRep?.dispose()
  chartType?.dispose()
})
</script>

<style scoped>
.audit-stats {
  padding-bottom: 16px;
}

.metric-row {
  margin-bottom: 16px;
}

.metric-card {
  margin-bottom: 16px;
  text-align: center;
  border-radius: 14px !important;
}

.metric-value {
  font-size: 1.5rem;
  font-weight: 700;
  color: #0f766e;
  line-height: 1.2;
}

.metric-label {
  margin-top: 6px;
  font-size: 13px;
  color: #64748b;
}

.chart-row .el-card {
  margin-bottom: 16px;
  border-radius: 14px !important;
}

.chart-title {
  font-weight: 600;
  color: #0f172a;
}

.chart-box {
  width: 100%;
  height: 300px;
}

.chart-wide {
  height: 340px;
}
</style>
