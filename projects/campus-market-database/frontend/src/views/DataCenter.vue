<script setup>
import { ref } from 'vue'
import * as api from '../api.js'
import { categoryLabel, statusLabel } from '../utils.js'

const tab = ref('basic')
const err = ref('')
const raw = ref(null)
const loading = ref(false)

async function run(path) {
  err.value = ''
  raw.value = null
  loading.value = true
  try {
    raw.value = await api.getQuery(path)
  } catch (e) {
    err.value = api.formatErr(e)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="page fade-up">
    <h2>查询中心</h2>
    <p class="muted">以下按钮调用后端 API，在数据库中执行对应查询或读取视图，结果展示在下方。</p>

    <div class="tabs card">
      <button :class="{ on: tab === 'basic' }" type="button" @click="tab = 'basic'">基本查询</button>
      <button :class="{ on: tab === 'join' }" type="button" @click="tab = 'join'">连接查询</button>
      <button :class="{ on: tab === 'agg' }" type="button" @click="tab = 'agg'">聚合分组</button>
      <button :class="{ on: tab === 'view' }" type="button" @click="tab = 'view'">视图</button>
    </div>

    <div v-if="err" class="card err">{{ err }}</div>

    <div v-show="tab === 'basic'" class="card panel">
      <h3>基本查询</h3>
      <div class="btn-row">
        <button class="btn btn-ghost" type="button" :disabled="loading" @click="run('/query/unsold')">
          所有未售出商品
        </button>
        <button class="btn btn-ghost" type="button" :disabled="loading" @click="run('/query/price-above?min=30')">
          价格大于 30
        </button>
        <button class="btn btn-ghost" type="button" :disabled="loading" @click="run('/query/daily-goods')">
          生活用品类（DailyGoods）
        </button>
        <button class="btn btn-ghost" type="button" :disabled="loading" @click="run('/query/seller/u001/items')">
          u001 发布的商品
        </button>
      </div>
      <div v-if="loading" class="muted">执行中…</div>
      <div v-else-if="raw && Array.isArray(raw)" class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>名称</th>
              <th>类别</th>
              <th>价格</th>
              <th>状态</th>
              <th>卖家</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="it in raw" :key="it.itemId">
              <td>{{ it.itemId }}</td>
              <td>{{ it.itemName }}</td>
              <td>{{ categoryLabel(it.category) }}</td>
              <td>¥ {{ Number(it.price).toFixed(2) }}</td>
              <td>{{ statusLabel(it.status) }}</td>
              <td>{{ it.sellerName }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <div v-show="tab === 'join'" class="card panel">
      <h3>连接查询</h3>
      <div class="btn-row">
        <button class="btn btn-ghost" type="button" :disabled="loading" @click="run('/join/sold-with-buyer')">
          已售商品 + 买家姓名
        </button>
        <button class="btn btn-ghost" type="button" :disabled="loading" @click="run('/join/order-details')">
          订单：商品名 + 买家 + 日期
        </button>
        <button class="btn btn-ghost" type="button" :disabled="loading" @click="run('/join/u001-sold-check')">
          u001 发布的商品是否被购买
        </button>
      </div>
      <div v-if="loading" class="muted">执行中…</div>
      <template v-else-if="raw && Array.isArray(raw)">
        <div v-if="raw.length && Object.prototype.hasOwnProperty.call(raw[0], 'purchased')" class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>商品</th>
                <th>买家</th>
                <th>已购</th>
                <th>买家 ID</th>
                <th>日期</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(r, idx) in raw" :key="idx">
                <td>{{ r.itemName }}</td>
                <td>{{ r.buyerName || '—' }}</td>
                <td>{{ r.purchased ? '是' : '否' }}</td>
                <td>{{ r.buyerId || '—' }}</td>
                <td>{{ r.orderDate || '—' }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <div v-else-if="raw.length && raw[0].orderDate" class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>商品名</th>
                <th>买家名</th>
                <th>日期</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(r, idx) in raw" :key="idx">
                <td>{{ r.itemName }}</td>
                <td>{{ r.buyerName }}</td>
                <td>{{ r.orderDate }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <div v-else class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>商品</th>
                <th>买家</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(r, idx) in raw" :key="idx">
                <td>{{ r.itemName }} <span class="muted">({{ r.itemId }})</span></td>
                <td>{{ r.buyerName }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </template>
    </div>

    <div v-show="tab === 'agg'" class="card panel">
      <h3>聚合与分组</h3>
      <button class="btn btn-primary" type="button" :disabled="loading" @click="run('/stats/summary')">
        加载统计
      </button>
      <div v-if="loading" class="muted">执行中…</div>
      <div v-else-if="raw && raw.totalItems !== undefined" class="agg">
        <div class="stat card inner">
          <span class="label">商品总数</span>
          <strong>{{ raw.totalItems }}</strong>
        </div>
        <div class="stat card inner">
          <span class="label">平均价格</span>
          <strong>¥ {{ Number(raw.averagePrice).toFixed(2) }}</strong>
        </div>
        <div class="card inner wide">
          <span class="label">每类数量</span>
          <ul>
            <li v-for="c in raw.categoryCounts" :key="c.category">
              {{ categoryLabel(c.category) }}（{{ c.category }}）：<strong>{{ c.count }}</strong> 件
            </li>
          </ul>
        </div>
        <div class="card inner wide">
          <span class="label">发布商品最多的用户</span>
          <ul>
            <li v-for="t in raw.topSellersByItemCount" :key="t.userId">
              {{ t.userName }}（{{ t.userId }}）— {{ t.itemCount }} 件
            </li>
          </ul>
        </div>
      </div>
    </div>

    <div v-show="tab === 'view'" class="card panel">
      <h3>数据库视图</h3>
      <div class="btn-row">
        <button class="btn btn-ghost" type="button" :disabled="loading" @click="run('/views/sold')">
          已售商品视图 v_sold_items
        </button>
        <button class="btn btn-ghost" type="button" :disabled="loading" @click="run('/views/unsold')">
          未售商品视图 v_unsold_items
        </button>
      </div>
      <div v-if="loading" class="muted">执行中…</div>
      <div v-else-if="raw && Array.isArray(raw) && raw.length && raw[0].buyerId !== undefined && !raw[0].itemId" class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>商品名</th>
              <th>买家 ID</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(r, idx) in raw" :key="idx">
              <td>{{ r.itemName }}</td>
              <td>{{ r.buyerId }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-else-if="raw && Array.isArray(raw)" class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>名称</th>
              <th>类别</th>
              <th>价格</th>
              <th>卖家</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="it in raw" :key="it.itemId">
              <td>{{ it.itemId }}</td>
              <td>{{ it.itemName }}</td>
              <td>{{ categoryLabel(it.category) }}</td>
              <td>¥ {{ Number(it.price).toFixed(2) }}</td>
              <td>{{ it.sellerName }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>

<style scoped>
h2 {
  margin: 0 0 0.35rem;
}
h3 {
  margin: 0 0 1rem;
  font-size: 1rem;
}
.tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  margin-bottom: 1rem;
  padding: 0.65rem;
}
.tabs button {
  border: 1px solid var(--border);
  background: #f3f4f6;
  color: var(--text-muted);
  border-radius: 999px;
  padding: 0.45rem 1rem;
  font-family: inherit;
  font-weight: 600;
  cursor: pointer;
}
.tabs button.on {
  color: #fff;
  background: var(--primary);
  border-color: var(--primary);
}
.panel {
  margin-bottom: 1rem;
}
.btn-row {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  margin-bottom: 1rem;
}
.agg {
  display: grid;
  gap: 0.75rem;
}
.stat strong {
  font-size: 1.65rem;
  display: block;
  margin-top: 0.25rem;
}
.label {
  font-size: 0.72rem;
  text-transform: uppercase;
  letter-spacing: 0.08em;
  color: var(--text-muted);
}
.inner {
  padding: 1rem 1.1rem;
}
.inner ul {
  margin: 0.5rem 0 0;
  padding-left: 1.1rem;
}
.inner li {
  margin: 0.35rem 0;
}
.wide {
  grid-column: 1 / -1;
}
@media (min-width: 640px) {
  .agg {
    grid-template-columns: 1fr 1fr;
  }
}
</style>
