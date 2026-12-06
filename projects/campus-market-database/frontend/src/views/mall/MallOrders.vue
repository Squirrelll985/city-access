<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import * as api from '../../api.js'
import { useAuth } from '../../auth.js'

const route = useRoute()
const router = useRouter()
const { profile, isLoggedIn } = useAuth()

const tab = ref('all')
const orders = ref([])
const err = ref('')
const loading = ref(true)

const highlightId = computed(() => route.query.highlight?.toString() || '')

onMounted(async () => {
  if (!isLoggedIn.value || (profile.value?.role !== 'USER' && profile.value?.role !== 'ADMIN')) {
    router.replace({ path: '/login', query: { redirect: '/mall/orders' } })
    return
  }
  try {
    orders.value = await api.getMyOrders()
  } catch (e) {
    err.value = api.formatErr(e)
  } finally {
    loading.value = false
  }
})

const mine = computed(() => {
  if (tab.value === 'done') {
    return orders.value
  }
  return orders.value
})

const stats = computed(() => ({
  total: orders.value.length,
  amount: orders.value.reduce((s, o) => s + Number(o.price || 0), 0),
}))
</script>

<template>
  <div class="orders-page">
    <button type="button" class="btn btn-ghost back" @click="router.push('/mall')">← 返回商城</button>
    <h2 class="title">我的订单</h2>
    <p class="muted sub">共 {{ stats.total }} 笔，累计 ¥ {{ stats.amount.toFixed(2) }}</p>

    <div class="tabs">
      <button :class="{ on: tab === 'all' }" type="button" @click="tab = 'all'">全部订单</button>
      <button :class="{ on: tab === 'done' }" type="button" @click="tab = 'done'">已完成</button>
    </div>
    <p v-if="err" class="err">{{ err }}</p>
    <div v-if="loading" class="muted">加载中…</div>
    <div v-else class="table-wrap card">
      <table>
        <thead>
          <tr>
            <th>订单编号</th>
            <th>商品</th>
            <th>成交价</th>
            <th>卖家</th>
            <th>下单时间</th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="o in mine"
            :key="o.orderId"
            :class="{ highlight: o.orderId === highlightId }"
          >
            <td>{{ o.orderId }}</td>
            <td>
              <RouterLink :to="`/mall/items/${o.itemId}`">{{ o.itemName }}</RouterLink>
            </td>
            <td class="price">¥ {{ Number(o.price).toFixed(2) }}</td>
            <td>{{ o.sellerName }}</td>
            <td>{{ o.orderDate }}</td>
          </tr>
          <tr v-if="!mine.length">
            <td colspan="5" class="empty">
              暂无订单，去
              <RouterLink to="/mall/items">逛逛商品</RouterLink>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <p class="muted foot">
      说明：购买成功后会写入 <code>orders</code> 表，并将对应商品 <code>status</code> 置为已售（事务保证一致性）。
    </p>
  </div>
</template>

<style scoped>
.orders-page {
  padding-bottom: 2rem;
}
.back {
  margin-bottom: 0.75rem;
}
.title {
  margin: 0;
  font-size: 1.2rem;
}
.sub {
  margin: 0.25rem 0 1rem;
  font-size: 0.88rem;
}
.tabs {
  display: flex;
  gap: 0.5rem;
  margin-bottom: 1rem;
}
.tabs button {
  border: none;
  background: #f3f4f6;
  padding: 0.45rem 1rem;
  border-radius: 999px;
  cursor: pointer;
  font: inherit;
  color: var(--text-muted);
}
.tabs button.on {
  background: #ccfbf1;
  color: #0f766e;
  font-weight: 700;
}
.price {
  color: #e11d48;
  font-weight: 600;
}
tr.highlight {
  background: #f0fdfa;
}
.empty {
  text-align: center;
  color: var(--text-muted);
  padding: 1.5rem;
}
.foot {
  margin-top: 1rem;
  font-size: 0.82rem;
}
code {
  font-size: 0.85em;
  color: #0d9488;
}
</style>
