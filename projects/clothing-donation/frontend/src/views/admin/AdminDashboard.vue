<template>

  <div class="dash" v-loading="loading">

    <!-- 顶部欢迎条：替代原先左侧竖条，布局更贴近常见后台 -->

    <header class="welcome-bar">

      <div class="wb-left">

        <div class="wb-ava" aria-hidden="true">管</div>

        <div class="wb-text">

          <div class="wb-line1">

            <span class="wb-greet">{{ greeting }}</span>，

            <strong class="wb-name">{{ profile.nickname || '管理员' }}</strong>

          </div>

          <div class="wb-line2">

            <span class="wb-role">管理员</span>

            <span class="wb-dot">·</span>

            <time :datetime="todayIso">{{ todayStr }}</time>

          </div>

        </div>

      </div>

      <div class="wb-right">

        <span class="wb-badge">数据看板</span>

        <el-button type="primary" link class="wb-link" @click="$router.push('/admin/profile')">

          个人中心

        </el-button>

      </div>

    </header>



    <!-- 五列指标：同一行对齐，避免「需求满足率」单独换行悬空 -->

    <section class="stat-grid" aria-label="核心指标">

      <div v-for="s in statItems" :key="s.key" class="stat-card">

        <div class="stat-ico" :style="{ background: s.color }" aria-hidden="true">{{ s.icon }}</div>

        <div class="stat-body">

          <div class="stat-num">{{ s.value }}</div>

          <div class="stat-label">{{ s.label }}</div>

        </div>

      </div>

    </section>



    <el-row :gutter="16" class="chart-row">

      <el-col :xs="24" :lg="8">

        <div class="chart-box">

          <div class="chart-title">捐赠衣物类型占比</div>

          <p class="chart-hint">展示占比前 8 类，其余合并为「其他」</p>

          <div ref="pieRef" class="chart-dom" />

        </div>

      </el-col>

      <el-col :xs="24" :lg="8">

        <div class="chart-box">

          <div class="chart-title">最近7天捐赠登记</div>

          <div ref="barRef" class="chart-dom" />

        </div>

      </el-col>

      <el-col :xs="24" :lg="8">

        <div class="chart-box">

          <div class="chart-title">最近30天捐赠走势</div>

          <div ref="lineRef" class="chart-dom" />

        </div>

      </el-col>

    </el-row>



    <div class="chart-box wide">

      <div class="chart-title">最近12个月衣物去向节点累计（流转记录）</div>

      <div ref="line12Ref" class="chart-dom tall" />

    </div>

    <div class="chart-box wide recent-box">

      <div class="chart-title">最新捐赠记录</div>

      <el-table :data="recentDonations" size="default">

        <el-table-column label="捐赠时间" width="180">

          <template #default="{ row }">{{ fmtTime(row.createTime) }}</template>

        </el-table-column>

        <el-table-column prop="donorName" label="捐赠人" min-width="140" />

        <el-table-column prop="clothingType" label="衣物类型" min-width="140" />

        <el-table-column prop="quantity" label="数量" width="80" />

        <el-table-column label="状态" width="110">

          <template #default="{ row }">

            <el-tag v-if="row.auditStatus === 'PENDING'" type="warning">待审核</el-tag>

            <el-tag v-else-if="row.auditStatus === 'APPROVED'" type="success">已通过</el-tag>

            <el-tag v-else type="danger">已拒绝</el-tag>

          </template>

        </el-table-column>

      </el-table>

    </div>

  </div>

</template>



<script setup>

import * as echarts from 'echarts';

import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue';

import http from '../../api/http';

import { normalizeUserForDisplay } from '../../utils/userDisplay';



const loading = ref(true);

const dash = ref(null);

const profile = reactive({

  nickname: '',

});



const pieRef = ref();

const barRef = ref();

const lineRef = ref();

const line12Ref = ref();

const recentDonations = ref([]);

let charts = [];



const todayStr = computed(() => {

  const d = new Date();

  const w = ['日', '一', '二', '三', '四', '五', '六'];

  return `${d.getFullYear()}年${String(d.getMonth() + 1).padStart(2, '0')}月${String(d.getDate()).padStart(2, '0')}日 星期${w[d.getDay()]}`;

});



const todayIso = computed(() => {

  const d = new Date();

  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;

});



const greeting = computed(() => {

  const h = new Date().getHours();

  if (h < 12) return '上午好';

  if (h < 18) return '下午好';

  return '晚上好';

});



const statItems = computed(() => {

  const s = dash.value?.summary || {};

  return [

    { key: 't', icon: '📊', color: 'linear-gradient(135deg, #3b82f6, #2468e8)', value: s.totalDonations ?? 0, label: '总捐赠数' },

    { key: 'p', icon: '📋', color: 'linear-gradient(135deg, #f59e0b, #ea8a1b)', value: s.pendingAudit ?? 0, label: '待审核数' },

    { key: 'a', icon: '✅', color: 'linear-gradient(135deg, #22c55e, #16a34a)', value: s.approved ?? 0, label: '已通过数' },

    { key: 'm', icon: '🔄', color: 'linear-gradient(135deg, #8b5cf6, #6d43d9)', value: s.pendingMatchDemands ?? 0, label: '待匹配需求数' },

    { key: 'r', icon: '🎯', color: 'linear-gradient(135deg, #06b6d4, #0ea5e9)', value: (s.satisfactionRate ?? 0) + '%', label: '需求满足率' },

  ];

});



/** 饼图：取前 N 类，其余合并为「其他」，避免扇区与标签拥挤 */

function buildTopNPie(rows, n = 8) {

  const arr = [...(rows || [])]

    .map((x) => ({ name: x.name || '其他', value: Number(x.value) || 0 }))

    .filter((x) => x.value > 0)

    .sort((a, b) => b.value - a.value);

  if (!arr.length) return [];

  const top = arr.slice(0, n);

  const rest = arr.slice(n);

  const otherSum = rest.reduce((s, x) => s + x.value, 0);

  if (otherSum > 0) {

    top.push({

      name: rest.length ? `其他（${rest.length} 类）` : '其他',

      value: otherSum,

    });

  }

  return top;

}



function disposeCharts() {

  charts.forEach((c) => c.dispose());

  charts = [];

}



function initCharts(data) {

  disposeCharts();



  const pieData = buildTopNPie(data.typePie, 8);

  const pie = echarts.init(pieRef.value);

  pie.setOption({

    tooltip: {

      trigger: 'item',

      formatter: '{b}<br/>{c} 条 ({d}%)',

    },

    legend: {

      type: 'scroll',

      bottom: 4,

      left: 'center',

      itemWidth: 10,

      itemHeight: 10,

      textStyle: { fontSize: 11, color: '#595959' },

    },

    series: [

      {

        type: 'pie',

        radius: ['40%', '64%'],

        center: ['50%', '44%'],

        data: pieData,

        avoidLabelOverlap: true,

        label: { show: false },

        emphasis: {

          scale: true,

          scaleSize: 6,

          label: { show: true, fontSize: 12, fontWeight: 600 },

        },

      },

    ],

    color: ['#1677ff', '#52c41a', '#fa8c16', '#722ed1', '#13c2c2', '#eb2f96', '#2f54eb', '#faad14', '#8c8c8c'],

  });

  charts.push(pie);



  const bar = echarts.init(barRef.value);

  bar.setOption({

    tooltip: { trigger: 'axis' },

    grid: { left: 36, right: 12, top: 24, bottom: 28 },

    xAxis: {

      type: 'category',

      data: (data.last7Days || []).map((x) => x.label),

      axisLabel: { fontSize: 10, rotate: 20 },

    },

    yAxis: { type: 'value', minInterval: 1 },

    series: [{ type: 'bar', data: (data.last7Days || []).map((x) => x.count), itemStyle: { color: '#1677ff' } }],

  });

  charts.push(bar);



  const line = echarts.init(lineRef.value);

  line.setOption({

    tooltip: { trigger: 'axis' },

    grid: { left: 40, right: 12, top: 24, bottom: 24 },

    xAxis: { type: 'category', data: (data.last30Days || []).map((x) => x.label), axisLabel: { fontSize: 9 } },

    yAxis: { type: 'value', minInterval: 1 },

    series: [

      {

        type: 'line',

        smooth: true,

        data: (data.last30Days || []).map((x) => x.count),

        areaStyle: { color: 'rgba(22,119,255,0.12)' },

        lineStyle: { color: '#1677ff', width: 2 },

        symbol: 'circle',

        symbolSize: 6,

      },

    ],

  });

  charts.push(line);



  const line12 = echarts.init(line12Ref.value);

  line12.setOption({

    tooltip: { trigger: 'axis' },

    grid: { left: 48, right: 24, top: 28, bottom: 32 },

    xAxis: {

      type: 'category',

      data: (data.dest12Months || []).map((x) => x.month),

      axisLabel: { fontSize: 11 },

    },

    yAxis: { type: 'value', minInterval: 1 },

    series: [

      {

        type: 'line',

        data: (data.dest12Months || []).map((x) => x.count),

        lineStyle: { color: '#52c41a', width: 2 },

        areaStyle: { color: 'rgba(82,196,26,0.15)' },

        smooth: true,

      },

    ],

  });

  charts.push(line12);



  window.addEventListener('resize', resizeAll);

}



function resizeAll() {

  charts.forEach((c) => c.resize());

}

function fmtTime(t) {

  return t ? String(t).replace('T', ' ').slice(0, 19) : '';

}



onMounted(async () => {

  try {

    const me = await http.get('/api/auth/me');

    const u = normalizeUserForDisplay(me.data || {});

    profile.nickname = u.nickname || u.realName || '';

    const { data } = await http.get('/api/admin/dashboard-full');

    dash.value = data;

    await nextTick();

    initCharts(data);

    try {

      const donationRes = await http.get('/api/admin/donations');

      recentDonations.value = (donationRes.data || [])

        .slice()

        .sort((a, b) => String(b.createTime).localeCompare(String(a.createTime)))

        .slice(0, 6);

    } catch (e) {

      recentDonations.value = [];

    }

  } finally {

    loading.value = false;

  }

});



onBeforeUnmount(() => {

  window.removeEventListener('resize', resizeAll);

  disposeCharts();

});

</script>



<style scoped>

.dash {

  max-width: 100%;

}



.welcome-bar {

  display: flex;

  align-items: center;

  justify-content: space-between;

  flex-wrap: wrap;

  gap: 16px;

  padding: 18px 22px;

  margin-bottom: 18px;

  background: linear-gradient(105deg, #ffffff 0%, #f0f7ff 45%, #e6f4ff 100%);

  border: 1px solid rgba(22, 119, 255, 0.14);

  border-radius: 14px;

  box-shadow: 0 4px 18px rgba(15, 23, 42, 0.06);

  transition: box-shadow 0.35s ease, transform 0.35s ease;

}

.welcome-bar:hover {

  box-shadow: 0 10px 32px rgba(22, 119, 255, 0.1);

}



.wb-left {

  display: flex;

  align-items: center;

  gap: 16px;

  min-width: 0;

}



.wb-ava {

  width: 48px;

  height: 48px;

  border-radius: 14px;

  background: linear-gradient(135deg, #38bdf8, #1677ff);

  color: #fff;

  font-size: 18px;

  font-weight: 800;

  display: flex;

  align-items: center;

  justify-content: center;

  flex-shrink: 0;

  box-shadow: 0 4px 14px rgba(22, 119, 255, 0.35);

}



.wb-line1 {

  font-size: 17px;

  color: #262626;

  line-height: 1.35;

}

.wb-greet {

  font-weight: 600;

  color: #1677ff;

}

.wb-name {

  font-weight: 700;

}



.wb-line2 {

  margin-top: 4px;

  font-size: 13px;

  color: #8c8c8c;

  display: flex;

  align-items: center;

  flex-wrap: wrap;

  gap: 6px;

}

.wb-role {

  color: #595959;

  font-weight: 500;

}

.wb-dot {

  opacity: 0.45;

}



.wb-right {

  display: flex;

  align-items: center;

  gap: 12px;

  flex-shrink: 0;

}

.wb-badge {

  font-size: 12px;

  font-weight: 600;

  color: #1677ff;

  background: rgba(22, 119, 255, 0.1);

  padding: 6px 12px;

  border-radius: 999px;

  letter-spacing: 0.04em;

}

.wb-link {

  font-weight: 500;

}



.stat-grid {

  display: grid;

  grid-template-columns: repeat(5, 1fr);

  gap: 14px;

  margin-bottom: 18px;

}



.stat-card {

  background: #fff;

  border-radius: 12px;

  padding: 18px 16px;

  display: flex;

  align-items: center;

  gap: 14px;

  border: 1px solid rgba(0, 0, 0, 0.06);

  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);

  transition: transform 0.3s cubic-bezier(0.22, 1, 0.36, 1), box-shadow 0.3s ease, border-color 0.25s ease;

}

.stat-card:hover {

  transform: translateY(-3px);

  box-shadow: 0 12px 28px rgba(22, 119, 255, 0.12);

  border-color: rgba(22, 119, 255, 0.15);

}



.stat-ico {

  width: 46px;

  height: 46px;

  flex-shrink: 0;

  display: flex;

  align-items: center;

  justify-content: center;

  border-radius: 13px;

  color: #fff;

  font-size: 21px;

  line-height: 1;

}

.stat-body {

  min-width: 0;

}

.stat-num {

  font-size: 26px;

  font-weight: 800;

  color: #1677ff;

  line-height: 1.15;

  letter-spacing: -0.02em;

}

.stat-label {

  font-size: 13px;

  color: #8c8c8c;

  margin-top: 6px;

  line-height: 1.35;

}

.recent-box {

  padding-bottom: 8px;

}



.chart-row {

  margin-bottom: 0 !important;

}

.chart-box {

  background: #fff;

  border-radius: 12px;

  padding: 16px;

  margin-bottom: 16px;

  border: 1px solid rgba(0, 0, 0, 0.06);

  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);

}

.chart-box.wide {

  width: 100%;

}

.chart-title {

  font-size: 15px;

  font-weight: 600;

  color: #262626;

  margin-bottom: 4px;

}

.chart-hint {

  margin: 0 0 4px;

  font-size: 12px;

  color: #8c8c8c;

  line-height: 1.4;

}

.chart-dom {

  width: 100%;

  height: 280px;

}

.chart-dom.tall {

  height: 300px;

}



@media (max-width: 1200px) {

  .stat-grid {

    grid-template-columns: repeat(3, 1fr);

  }

}



@media (max-width: 768px) {

  .stat-grid {

    grid-template-columns: repeat(2, 1fr);

  }

  .welcome-bar {

    padding: 16px;

  }

}



@media (max-width: 480px) {

  .stat-grid {

    grid-template-columns: 1fr;

  }

}

</style>
