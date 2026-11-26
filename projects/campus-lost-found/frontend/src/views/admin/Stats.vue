<template>
  <div v-loading="loading">
    <el-row :gutter="16">
      <el-col :span="6">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">注册用户</div>
          <div class="stat-value">{{ stat.userCount || 0 }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">失物信息</div>
          <div class="stat-value">{{ stat.lostCount || 0 }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">招领信息</div>
          <div class="stat-value">{{ stat.foundCount || 0 }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">认领记录</div>
          <div class="stat-value">{{ stat.claimCount || 0 }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top: 16px">
      <el-col :span="14">
        <el-card shadow="never">
          <div class="card-title">近 6 个月信息发布量</div>
          <div ref="chart" style="width: 100%; height: 320px"></div>
        </el-card>
      </el-col>
      <el-col :span="10">
        <el-card shadow="never">
          <div class="card-title">失物类别分布</div>
          <el-table :data="categoryRows" stripe size="small" height="320">
            <el-table-column prop="name" label="类别"/>
            <el-table-column prop="value" label="数量" width="100"/>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script>
import * as echarts from 'echarts'
import { getStat } from '../../api'

export default {
  name: 'AdminStats',
  data() {
    return {
      loading: false,
      stat: {},
      chart: null
    }
  },
  computed: {
    categoryRows() {
      const map = this.stat.categoryStat || {}
      return Object.keys(map).map(name => ({ name, value: map[name] }))
    }
  },
  mounted() {
    this.loadData()
  },
  beforeDestroy() {
    if (this.chart) {
      this.chart.dispose()
      this.chart = null
    }
  },
  methods: {
    loadData() {
      this.loading = true
      getStat().then(res => {
        this.stat = res.data || {}
        this.$nextTick(this.renderChart)
      }).finally(() => {
        this.loading = false
      })
    },
    renderChart() {
      if (!this.$refs.chart) return
      if (!this.chart) {
        this.chart = echarts.init(this.$refs.chart)
      }
      this.chart.setOption({
        tooltip: { trigger: 'axis' },
        legend: { data: ['失物信息', '招领信息'] },
        grid: { left: 40, right: 20, top: 50, bottom: 30 },
        xAxis: { type: 'category', data: this.stat.months || [] },
        yAxis: { type: 'value', minInterval: 1 },
        series: [
          { name: '失物信息', type: 'bar', barWidth: 18, data: this.stat.lostMonthly || [], itemStyle: { color: '#1f6feb' } },
          { name: '招领信息', type: 'bar', barWidth: 18, data: this.stat.foundMonthly || [], itemStyle: { color: '#67c23a' } }
        ]
      })
    }
  }
}
</script>

<style scoped>
.stat-card {
  text-align: center;
}

.stat-label {
  color: #909399;
  font-size: 13px;
  margin-bottom: 8px;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  color: #1f6feb;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 12px;
}
</style>
