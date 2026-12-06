<template>
  <div class="admin-dash">
    <div class="mp-page-head">
      <h1 class="page-title">数据看板</h1>
      <p class="mp-page-desc">用户数、项目/报告状态、实验数据规模与近期审核活跃度。</p>
    </div>

    <el-row :gutter="16" class="stat-row">
      <el-col :xs="12" :sm="8" :md="4" v-for="s in summaryCards" :key="s.title">
        <el-card class="stat-tile hover-lift" shadow="hover">
          <div class="tile-icon" :style="{ background: s.tint }">{{ s.icon }}</div>
          <div class="tile-body">
            <div class="tile-value">{{ s.value }}</div>
            <div class="tile-title">{{ s.title }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :xs="24" :lg="12">
        <el-card class="hover-lift mp-card-border" shadow="hover">
          <template #header><span class="h">用户 · 按角色</span></template>
          <div ref="refRole" class="cb"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="12">
        <el-card class="hover-lift mp-card-border" shadow="hover">
          <template #header><span class="h">项目 · 按状态</span></template>
          <div ref="refProj" class="cb"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="12">
        <el-card class="hover-lift mp-card-border" shadow="hover">
          <template #header><span class="h">报告 · 按状态</span></template>
          <div ref="refRep" class="cb"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="12">
        <el-card class="hover-lift mp-card-border" shadow="hover">
          <template #header><span class="h">项目 · 按实验类型</span></template>
          <div ref="refType" class="cb cb-tall"></div>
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
const refRole = ref(null)
const refProj = ref(null)
const refRep = ref(null)
const refType = ref(null)
let cRole, cProj, cRep, cType

const palette = ['#0d9488', '#0891b2', '#6366f1', '#ea580c', '#059669', '#64748b']

const summaryCards = computed(() => {
  const d = dash.value || {}
  return [
    { title: '用户', value: d.totalUsers ?? '—', icon: '👤', tint: 'rgba(13,148,136,0.15)' },
    { title: '项目', value: d.totalProjects ?? '—', icon: '📁', tint: 'rgba(8,145,178,0.15)' },
    { title: '报告', value: d.totalReports ?? '—', icon: '📄', tint: 'rgba(99,102,241,0.15)' },
    { title: '数据行', value: d.totalDataRows ?? '—', icon: '📊', tint: 'rgba(234,88,12,0.12)' },
    { title: '异常数据', value: d.abnormalDataRows ?? '—', icon: '⚠', tint: 'rgba(190,18,60,0.12)' },
    { title: '近30日审核', value: d.auditCountLast30Days ?? '—', icon: '✓', tint: 'rgba(5,150,105,0.15)' }
  ]
})

function pie(data) {
  return {
    color: palette,
    tooltip: { trigger: 'item' },
    legend: { type: 'scroll', bottom: 0 },
    series: [
      {
        type: 'pie',
        radius: ['36%', '64%'],
        itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
        label: { formatter: '{b}\n{d}%' },
        data: (data || []).filter((x) => Number(x.value) > 0)
      }
    ]
  }
}

function bar(data) {
  const list = data || []
  return {
    color: palette,
    tooltip: { trigger: 'axis' },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', data: list.map((x) => x.name), axisLabel: { rotate: list.length > 6 ? 24 : 0 } },
    yAxis: { type: 'value', minInterval: 1 },
    series: [{ type: 'bar', data: list.map((x) => x.value), barMaxWidth: 52, itemStyle: { borderRadius: [6, 6, 0, 0] } }]
  }
}

function drawAll() {
  const d = dash.value
  if (!d) return
  const u = d.usersByRoleChart || []
  const p = d.projectsByStatusChart || []
  const r = d.reportsByStatusChart || []
  const t = d.projectsByExperimentTypeChart || []

  if (!cRole) cRole = echarts.init(refRole.value)
  else cRole.resize()
  cRole.setOption(pie(u.length ? u : [{ name: '暂无', value: 1 }]), true)

  if (!cProj) cProj = echarts.init(refProj.value)
  else cProj.resize()
  cProj.setOption(pie(p.length ? p : [{ name: '暂无', value: 1 }]), true)

  if (!cRep) cRep = echarts.init(refRep.value)
  else cRep.resize()
  cRep.setOption(pie(r.length ? r : [{ name: '暂无', value: 1 }]), true)

  if (!cType) cType = echarts.init(refType.value)
  else cType.resize()
  cType.setOption(bar(t.length ? t : [{ name: '暂无', value: 0 }]), true)
}

function resize() {
  cRole?.resize()
  cProj?.resize()
  cRep?.resize()
  cType?.resize()
}

onMounted(async () => {
  dash.value = await http.get('/admin/statistics/dashboard')
  await nextTick()
  drawAll()
  window.addEventListener('resize', resize)
})

onUnmounted(() => {
  window.removeEventListener('resize', resize)
  cRole?.dispose()
  cProj?.dispose()
  cRep?.dispose()
  cType?.dispose()
})
</script>

<style scoped>
.admin-dash {
  padding-bottom: 16px;
}

.stat-row {
  margin-bottom: 20px;
}

.stat-tile {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 16px;
  padding: 18px 16px !important;
  border-radius: 14px !important;
}

.tile-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
}

.tile-value {
  font-size: 1.35rem;
  font-weight: 700;
  color: #0f172a;
}

.tile-title {
  font-size: 12px;
  color: #64748b;
  margin-top: 2px;
}

.el-row .el-card {
  margin-bottom: 16px;
  border-radius: 14px !important;
}

.h {
  font-weight: 600;
  color: #0f172a;
}

.cb {
  width: 100%;
  height: 300px;
}

.cb-tall {
  height: 320px;
}
</style>
