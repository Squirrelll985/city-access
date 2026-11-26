<script setup>
const cards = [
  { title: '多维匹配', text: '结合技能、评价、区域和可用性推荐服务人员' },
  { title: '订单全程可追踪', text: '从提交、确认到服务完成，状态流转清晰可见' },
  { title: '服务人员集中管理', text: '管理员统一维护技能、区域和接单状态' },
]
</script>

<template>
  <section class="hero">
    <div>
      <p class="eyebrow">HOME SERVICE PLATFORM</p>
      <h1>把家政服务<br /><em>预约得更明白</em></h1>
      <p class="lead">
        服务项目、服务人员和订单状态集中管理，帮助用户快速找到合适的服务人员，
        也让每一笔预约都有记录、有状态、有反馈。
      </p>
      <RouterLink class="primary" to="/services">开始预约</RouterLink>
    </div>
    <div class="hero-art">
      <div class="circle"></div>
      <div class="hero-card">今日可预约<br /><strong>6</strong> 位服务人员</div>
    </div>
  </section>
  <section class="cards">
    <article v-for="card in cards" :key="card.title">
      <h3>{{ card.title }}</h3>
      <p>{{ card.text }}</p>
    </article>
  </section>
</template>
