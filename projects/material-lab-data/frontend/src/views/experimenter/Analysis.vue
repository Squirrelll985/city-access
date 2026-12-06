<template>
  <el-card>
    <template #header>数据可视化（项目 {{ projectId }}）</template>
    <el-form inline>
      <el-form-item label="X轴">
        <el-select v-model="xField" style="width:160px">
          <el-option label="样本编号" value="sampleNo" />
          <el-option v-for="t in templates" :key="t.fieldCode" :label="t.fieldName" :value="t.fieldCode" />
        </el-select>
      </el-form-item>
      <el-form-item label="Y轴">
        <el-select v-model="yField" style="width:160px">
          <el-option v-for="t in templates" :key="'y'+t.fieldCode" :label="t.fieldName" :value="t.fieldCode" />
        </el-select>
      </el-form-item>
      <el-form-item label="图表">
        <el-select v-model="chartType" style="width:120px">
          <el-option label="折线" value="line" />
          <el-option label="柱状" value="bar" />
          <el-option label="散点" value="scatter" />
        </el-select>
      </el-form-item>
      <el-button type="primary" @click="loadChart">生成</el-button>
      <el-button @click="exportImg">导出图片</el-button>
    </el-form>
    <div ref="chartRef" style="width:100%;height:420px;margin-top:16px"></div>
  </el-card>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import http from '@/api/http'
import * as echarts from 'echarts'

const route = useRoute()
const projectId = Number(route.params.projectId)
const templates = ref([])
const xField = ref('sampleNo')
const yField = ref('')
const chartType = ref('line')
const chartRef = ref(null)
let chart

async function loadTemplates() {
  const p = await http.get('/projects/' + projectId)
  templates.value = await http.get('/experiment-types/' + p.experimentTypeId + '/templates')
  if (templates.value.length) yField.value = templates.value[0].fieldCode
}

async function loadChart() {
  if (!yField.value) return
  const data = await http.get('/analysis/chart', {
    params: { projectId, xField: xField.value, yField: yField.value }
  })
  const pts = data.points || []
  const x = pts.map((p) => p.x)
  const y = pts.map((p) => p.y)
  const mark = pts.map((p) => p.outlier)
  if (!chart) {
    chart = echarts.init(chartRef.value)
  }
  const opt = {
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: x },
    yAxis: { type: 'value' },
    series: []
  }
  if (chartType.value === 'scatter') {
    opt.xAxis = { type: 'value' }
    opt.series = [{
      type: 'scatter',
      data: pts.map((p) => [p.x, p.y]),
      itemStyle: {
        color: (params) => (pts[params.dataIndex]?.outlier ? '#f56c6c' : '#409eff')
      }
    }]
  } else {
    opt.series = [{
      type: chartType.value,
      data: y.map((v, i) => ({
        value: v,
        itemStyle: { color: mark[i] ? '#f56c6c' : '#409eff' }
      }))
    }]
  }
  chart.setOption(opt, true)
}

function exportImg() {
  if (!chart) return
  const url = chart.getDataURL({ type: 'png', pixelRatio: 2 })
  const a = document.createElement('a')
  a.href = url
  a.download = 'chart.png'
  a.click()
}

onMounted(async () => {
  await loadTemplates()
  await loadChart()
})

onUnmounted(() => { if (chart) chart.dispose() })
</script>
