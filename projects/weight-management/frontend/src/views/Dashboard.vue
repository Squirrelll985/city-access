<template>
  <div>
    <div class="page-head"><div><span class="eyebrow">YOUR DAILY RHYTHM</span><h1>健康总览</h1><p>{{ todayLabel }} · 每一次记录，都是照顾自己的方式。</p></div><el-button class="primary-button" type="primary" @click="$router.push('/weights')"><el-icon><Plus /></el-icon>记录体重</el-button></div>
    <section class="banner"><span class="banner-flower">❋</span><h2>{{ greeting }}，{{ displayName }} ☀</h2><p>今天也为自己留一点时间。稳健的改变，来自每天一点点的好习惯。</p><div class="progress-line"><span>今日热量预算</span><el-progress :percentage="caloriePercent" :show-text="false" color="#88a982" /><b>{{ number(data.todayIntake) }} / {{ number(data.tdee) }} kcal</b></div></section>
    <div class="stat-grid">
      <article class="card stat-card"><div class="stat-label"><span class="stat-icon"><el-icon><ScaleToOriginal /></el-icon></span>当前体重</div><div class="stat-value">{{ data.currentWeight ?? '--' }}<small>kg</small></div><div class="stat-foot">目标 {{ data.targetWeight ?? '--' }} kg</div></article>
      <article class="card stat-card"><div class="stat-label"><span class="stat-icon amber"><el-icon><Aim /></el-icon></span>距离目标</div><div class="stat-value">{{ data.weightRemaining ?? '--' }}<small>kg</small></div><div class="stat-foot">按自己的节奏前进</div></article>
      <article class="card stat-card"><div class="stat-label"><span class="stat-icon blue"><el-icon><Bowl /></el-icon></span>今日摄入</div><div class="stat-value">{{ number(data.todayIntake) }}<small>kcal</small></div><div class="stat-foot">基础代谢 {{ number(data.bmr) }} kcal</div></article>
      <article class="card stat-card"><div class="stat-label"><span class="stat-icon rose"><el-icon><Bicycle /></el-icon></span>运动消耗</div><div class="stat-value">{{ number(data.todayExercise) }}<small>kcal</small></div><div class="stat-foot">热量差 {{ number(data.calorieDeficit) }} kcal</div></article>
    </div>
    <div class="grid-2">
      <section class="card panel"><div class="panel-title"><div><h3>体重变化</h3><p>用趋势看见每一步的坚持</p></div><el-button text @click="$router.push('/weights')">查看记录 <el-icon><ArrowRight /></el-icon></el-button></div><div ref="chartEl" class="chart"></div></section>
      <section class="card panel"><div class="panel-title"><div><h3>今日记录</h3><p>饮食与运动的小结</p></div><el-tag effect="plain" round>{{ todayLabel }}</el-tag></div><div class="daily-list"><div class="daily-row"><div class="daily-icon meal"><el-icon><KnifeFork /></el-icon></div><div class="daily-copy"><b>饮食记录</b><small>{{ meals.length ? meals.map(x=>x.foodName).slice(0,2).join('、') : '还没有饮食记录' }}</small></div><strong>{{ meals.length }}<small> 项</small></strong></div><div class="daily-row"><div class="daily-icon workout"><el-icon><Bicycle /></el-icon></div><div class="daily-copy"><b>运动记录</b><small>{{ workouts.length ? workouts.map(x=>x.exerciseName).slice(0,2).join('、') : '今天还没有运动记录' }}</small></div><strong>{{ workouts.length }}<small> 项</small></strong></div></div><div class="quick-actions"><el-button @click="$router.push('/diet')"><el-icon><CirclePlus /></el-icon>添加饮食</el-button><el-button @click="$router.push('/exercise')"><el-icon><Promotion /></el-icon>记录运动</el-button></div></section>
    </div>
    <section class="card panel"><div class="panel-title"><div><h3>温柔提醒</h3><p>为正在进行的计划留意时间</p></div><el-button text @click="$router.push('/plans')">管理计划 <el-icon><ArrowRight /></el-icon></el-button></div><div v-if="reminders.length" class="reminders"><div v-for="item in reminders" :key="item.planId" class="reminder"><span class="reminder-dot"></span><div><b>{{ item.name }}</b><small>距离计划结束还有 {{ item.daysLeft }} 天</small></div><el-icon><ArrowRight /></el-icon></div></div><div v-else class="empty-inline"><span>✿</span>暂时没有临近截止的计划，继续保持舒服的节奏。</div></section>
  </div>
</template>
<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import api, { rowsOf } from '../api'
const data = ref({}), meals = ref([]), workouts = ref([]), weights = ref([]), reminders = ref([]), chartEl = ref(null)
let chart
const user = JSON.parse(localStorage.getItem('campus_user') || '{}')
const displayName = computed(() => user.realName || user.real_name || user.username || '朋友')
const h = new Date().getHours(), greeting = h < 11 ? '早上好' : h < 18 ? '下午好' : '晚上好'
const todayLabel = new Intl.DateTimeFormat('zh-CN',{year:'numeric',month:'long',day:'numeric',weekday:'long'}).format(new Date())
const number = value => Number(value || 0).toLocaleString('zh-CN',{maximumFractionDigits:1})
const caloriePercent = computed(() => Math.min(100, Math.round(Number(data.value.todayIntake || 0) / Math.max(1, Number(data.value.tdee || 1800)) * 100)))
async function load(){
  const results = await Promise.allSettled([api.get('/dashboard'), api.get('/weights',{params:{size:100}})])
  if(results[0].status==='fulfilled'){data.value=results[0].value||{};meals.value=data.value.meals||[];workouts.value=data.value.workouts||[];reminders.value=data.value.reminders||[]}
  if(results[1].status==='fulfilled') weights.value=rowsOf(results[1].value)
  await nextTick(); draw()
}
function draw(){if(!chartEl.value)return;chart?.dispose();chart=echarts.init(chartEl.value);const sorted=[...weights.value].reverse();chart.setOption({grid:{left:38,right:15,top:22,bottom:28},tooltip:{trigger:'axis',valueFormatter:v=>`${v} kg`},xAxis:{type:'category',boundaryGap:false,data:sorted.map(x=>String(x.recordDate||'').slice(5)),axisLine:{lineStyle:{color:'#e6ece4'}},axisLabel:{color:'#9ba69b',fontSize:10}},yAxis:{type:'value',scale:true,axisLabel:{color:'#a5ada4',fontSize:9},splitLine:{lineStyle:{color:'#eff2ed'}}},series:[{type:'line',smooth:true,symbol:'circle',symbolSize:7,data:sorted.map(x=>x.weight),lineStyle:{color:'#83a582',width:3},itemStyle:{color:'#83a582',borderColor:'#fff',borderWidth:2},areaStyle:{color:new echarts.graphic.LinearGradient(0,0,0,1,[{offset:0,color:'rgba(131,165,130,.22)'},{offset:1,color:'rgba(131,165,130,.015)'}])}}]})}
function resize(){chart?.resize()}
onMounted(()=>{load();window.addEventListener('resize',resize)})
onBeforeUnmount(()=>{window.removeEventListener('resize',resize);chart?.dispose()})
</script>
<style scoped>
.daily-list{display:grid;gap:5px}.daily-row{display:flex;align-items:center;gap:11px;padding:13px 0;border-bottom:1px solid #f0f2ee}.daily-icon{width:36px;height:36px;border-radius:11px;display:grid;place-items:center}.daily-icon.meal{color:#b88e61;background:#f8f0e5}.daily-icon.workout{color:#719092;background:#eaf1f1}.daily-copy{flex:1;min-width:0}.daily-copy b,.daily-copy small{display:block}.daily-copy b{font-size:11px}.daily-copy small{font-size:9px;color:#a3aca3;margin-top:4px}.daily-row>strong{font-size:16px;color:#5b725e}.daily-row>strong small{font-size:9px;font-weight:400;color:#9aa49a}.quick-actions{display:flex;gap:8px;margin-top:15px}.quick-actions .el-button{border-radius:8px;color:#6c856e;font-size:10px}.reminders{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px}.reminder{display:flex;align-items:center;gap:10px;padding:13px;background:#f8faf6;border-radius:10px}.reminder-dot{width:8px;height:8px;border-radius:50%;background:#d5a276}.reminder div{flex:1}.reminder b,.reminder small{display:block}.reminder b{font-size:11px}.reminder small{font-size:9px;color:#a1aaa1;margin-top:4px}.reminder .el-icon{color:#a7b0a6}.empty-inline{padding:15px 0;color:#9da89c;font-size:11px}.empty-inline span{color:#90aa8c;font-size:18px;margin-right:9px}
@media(max-width:760px){.reminders{grid-template-columns:1fr}.stat-grid{gap:9px}.stat-card{padding:14px}}
</style>
