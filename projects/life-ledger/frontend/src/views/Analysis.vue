<template>
  <AppLayout title="数据分析">
    <el-row :gutter="20"><el-col :xs="24" :md="14"><el-card><h3>趋势分析</h3><LineChart :rows="trend" /></el-card></el-col><el-col :xs="24" :md="10"><el-card><h3>分类占比</h3><PieChart :data="category" /></el-card></el-col></el-row>
    <el-card class="mt"><h3>消费预警</h3><el-alert v-for="item in alerts" :key="item.id" :title="item.title" :description="item.content" :type="item.level === 'HIGH' ? 'error' : 'warning'" show-icon class="mb" /></el-card>
  </AppLayout>
</template>
<script>
import AppLayout from '../components/AppLayout.vue'
import LineChart from '../components/charts/LineChart.vue'
import PieChart from '../components/charts/PieChart.vue'
import { getTrend, getCategoryStats, getAlerts } from '../api/statistics'
export default { components: { AppLayout, LineChart, PieChart }, data() { return { trend: [], category: [], alerts: [] } }, async created() { this.trend = await getTrend(); this.category = await getCategoryStats(); this.alerts = await getAlerts() } }
</script>
