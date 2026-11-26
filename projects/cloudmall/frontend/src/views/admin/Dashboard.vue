<template>
  <div v-loading="loading">
    <el-row :gutter="16">
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-head"><el-icon><Money /></el-icon> 今日销售额</div>
          <div class="stat-number">¥ {{ money(stats.todaySales) }}</div>
          <div class="text-muted">累计 ¥{{ money(stats.totalSales) }}</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-head"><el-icon><Tickets /></el-icon> 今日订单</div>
          <div class="stat-number">{{ stats.todayOrders || 0 }}</div>
          <div class="text-muted">待发货 {{ stats.pendingShip || 0 }} 单</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-head"><el-icon><User /></el-icon> 今日新增用户</div>
          <div class="stat-number">{{ stats.todayUsers || 0 }}</div>
          <div class="text-muted">总用户 {{ stats.totalUsers || 0 }}</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-head"><el-icon><Warning /></el-icon> 库存预警</div>
          <div class="stat-number">{{ stats.lowStock || 0 }}</div>
          <div class="text-muted">在售商品 {{ stats.totalProducts || 0 }}</div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="chart-row">
      <el-col :span="16">
        <div class="chart-card">
          <div class="section-title" style="margin: 0 0 8px">近 7 日销售趋势</div>
          <div ref="chartRef" class="chart"></div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="chart-card">
          <div class="section-title" style="margin: 0 0 8px">热销商品 TOP5</div>
          <div v-for="(p, index) in stats.hotProducts || []" :key="p.id" class="hot-row">
            <span class="rank" :class="{ top: index < 3 }">{{ index + 1 }}</span>
            <span class="hot-name">{{ p.name }}</span>
            <span class="text-muted">销量 {{ p.sales }}</span>
          </div>
        </div>
      </el-col>
    </el-row>

    <div class="chart-card recent">
      <div class="flex-between">
        <div class="section-title" style="margin: 0 0 12px">最新订单</div>
        <el-button link type="primary" @click="$router.push('/admin/orders')">查看全部</el-button>
      </div>
      <el-table :data="stats.recentOrders || []" size="small">
        <el-table-column prop="orderNo" label="订单号" min-width="170" />
        <el-table-column prop="username" label="用户" width="120" />
        <el-table-column label="金额" width="110">
          <template #default="{ row }">¥{{ money(row.payAmount) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusOf(row.status).type" size="small">{{ statusOf(row.status).text }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="下单时间" width="170" />
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { statsApi } from '../../api'
import { money, ORDER_STATUS } from '../../utils/constants'

const stats = ref({})
const loading = ref(false)
const chartRef = ref()
let chart = null

const statusOf = (status) => ORDER_STATUS[status] || { text: '未知', type: 'info' }

function renderChart() {
  if (!chartRef.value) return
  chart = echarts.init(chartRef.value)
  const trend = stats.value.trend || []
  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['销售额', '订单量'], right: 10, top: 0 },
    grid: { left: 12, right: 16, top: 42, bottom: 8, containLabel: true },
    xAxis: { type: 'category', boundaryGap: false, data: trend.map((i) => i.date) },
    yAxis: [
      { type: 'value', name: '元', splitLine: { lineStyle: { type: 'dashed' } } },
      { type: 'value', name: '单', minInterval: 1 }
    ],
    series: [
      {
        name: '销售额',
        type: 'line',
        smooth: true,
        symbolSize: 7,
        data: trend.map((i) => i.amount),
        areaStyle: { color: 'rgba(228, 57, 60, 0.12)' },
        itemStyle: { color: '#e4393c' }
      },
      {
        name: '订单量',
        type: 'bar',
        yAxisIndex: 1,
        barWidth: 14,
        data: trend.map((i) => i.orders),
        itemStyle: { color: 'rgba(64, 158, 255, 0.55)', borderRadius: [4, 4, 0, 0] }
      }
    ]
  })
}

function resize() {
  chart && chart.resize()
}

onMounted(async () => {
  loading.value = true
  try {
    stats.value = await statsApi.dashboard()
    await nextTick()
    renderChart()
    window.addEventListener('resize', resize)
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resize)
  chart && chart.dispose()
})
</script>

<style scoped>
.stat-card {
  background: #fff;
  border-radius: 10px;
  padding: 18px 20px;
  box-shadow: 0 2px 10px rgba(31, 45, 61, 0.05);
}

.stat-head {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #909399;
  font-size: 13px;
  margin-bottom: 10px;
}

.chart-row {
  margin-top: 16px;
}

.chart-card {
  background: #fff;
  border-radius: 10px;
  padding: 16px 18px;
  box-shadow: 0 2px 10px rgba(31, 45, 61, 0.05);
  height: 100%;
}

.chart {
  height: 300px;
}

.hot-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 1px dashed #f0f0f0;
  font-size: 13px;
}

.rank {
  width: 20px;
  height: 20px;
  border-radius: 6px;
  background: #f0f2f5;
  color: #909399;
  font-size: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.rank.top {
  background: #fff1ee;
  color: #e4393c;
  font-weight: 700;
}

.hot-name {
  flex: 1;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.recent {
  margin-top: 16px;
}
</style>
