<template>
  <div class="page">
    <div class="section-title">我的订单</div>

    <el-tabs v-model="activeStatus" @tab-change="reload">
      <el-tab-pane label="全部" name="all" />
      <el-tab-pane label="待支付" name="0" />
      <el-tab-pane label="待发货" name="1" />
      <el-tab-pane label="已发货" name="2" />
      <el-tab-pane label="已完成" name="3" />
      <el-tab-pane label="已取消" name="4" />
    </el-tabs>

    <div v-loading="loading">
      <div v-for="order in orders" :key="order.id" class="order-card panel">
        <div class="order-head">
          <div class="order-no">
            <span class="text-muted">订单号：{{ order.orderNo }}</span>
            <span class="text-muted">{{ order.createTime }}</span>
          </div>
          <el-tag :type="statusOf(order.status).type" effect="light">{{ statusOf(order.status).text }}</el-tag>
        </div>

        <div class="order-items">
          <div v-for="item in order.items" :key="item.id" class="item">
            <img :src="item.productImage" class="thumb" alt="" />
            <div class="item-info">
              <div class="name">{{ item.productName }}</div>
              <div class="text-muted">¥{{ money(item.price) }} × {{ item.quantity }}</div>
            </div>
            <div class="item-total">¥{{ money(item.price * item.quantity) }}</div>
          </div>
        </div>

        <div class="order-foot">
          <div class="text-muted">收货人：{{ order.receiver }} · {{ order.phone }}</div>
          <div class="foot-right">
            <span class="text-muted">实付</span>
            <span class="price big">¥{{ money(order.payAmount) }}</span>
            <el-button size="small" @click="openDetail(order)">订单详情</el-button>
            <el-button v-if="order.status === 0" size="small" type="danger" @click="pay(order)">去支付</el-button>
            <el-button v-if="order.status === 0 || order.status === 1" size="small" @click="cancel(order)">取消订单</el-button>
            <el-button v-if="order.status === 2" size="small" type="success" @click="confirm(order)">确认收货</el-button>
          </div>
        </div>
      </div>
    </div>

    <el-empty v-if="!loading && !orders.length" description="暂无订单" />
    <div class="pager">
      <el-pagination v-model:current-page="pageNum" background layout="prev, pager, next, total"
                     :page-size="pageSize" :total="total" @current-change="load" />
    </div>

    <el-drawer v-model="detailVisible" title="订单详情" size="520px">
      <template v-if="current">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="订单号">{{ current.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="订单状态">
            <el-tag :type="statusOf(current.status).type">{{ statusOf(current.status).text }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="下单时间">{{ current.createTime }}</el-descriptions-item>
          <el-descriptions-item label="收货信息">{{ current.receiver }} {{ current.phone }}</el-descriptions-item>
          <el-descriptions-item label="收货地址">{{ current.address }}</el-descriptions-item>
          <el-descriptions-item v-if="current.trackingNo" label="物流单号">{{ current.trackingNo }}</el-descriptions-item>
          <el-descriptions-item v-if="current.remark" label="订单备注">{{ current.remark }}</el-descriptions-item>
          <el-descriptions-item label="商品总额">¥{{ money(current.totalAmount) }}</el-descriptions-item>
          <el-descriptions-item label="优惠金额">- ¥{{ money(current.discountAmount) }}</el-descriptions-item>
          <el-descriptions-item label="实付金额">
            <span class="price">¥{{ money(current.payAmount) }}</span>
          </el-descriptions-item>
        </el-descriptions>

        <div class="drawer-items">
          <div v-for="item in current.items" :key="item.id" class="item">
            <img :src="item.productImage" class="thumb" alt="" />
            <div class="item-info">
              <div class="name">{{ item.productName }}</div>
              <div class="text-muted">¥{{ money(item.price) }} × {{ item.quantity }}</div>
            </div>
            <div class="item-total">¥{{ money(item.price * item.quantity) }}</div>
          </div>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi } from '../../api'
import { money, ORDER_STATUS } from '../../utils/constants'

const orders = ref([])
const loading = ref(false)
const activeStatus = ref('all')
const pageNum = ref(1)
const pageSize = ref(5)
const total = ref(0)
const detailVisible = ref(false)
const current = ref(null)

const statusOf = (status) => ORDER_STATUS[status] || { text: '未知', type: 'info' }

async function load() {
  loading.value = true
  try {
    const data = await orderApi.my({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      status: activeStatus.value === 'all' ? undefined : Number(activeStatus.value)
    })
    orders.value = data.list
    total.value = data.total
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

function reload() {
  pageNum.value = 1
  load()
}

async function pay(order) {
  try {
    await ElMessageBox.confirm(`确认支付 ¥${money(order.payAmount)} 吗？（模拟支付）`, '支付确认', {
      confirmButtonText: '确认支付',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await orderApi.pay(order.id)
    ElMessage.success('支付成功')
    load()
  } catch (e) {
    if (e instanceof Error) ElMessage.error(e.message)
  }
}

async function cancel(order) {
  try {
    await ElMessageBox.confirm('确定要取消该订单吗？', '取消订单', { type: 'warning' })
    await orderApi.cancel(order.id)
    ElMessage.success('订单已取消')
    load()
  } catch (e) {
    if (e instanceof Error) ElMessage.error(e.message)
  }
}

async function confirm(order) {
  try {
    await ElMessageBox.confirm('确认已经收到商品了吗？', '确认收货', { type: 'success' })
    await orderApi.confirm(order.id)
    ElMessage.success('确认收货成功')
    load()
  } catch (e) {
    if (e instanceof Error) ElMessage.error(e.message)
  }
}

async function openDetail(order) {
  try {
    current.value = await orderApi.detail(order.id)
    detailVisible.value = true
  } catch (e) {
    ElMessage.error(e.message)
  }
}

onMounted(load)
</script>

<style scoped>
.order-card {
  margin-bottom: 16px;
  padding: 16px 20px;
}

.order-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 12px;
  border-bottom: 1px solid #f5f5f5;
}

.order-no {
  display: flex;
  gap: 18px;
  font-size: 13px;
}

.order-items {
  padding: 6px 0;
}

.item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 0;
}

.thumb {
  width: 64px;
  height: 64px;
  border-radius: 8px;
  object-fit: cover;
  background: #f2f3f5;
  flex-shrink: 0;
}

.item-info {
  flex: 1;
  min-width: 0;
}

.name {
  font-size: 14px;
  margin-bottom: 4px;
}

.item-total {
  font-weight: 600;
  color: #303133;
}

.order-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-top: 1px solid #f5f5f5;
  padding-top: 12px;
  gap: 12px;
  flex-wrap: wrap;
}

.foot-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.price.big {
  font-size: 20px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 10px;
}

.drawer-items {
  margin-top: 18px;
}
</style>
