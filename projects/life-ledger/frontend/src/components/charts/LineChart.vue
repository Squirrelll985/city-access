<template>
  <div ref="chart" class="chart"></div>
</template>

<script>
import * as echarts from 'echarts'

export default {
  name: 'LineChart',
  props: { rows: { type: Array, default: () => [] } },
  mounted() { this.renderChart() },
  watch: { rows: 'renderChart' },
  methods: {
    renderChart() {
      const chart = echarts.init(this.$refs.chart)
      chart.setOption({
        tooltip: { trigger: 'axis' },
        legend: { data: ['收入', '支出'] },
        xAxis: { type: 'category', data: this.rows.map(item => item.month) },
        yAxis: { type: 'value' },
        series: [
          { name: '收入', type: 'line', data: this.rows.map(item => item.income || 0) },
          { name: '支出', type: 'line', data: this.rows.map(item => item.expense || 0) }
        ]
      })
      window.addEventListener('resize', () => chart.resize())
    }
  }
}
</script>
