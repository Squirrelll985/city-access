<template>
  <AppLayout title="首页总览">
    <el-card class="voice-dash-hero" shadow="always">
      <div class="voice-dash-row">
        <div>
          <div class="voice-dash-kicker">超显眼入口</div>
          <h3 class="voice-dash-title">语音记账在这里</h3>
          <p class="voice-dash-text">顶部栏有橙色「语音记账」按钮；也可点击下方直接进入听写 + 智能解析页。</p>
        </div>
        <el-button type="warning" size="medium" class="voice-dash-btn" @click="$router.push('/assistant?voice=1')">
          打开语音记账页
        </el-button>
      </div>
    </el-card>
    <div class="card-grid">
      <el-card><div class="metric">本月收入<strong>¥{{ summary.income || 0 }}</strong></div></el-card>
      <el-card><div class="metric">本月支出<strong>¥{{ summary.expense || 0 }}</strong></div></el-card>
      <el-card><div class="metric">本月结余<strong>¥{{ summary.balance || 0 }}</strong></div></el-card>
    </div>
    <el-row :gutter="20">
      <el-col :xs="24" :md="12"><el-card><h3>收支趋势</h3><LineChart :rows="trend" /></el-card></el-col>
      <el-col :xs="24" :md="12"><el-card><h3>消费分类</h3><PieChart :data="category" /></el-card></el-col>
    </el-row>
    <el-card class="mt">
      <h3>预算预警</h3>
      <el-empty v-if="!alerts.length" description="暂无预算预警" />
      <el-alert v-for="item in alerts" :key="`${item.budgetId || 'history'}-${item.title}-${item.createdAt || ''}`" :title="item.title" :description="item.content" :type="alertType(item.level)" show-icon class="mb" />
    </el-card>
  </AppLayout>
</template>

<script>
import AppLayout from '../components/AppLayout.vue'
import LineChart from '../components/charts/LineChart.vue'
import PieChart from '../components/charts/PieChart.vue'
import { getSummary, getTrend, getCategoryStats, getAlerts } from '../api/statistics'

export default {
  components: { AppLayout, LineChart, PieChart },
  data() { return { summary: {}, trend: [], category: [], alerts: [] } },
  async created() {
    this.summary = await getSummary()
    this.trend = await getTrend()
    this.category = await getCategoryStats()
    this.alerts = await getAlerts()
  },
  methods: {
    alertType(level) {
      if (level === 'DANGER') return 'error'
      if (level === 'WARNING') return 'warning'
      return 'info'
    }
  }
}
</script>
<style scoped>
.voice-dash-hero {
  margin-bottom: 20px;
  border: 2px solid #fa8c16;
  background: linear-gradient(90deg, #fff7e6, #fff);
}
.voice-dash-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}
.voice-dash-kicker {
  font-size: 12px;
  font-weight: bold;
  color: #fa541c;
  letter-spacing: 2px;
}
.voice-dash-title {
  margin: 6px 0 8px;
  font-size: 20px;
  color: #ad4e00;
}
.voice-dash-text {
  margin: 0;
  max-width: 560px;
  color: #595959;
  line-height: 1.5;
}
.voice-dash-btn {
  font-weight: bold;
  padding: 14px 22px;
  flex-shrink: 0;
  box-shadow: 0 4px 12px rgba(250, 140, 22, 0.35);
}
</style>
