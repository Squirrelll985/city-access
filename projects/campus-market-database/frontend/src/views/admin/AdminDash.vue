<script setup>
import { onMounted, ref } from 'vue'
import * as api from '../../api.js'

const dash = ref(null)
const err = ref('')

onMounted(async () => {
  try {
    dash.value = await api.adminDashboard()
  } catch (e) {
    err.value = api.formatErr(e)
  }
})
</script>

<template>
  <div>
    <h2>控制台</h2>
    <p class="muted">{{ dash?.tip }}</p>
    <p v-if="err" class="err">{{ err }}</p>
    <div v-if="dash" class="grid">
      <div class="card k">
        <span>注册用户</span>
        <strong>{{ dash.userCount }}</strong>
      </div>
      <div class="card k">
        <span>商品总数</span>
        <strong>{{ dash.stats.totalItems }}</strong>
      </div>
      <div class="card k">
        <span>平均价格</span>
        <strong>¥ {{ Number(dash.stats.averagePrice).toFixed(2) }}</strong>
      </div>
    </div>
    <p class="muted block">创新：公告为内存公告板（管理员发布即时展示在商城首页）；业务数据仍全部来自 MySQL。</p>
  </div>
</template>

<style scoped>
h2 {
  margin: 0 0 0.5rem;
}
.grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 1rem;
  margin-top: 1rem;
}
.k {
  padding: 1rem;
}
.k span {
  font-size: 0.78rem;
  color: var(--text-muted);
}
.k strong {
  font-size: 1.4rem;
  color: #0369a1;
}
.block {
  margin-top: 1.25rem;
  line-height: 1.6;
}
</style>
