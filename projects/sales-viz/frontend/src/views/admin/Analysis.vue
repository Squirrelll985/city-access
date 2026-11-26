<template>
  <div class="analysis">
    <div class="filter-bar">
      <el-radio-group v-model="days" @change="loadTrend">
        <el-radio-button :value="30">近 30 天</el-radio-button>
        <el-radio-button :value="90">近 90 天</el-radio-button>
        <el-radio-button :value="180">近半年</el-radio-button>
      </el-radio-group>
      <span class="tip">销售额口径：已支付且未取消的订单</span>
    </div>

    <div class="grid grid-2">
      <div class="card">
        <div class="card-head"><h3>品类销售额与销量对比</h3></div>
        <BaseChart :option="catOption" :height="300" />
      </div>
      <div class="card">
        <div class="card-head"><h3>订单状态转化情况</h3></div>
        <BaseChart :option="funnelOption" :height="300" />
      </div>
    </div>

    <div class="grid grid-1">
      <div class="card">
        <div class="card-head">
          <h3>销售走势</h3>
          <span class="tip">柱状为销售额，折线为订单量</span>
        </div>
        <BaseChart :option="trendOption" :height="300" />
      </div>
    </div>

    <div class="grid grid-2">
      <div class="card">
        <div class="card-head"><h3>支付方式金额分布</h3></div>
        <BaseChart :option="payOption" :height="280" />
      </div>
      <div class="card">
        <div class="card-head">
          <h3>商品销售明细</h3>
          <span class="tip">按销售额取前 10</span>
        </div>
        <el-table :data="topList" size="small" style="width: 100%" max-height="260">
          <el-table-column type="index" label="#" width="50" />
          <el-table-column prop="name" label="商品名称" show-overflow-tooltip />
          <el-table-column prop="quantity" label="销量" width="80" align="right" />
          <el-table-column label="销售额" width="110" align="right">
            <template #default="{ row }">¥{{ Number(row.amount).toFixed(2) }}</template>
          </el-table-column>
        </el-table>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import BaseChart from '../../components/BaseChart.vue'
import { getSalesTrend, getCategorySales, getTopProducts, getOrderStatus, getPayType } from '../../api'

const days = ref(30)
const trend = ref([])
const category = ref([])
const topList = ref([])
const statusList = ref([])
const payList = ref([])

const PALETTE = ['#2f9e44', '#4dabf7', '#ffa94d', '#f06595', '#845ef7', '#20c997', '#fcc419', '#ff8787']

const catOption = computed(() => ({
  color: PALETTE,
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  legend: { top: 0, textStyle: { color: '#64748b', fontSize: 12 } },
  grid: { left: 10, right: 10, top: 40, bottom: 6, containLabel: true },
  xAxis: {
    type: 'category',
    data: category.value.map((c) => c.name),
    axisLabel: { color: '#64748b', fontSize: 11, interval: 0 },
    axisLine: { lineStyle: { color: '#e2e8f0' } },
    axisTick: { show: false }
  },
  yAxis: [
    {
      type: 'value',
      name: '销售额',
      nameTextStyle: { color: '#94a3b8', fontSize: 11 },
      splitLine: { lineStyle: { color: '#f1f5f9' } },
      axisLabel: { color: '#94a3b8', fontSize: 11 }
    },
    {
      type: 'value',
      name: '销量',
      nameTextStyle: { color: '#94a3b8', fontSize: 11 },
      splitLine: { show: false },
      axisLabel: { color: '#94a3b8', fontSize: 11 }
    }
  ],
  series: [
    {
      name: '销售额',
      type: 'bar',
      barWidth: 20,
      itemStyle: { color: '#2f9e44', borderRadius: [5, 5, 0, 0] },
      data: category.value.map((c) => Number(c.amount))
    },
    {
      name: '销量',
      type: 'line',
      yAxisIndex: 1,
      smooth: true,
      symbol: 'circle',
      symbolSize: 6,
      lineStyle: { width: 2.4, color: '#ffa94d' },
      itemStyle: { color: '#ffa94d' },
      data: category.value.map((c) => Number(c.quantity))
    }
  ]
}))

const funnelOption = computed(() => {
  const names = { 0: '待付款', 1: '待发货', 2: '待收货', 3: '已完成', 4: '已取消' }
  const rows = statusList.value.map((s) => ({ name: names[s.status], value: Number(s.count) }))
  return {
    color: ['#74c0fc', '#4dabf7', '#2f9e44', '#38d9a9', '#ffa8a8'],
    tooltip: { trigger: 'item', formatter: '{b}：{c} 单（{d}%）' },
    legend: { bottom: 0, textStyle: { color: '#64748b', fontSize: 12 } },
    series: [
      {
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['50%', '44%'],
        itemStyle: { borderColor: '#fff', borderWidth: 2 },
        label: { formatter: '{b}\n{c} 单', color: '#64748b', fontSize: 11 },
        data: rows
      }
    ]
  }
})

const trendOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  legend: { top: 0, textStyle: { color: '#64748b', fontSize: 12 } },
  grid: { left: 10, right: 10, top: 40, bottom: 6, containLabel: true },
  xAxis: {
    type: 'category',
    data: trend.value.map((i) => i.label),
    axisLabel: { color: '#94a3b8', fontSize: 11 },
    axisLine: { lineStyle: { color: '#e2e8f0' } },
    axisTick: { show: false }
  },
  yAxis: [
    {
      type: 'value',
      splitLine: { lineStyle: { color: '#f1f5f9' } },
      axisLabel: { color: '#94a3b8', fontSize: 11 }
    },
    {
      type: 'value',
      splitLine: { show: false },
      axisLabel: { color: '#94a3b8', fontSize: 11 }
    }
  ],
  series: [
    {
      name: '销售额',
      type: 'bar',
      barWidth: '46%',
      itemStyle: { color: 'rgba(47,158,68,0.72)', borderRadius: [4, 4, 0, 0] },
      data: trend.value.map((i) => Number(i.amount))
    },
    {
      name: '订单量',
      type: 'line',
      yAxisIndex: 1,
      smooth: true,
      symbol: 'none',
      lineStyle: { width: 2.4, color: '#1c7ed6' },
      data: trend.value.map((i) => Number(i.orderCount))
    }
  ]
}))

const payOption = computed(() => {
  const names = { 1: '微信支付', 2: '支付宝', 3: '银行卡', 4: '现金' }
  return {
    color: ['#2f9e44', '#4dabf7', '#ffa94d', '#b197fc'],
    tooltip: { trigger: 'item', formatter: '{b}<br/>金额：¥{c}（{d}%）' },
    legend: { bottom: 0, itemWidth: 9, itemHeight: 9, textStyle: { color: '#64748b', fontSize: 12 } },
    series: [
      {
        type: 'pie',
        radius: ['45%', '68%'],
        center: ['50%', '44%'],
        itemStyle: { borderColor: '#fff', borderWidth: 2 },
        label: { color: '#64748b', fontSize: 11, formatter: '{b}\n{d}%' },
        data: payList.value.map((p) => ({ name: names[p.payType] || '其他', value: Number(p.amount) }))
      }
    ]
  }
})

async function loadTrend() {
  const res = await getSalesTrend(days.value)
  trend.value = res.data || []
}

onMounted(async () => {
  const [c, t, o, p] = await Promise.all([
    getCategorySales(),
    getTopProducts(10),
    getOrderStatus(),
    getPayType()
  ])
  category.value = c.data || []
  topList.value = t.data || []
  statusList.value = o.data || []
  payList.value = p.data || []
  loadTrend()
})
</script>

<style scoped>
.analysis {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 16px;
  background: #fff;
  border-radius: 12px;
  padding: 12px 18px;
}

.tip {
  font-size: 12px;
  color: #a0aec0;
}

.grid {
  display: grid;
  gap: 14px;
}

.grid-2 {
  grid-template-columns: 1fr 1fr;
}

.grid-1 {
  grid-template-columns: 1fr;
}

.card {
  background: #fff;
  border-radius: 12px;
  padding: 16px 18px;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.card-head h3 {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: #1f2937;
}
</style>
