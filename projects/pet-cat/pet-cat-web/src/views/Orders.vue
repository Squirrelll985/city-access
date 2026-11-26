<template>
  <div class="orders">
    <section class="hero-band">
      <div class="wrap">
        <div class="crumb">
          <router-link to="/">首页</router-link>
          <i>/</i>
          <span>我的订单</span>
        </div>
        <div class="hero-main">
          <div>
            <p class="kicker">ORDERS · 我的订单</p>
            <h1 class="display">我的订单</h1>
            <p class="hero-desc">付款、待发货、收货都在这里跟进。遇到问题可以带着订单号联系客服。</p>
          </div>
          <div class="hero-side">
            <div class="side-item">
              <b class="mono">{{ total }}</b>
              <span>笔订单</span>
            </div>
            <router-link to="/profile" class="btn btn-ghost btn-sm">个人中心</router-link>
          </div>
        </div>
      </div>
    </section>

    <div class="wrap page-body">
      <div class="tabs">
        <button
          v-for="t in tabs"
          :key="t.label"
          class="tab"
          :class="{ on: status === t.value }"
          @click="switchTab(t.value)"
        >
          {{ t.label }}
        </button>
      </div>

      <div v-loading="loading" class="order-list">
        <article v-for="o in orders" :key="o.id" class="order card">
          <div class="o-head">
            <span class="o-no mono">{{ o.orderNo }}</span>
            <span class="o-time">{{ fmt(o.createTime) }}</span>
            <span class="o-status" :class="'s' + o.status">{{ statusText(o.status) }}</span>
          </div>

          <div class="o-body">
            <div class="o-goods">
              <div class="thumbs">
                <router-link
                  v-for="(it, i) in (o.itemList || []).slice(0, 4)"
                  :key="i"
                  :to="it.productId ? `/shop/${it.productId}` : '/shop'"
                  class="o-thumb"
                  :title="it.productName"
                >
                  <img :src="it.productCover || '/upload/product/1.jpg'" :alt="it.productName" />
                  <span class="qty">×{{ it.quantity }}</span>
                </router-link>
              </div>
              <div class="o-summary">
                <p class="o-name clamp-2">{{ names(o) }}</p>
                <p class="o-count">共 {{ countOf(o) }} 件，{{ fmt(o.createTime).slice(0, 10) }} 下单</p>
              </div>
            </div>

            <div class="o-money">
              <p class="amount price"><small>¥</small>{{ Number(o.payAmount).toFixed(2) }}</p>
              <p class="freight">{{ Number(o.freight) > 0 ? '含运费 ¥' + Number(o.freight).toFixed(2) : '已包邮' }}</p>
            </div>
          </div>

          <div class="o-foot">
            <span class="o-addr">寄往 {{ o.receiver }} · {{ o.address }}</span>
            <div class="o-actions">
              <template v-if="o.status === 0">
                <button class="btn btn-sm" @click="pay(o)">去支付</button>
                <button class="btn btn-sm btn-ghost" @click="cancel(o)">取消订单</button>
              </template>
              <template v-else-if="o.status === 1">
                <button class="btn btn-sm btn-ghost" @click="cancel(o)">取消订单</button>
                <span class="o-hint">商家正在打包，一般 48 小时内发出</span>
              </template>
              <template v-else-if="o.status === 2">
                <button class="btn btn-sm" @click="confirm(o)">确认收货</button>
                <span class="o-hint">收到后请先检查包装和保质期</span>
              </template>
              <template v-else-if="o.status === 3">
                <button class="btn btn-sm btn-ghost" @click="buyAgain(o)">再来一单</button>
                <span class="o-hint">订单已完成，感谢支持</span>
              </template>
              <span v-else class="o-hint">订单已关闭</span>
            </div>
          </div>
        </article>
      </div>

      <div v-if="!loading && !orders.length" class="empty">
        <div class="icon">📦</div>
        <p class="empty-title">{{ status === null ? '还没有下过单' : '这个状态下暂时没有订单' }}</p>
        <p class="empty-sub">猫粮、猫砂这些早晚都要买，可以先去商城看看</p>
        <router-link to="/shop" class="btn">去商城逛逛</router-link>
      </div>

      <div v-if="total > size" class="pager">
        <el-pagination
          background
          layout="prev, pager, next"
          :total="total"
          :page-size="size"
          :current-page="page"
          @current-change="onPage"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { addCart, cancelOrder, confirmOrder, getOrders, payOrder } from '../api'
import { useUserStore } from '../store/user'

const router = useRouter()
const store = useUserStore()

const tabs = [
  { label: '全部', value: null },
  { label: '待付款', value: 0 },
  { label: '待发货', value: 1 },
  { label: '待收货', value: 2 },
  { label: '已完成', value: 3 },
  { label: '已取消', value: 4 }
]

const orders = ref([])
const total = ref(0)
const page = ref(1)
const size = 5
const status = ref(null)
const loading = ref(true)

function statusText(s) {
  return { 0: '待付款', 1: '待发货', 2: '待收货', 3: '已完成', 4: '已取消' }[s] || '未知'
}

function fmt(v) {
  if (!v) return '—'
  return String(v).replace('T', ' ').slice(0, 16)
}

function names(o) {
  const list = o.itemList || []
  if (!list.length) return '订单商品'
  const first = list[0].productName
  return list.length > 1 ? `${first} 等 ${list.length} 种商品` : first
}

function countOf(o) {
  return (o.itemList || []).reduce((s, i) => s + (i.quantity || 0), 0)
}

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size }
    if (status.value !== null) params.status = status.value
    const res = await getOrders(params)
    const d = res.data || {}
    orders.value = d.records || []
    total.value = d.total || 0
  } catch (e) {
    orders.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function switchTab(v) {
  status.value = v
  page.value = 1
  load()
}

function onPage(p) {
  page.value = p
  load()
  window.scrollTo({ top: 240, behavior: 'smooth' })
}

async function pay(o) {
  try {
    await ElMessageBox.confirm(
      `这是演示环境，不会真实扣款。确认支付 ¥${Number(o.payAmount).toFixed(2)} 吗？`,
      '确认支付',
      { confirmButtonText: '确认支付', cancelButtonText: '稍后再付', type: 'info' }
    )
  } catch (e) {
    return
  }
  try {
    await payOrder(o.id)
    ElMessage.success('支付成功，商家会尽快发货')
    load()
  } catch (e) {
    /* 支付失败的原因由请求拦截器提示 */
  }
}

async function cancel(o) {
  try {
    await ElMessageBox.confirm('取消后商品会退回库存，确定取消这笔订单吗？', '取消订单', {
      confirmButtonText: '取消订单',
      cancelButtonText: '保留订单',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await cancelOrder(o.id)
    ElMessage.success('订单已取消')
    load()
  } catch (e) {
    /* 取消失败的原因由请求拦截器提示 */
  }
}

async function confirm(o) {
  try {
    await ElMessageBox.confirm('确认已经收到商品了吗？确认后订单会标记为已完成。', '确认收货', {
      confirmButtonText: '确认收货',
      cancelButtonText: '还没收到',
      type: 'info'
    })
  } catch (e) {
    return
  }
  try {
    await confirmOrder(o.id)
    ElMessage.success('已确认收货')
    load()
  } catch (e) {
    /* 确认失败的原因由请求拦截器提示 */
  }
}

async function buyAgain(o) {
  const list = o.itemList || []
  if (!list.length) return
  try {
    for (const it of list) {
      if (!it.productId) continue
      await addCart({ productId: it.productId, quantity: it.quantity || 1 })
    }
    store.refreshCart()
    ElMessage.success('已重新加入购物车')
    router.push('/cart')
  } catch (e) {
    /* 拦截器已提示 */
  }
}

load()
</script>

<style scoped>
.hero-band {
  position: relative;
  padding: 28px 0 34px;
  background: linear-gradient(150deg, #fdf8f2 0%, #f6efe5 100%);
  border-bottom: 1px solid var(--line);
  overflow: hidden;
}

.hero-band::before {
  content: '';
  position: absolute;
  right: -80px;
  top: -190px;
  width: 430px;
  height: 430px;
  border-radius: 50%;
  background: #f6d8c3;
  filter: blur(95px);
  opacity: 0.5;
}

.hero-band .wrap {
  position: relative;
  z-index: 1;
}

.crumb {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12.5px;
  color: var(--ink-3);
}

.crumb a:hover {
  color: var(--orange);
}

.crumb i {
  font-style: normal;
  color: var(--ink-4);
}

.hero-main {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 30px;
  margin-top: 20px;
}

.kicker {
  font-size: 11.5px;
  letter-spacing: 3.2px;
  color: var(--orange);
}

.hero-main h1 {
  font-size: 38px;
  letter-spacing: 2px;
  margin-top: 8px;
}

.hero-desc {
  margin-top: 8px;
  font-size: 13.5px;
  color: var(--ink-3);
}

.hero-side {
  display: flex;
  align-items: center;
  gap: 24px;
  padding-bottom: 2px;
}

.side-item {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
}

.side-item b {
  font-size: 26px;
  color: var(--ink);
  line-height: 1.1;
}

.side-item span {
  font-size: 11.5px;
  color: var(--ink-3);
}

.page-body {
  padding: 32px 0 80px;
}

.tabs {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  margin-bottom: 22px;
}

.tab {
  height: 38px;
  padding: 0 20px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: #fff;
  font-size: 13.5px;
  color: var(--ink-2);
  transition: all 0.2s;
}

.tab:hover {
  border-color: var(--orange);
  color: var(--orange);
}

.tab.on {
  background: var(--ink);
  border-color: var(--ink);
  color: #fff;
  font-weight: 700;
}

.order-list {
  min-height: 140px;
}

.order {
  padding: 0 26px;
  margin-bottom: 18px;
  overflow: hidden;
}

.o-head {
  display: flex;
  align-items: center;
  gap: 20px;
  height: 50px;
  border-bottom: 1px solid var(--line);
}

.o-no {
  font-size: 12.5px;
  letter-spacing: 0.6px;
  color: var(--ink-2);
}

.o-time {
  font-size: 12px;
  color: var(--ink-4);
}

.o-status {
  margin-left: auto;
  font-size: 12.5px;
  font-weight: 700;
}

.o-status.s0 {
  color: var(--orange-d);
}

.o-status.s1 {
  color: #966a13;
}

.o-status.s2 {
  color: #4c7a58;
}

.o-status.s3 {
  color: var(--ink-2);
}

.o-status.s4 {
  color: var(--ink-4);
}

.o-body {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 18px 0;
}

.o-goods {
  display: flex;
  align-items: center;
  gap: 18px;
  min-width: 0;
}

.thumbs {
  display: flex;
  gap: 10px;
  flex: 0 0 auto;
}

.o-thumb {
  position: relative;
  width: 76px;
  height: 76px;
  border-radius: 12px;
  overflow: hidden;
  background: var(--cream-2);
  display: block;
}

.o-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.o-thumb .qty {
  position: absolute;
  right: 0;
  bottom: 0;
  padding: 0 5px;
  background: rgba(30, 25, 20, 0.62);
  color: #fff;
  font-size: 10.5px;
  border-top-left-radius: 6px;
}

.o-summary {
  min-width: 0;
}

.o-name {
  font-size: 13.5px;
  color: var(--ink);
  font-weight: 700;
  line-height: 1.65;
  max-width: 320px;
}

.o-count {
  font-size: 11.5px;
  color: var(--ink-4);
  margin-top: 4px;
}

.o-money {
  text-align: right;
  flex: 0 0 auto;
}

.amount {
  font-size: 22px;
  line-height: 1.2;
}

.freight {
  font-size: 11.5px;
  color: var(--ink-4);
  margin-top: 2px;
}

.o-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  padding: 12px 0 16px;
  border-top: 1px dashed var(--line);
}

.o-addr {
  font-size: 11.5px;
  color: var(--ink-4);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.o-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: 0 0 auto;
}

.o-hint {
  font-size: 11.5px;
  color: var(--ink-4);
}

.empty-title {
  font-size: 17px;
  color: var(--ink);
  font-weight: 700;
}

.empty-sub {
  font-size: 13px;
  margin: 6px 0 20px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 34px;
}

@media (max-width: 900px) {
  .o-body {
    flex-direction: column;
    align-items: flex-start;
  }

  .o-foot {
    flex-direction: column;
    align-items: flex-start;
  }

  .o-name {
    max-width: 100%;
  }

  .o-addr {
    white-space: normal;
  }

  .hero-side {
    display: none;
  }
}
</style>
