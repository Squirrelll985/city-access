<template>
  <div class="orders">
    <div class="tabs">
      <span
        v-for="t in tabs"
        :key="t.value"
        class="tab"
        :class="{ on: status === t.value }"
        @click="pick(t.value)"
      >
        {{ t.label }}
        <el-badge v-if="t.count" :value="t.count" class="tab-badge" />
      </span>
    </div>

    <div v-loading="loading" class="order-list">
      <div class="order" v-for="o in list" :key="o.id">
        <div class="order-head">
          <span class="no">订单号：{{ o.orderNo }}</span>
          <span class="time">{{ o.createTime }}</span>
          <span class="status" :class="'s' + o.status">{{ statusText(o.status) }}</span>
        </div>
        <div class="order-body">
          <div class="items">
            <div class="item" v-for="it in o.items" :key="it.id">
              <img :src="it.productImage" :alt="it.productName" />
              <div class="item-info">
                <div class="name">{{ it.productName }}</div>
                <div class="qty">¥{{ it.price }} × {{ it.quantity }}</div>
              </div>
            </div>
          </div>
          <div class="amount">
            <div class="label">实付金额</div>
            <div class="value">¥{{ o.payAmount }}</div>
            <div class="freight">含运费 ¥{{ o.freight }}</div>
          </div>
          <div class="ops">
            <el-button size="small" @click="$router.push('/order/' + o.id)">查看详情</el-button>
            <el-button v-if="o.status === 0" size="small" type="danger" @click="pay(o)">去支付</el-button>
            <el-button v-if="o.status === 0 || o.status === 1" size="small" @click="cancel(o)">取消订单</el-button>
            <el-button v-if="o.status === 2" size="small" type="success" @click="confirm(o)">确认收货</el-button>
          </div>
        </div>
      </div>
      <el-empty v-if="!loading && list.length === 0" description="暂无相关订单" />
    </div>

    <div class="pager">
      <el-pagination
        v-model:current-page="query.pageNum"
        :page-size="query.pageSize"
        :total="total"
        layout="prev, pager, next, total"
        background
        @current-change="load"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMyOrders, getOrderCount, payOrder, cancelOrder, confirmOrder } from '../../api'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const status = ref(null)
const counts = ref({ unpaid: 0, undelivered: 0, unreceived: 0, finished: 0 })

const tabs = ref([
  { label: '全部订单', value: null, count: 0 },
  { label: '待付款', value: 0, count: 0 },
  { label: '待发货', value: 1, count: 0 },
  { label: '待收货', value: 2, count: 0 },
  { label: '已完成', value: 3, count: 0 },
  { label: '已取消', value: 4, count: 0 }
])

const query = reactive({ pageNum: 1, pageSize: 5, status: null })

function statusText(s) {
  return ['待付款', '待发货', '待收货', '已完成', '已取消'][s] || '未知'
}

async function load() {
  loading.value = true
  try {
    query.status = status.value
    const res = await getMyOrders(query)
    list.value = res.data.records
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
  const c = await getOrderCount()
  counts.value = c.data
  tabs.value[1].count = Number(c.data.unpaid)
  tabs.value[2].count = Number(c.data.undelivered)
  tabs.value[3].count = Number(c.data.unreceived)
  tabs.value[4].count = Number(c.data.finished)
}

function pick(v) {
  status.value = v
  query.pageNum = 1
  load()
}

async function pay(o) {
  await ElMessageBox.confirm('确认支付 ¥' + o.payAmount + ' 吗？', '订单支付', { type: 'info' })
  await payOrder(o.id, o.payType)
  ElMessage.success('支付成功')
  load()
}

async function cancel(o) {
  await ElMessageBox.confirm('取消后商品将退回库存，确定取消吗？', '取消订单', { type: 'warning' })
  await cancelOrder(o.id)
  ElMessage.success('订单已取消')
  load()
}

async function confirm(o) {
  await ElMessageBox.confirm('确认已收到商品吗？', '确认收货', { type: 'info' })
  await confirmOrder(o.id)
  ElMessage.success('已确认收货')
  load()
}

onMounted(load)
</script>

<style scoped>
.tabs {
  background: #fff;
  border-radius: 12px;
  padding: 6px 8px;
  display: flex;
  gap: 4px;
  margin-bottom: 16px;
}

.tab {
  padding: 10px 20px;
  border-radius: 8px;
  font-size: 14px;
  color: #475569;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 6px;
}

.tab:hover {
  background: #f6f8fa;
}

.tab.on {
  background: #e9f7ec;
  color: #2f9e44;
  font-weight: 600;
}

.order-list {
  min-height: 180px;
}

.order {
  background: #fff;
  border-radius: 12px;
  margin-bottom: 14px;
  overflow: hidden;
}

.order-head {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 12px 20px;
  background: #fafcfd;
  border-bottom: 1px solid #f1f5f9;
  font-size: 13px;
  color: #64748b;
}

.order-head .no {
  font-weight: 600;
  color: #334155;
}

.status {
  margin-left: auto;
  font-weight: 600;
}

.s0 { color: #e5484d; }
.s1 { color: #d97706; }
.s2 { color: #2563eb; }
.s3 { color: #2f9e44; }
.s4 { color: #94a3b8; }

.order-body {
  display: flex;
  padding: 16px 20px;
  gap: 24px;
}

.items {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.item {
  display: flex;
  gap: 12px;
  align-items: center;
}

.item img {
  width: 56px;
  height: 56px;
  border-radius: 8px;
  object-fit: cover;
  background: #f7f9fb;
}

.name {
  font-size: 14px;
  color: #1f2937;
}

.qty {
  font-size: 12px;
  color: #94a3b8;
  margin-top: 4px;
}

.amount {
  width: 150px;
  text-align: right;
  border-left: 1px dashed #f1f5f9;
  padding-left: 20px;
}

.amount .label {
  font-size: 12px;
  color: #94a3b8;
}

.amount .value {
  font-size: 20px;
  color: #e5484d;
  font-weight: 600;
  margin: 4px 0;
}

.amount .freight {
  font-size: 12px;
  color: #b0b7c3;
}

.ops {
  width: 130px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  justify-content: center;
}

.ops .el-button {
  margin-left: 0;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 20px;
}
</style>
