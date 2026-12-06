<template>
  <div ref="chart" class="chart"></div>
</template>

<script>
import * as echarts from 'echarts'

export default {
  name: 'PieChart',
  props: { data: { type: Array, default: () => [] } },
  mounted() { this.renderChart() },
  watch: { data: 'renderChart' },
  methods: {
    renderChart() {
      const chart = echarts.init(this.$refs.chart)
      chart.setOption({ tooltip: { trigger: 'item' }, series: [{ type: 'pie', radius: '65%', data: this.data }] })
      window.addEventListener('resize', () => chart.resize())
    }
  }
}
</script>
