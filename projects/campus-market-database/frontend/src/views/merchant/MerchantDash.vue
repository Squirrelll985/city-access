<script setup>
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import * as api from '../../api.js'
import { useAuth } from '../../auth.js'

const { profile } = useAuth()
const dash = ref(null)
const err = ref('')

onMounted(async () => {
  try {
    dash.value = await api.merchantDashboard({})
  } catch (e) {
    err.value = api.formatErr(e)
  }
})
</script>

<template>
  <div>
    <h2 class="h">经营概览</h2>
    <p class="muted">创新点：实时汇总「上架 / 已售 / 成交额」，数据来自数据库聚合。</p>
    <p v-if="err" class="err">{{ err }}</p>
    <div v-if="dash" class="cards">
      <div class="card k">
        <span>上架总数</span>
        <strong>{{ dash.listedCount }}</strong>
      </div>
      <div class="card k">
        <span>已售出</span>
        <strong>{{ dash.soldCount }}</strong>
      </div>
      <div class="card k">
        <span>在售中</span>
        <strong>{{ dash.unsoldCount }}</strong>
      </div>
      <div class="card k">
        <span>成交总额</span>
        <strong>¥ {{ Number(dash.salesRevenue).toFixed(2) }}</strong>
      </div>
    </div>
    <p class="muted tip">当前账号：{{ profile?.userId }} — 商家仅可操作自己发布的商品。</p>
    <div class="quick">
      <RouterLink to="/merchant/items" class="btn btn-primary">去上架商品</RouterLink>
      <RouterLink to="/merchant/sales" class="btn btn-ghost">查看成交</RouterLink>
      <RouterLink to="/mall" class="btn btn-ghost">逛商城前台</RouterLink>
    </div>
  </div>
</template>

<style scoped>
.h {
  margin: 0 0 0.5rem;
}
.cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 1rem;
  margin-top: 1rem;
}
.k {
  padding: 1rem 1.1rem;
}
.k span {
  display: block;
  font-size: 0.78rem;
  color: var(--text-muted);
  margin-bottom: 0.35rem;
}
.k strong {
  font-size: 1.45rem;
  color: var(--primary);
}
.tip {
  margin-top: 1.25rem;
  font-size: 0.85rem;
}
.quick {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  margin-top: 1rem;
}
</style>
