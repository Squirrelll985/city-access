<script setup>
import { onMounted, ref } from 'vue'
import * as api from '../../api.js'

const rows = ref([])
const err = ref('')

onMounted(async () => {
  try {
    rows.value = await api.getOrders()
  } catch (e) {
    err.value = api.formatErr(e)
  }
})
</script>

<template>
  <div>
    <h2>订单管理</h2>
    <p class="muted">全站成交订单一览（仅管理员可访问）。</p>
    <p v-if="err" class="err">{{ err }}</p>
    <div class="table-wrap">
      <table>
        <thead>
          <tr>
            <th>订单</th>
            <th>商品</th>
            <th>成交价</th>
            <th>卖家</th>
            <th>买家</th>
            <th>日期</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="o in rows" :key="o.orderId">
            <td>{{ o.orderId }}</td>
            <td>{{ o.itemName }}</td>
            <td class="price">¥ {{ Number(o.price).toFixed(2) }}</td>
            <td>{{ o.sellerName }}</td>
            <td>{{ o.buyerName }}</td>
            <td>{{ o.orderDate }}</td>
          </tr>
          <tr v-if="!rows.length">
            <td colspan="6" class="empty">暂无订单</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<style scoped>
h2 {
  margin: 0 0 0.5rem;
}
.muted {
  margin-bottom: 1rem;
  font-size: 0.88rem;
}
.price {
  color: #e11d48;
  font-weight: 600;
}
.empty {
  text-align: center;
  color: var(--text-muted);
}
</style>
