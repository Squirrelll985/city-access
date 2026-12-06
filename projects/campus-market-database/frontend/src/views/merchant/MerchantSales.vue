<script setup>
import { onMounted, ref } from 'vue'
import * as api from '../../api.js'

const rows = ref([])
const err = ref('')

onMounted(async () => {
  try {
    rows.value = await api.merchantSales({})
  } catch (e) {
    err.value = api.formatErr(e)
  }
})
</script>

<template>
  <div>
    <h2 class="h">成交订单</h2>
    <p class="muted">展示本商家作为卖家的成交记录（orders ⋈ item ⋈ user）。</p>
    <p v-if="err" class="err">{{ err }}</p>
    <div class="table-wrap card">
      <table>
        <thead>
          <tr>
            <th>订单</th>
            <th>商品</th>
            <th>成交价</th>
            <th>买家</th>
            <th>日期</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="o in rows" :key="o.orderId">
            <td>{{ o.orderId }}</td>
            <td>{{ o.itemName }}</td>
            <td class="price">¥ {{ Number(o.price).toFixed(2) }}</td>
            <td>{{ o.buyerName }}（{{ o.buyerId }}）</td>
            <td>{{ o.orderDate }}</td>
          </tr>
          <tr v-if="!rows.length">
            <td colspan="5" class="empty">暂无成交，先去「我的货源」上架商品吧</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<style scoped>
.h {
  margin: 0 0 0.5rem;
}
.price {
  color: #e11d48;
  font-weight: 600;
}
.empty {
  text-align: center;
  color: var(--text-muted);
  padding: 1.25rem;
}
</style>
