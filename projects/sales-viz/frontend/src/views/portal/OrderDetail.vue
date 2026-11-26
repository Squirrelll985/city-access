<template>
  <div class="order-detail" v-loading="loading">
    <template v-if="order">
      <div class="card">
        <div class="head">
          <div>
            <div class="title">订单 {{ order.orderNo }}</div>
            <div class="sub">下单时间：{{ order.createTime }}</div>
          </div>
          <el-tag :type="tagType" effect="light" size="large">{{ statusText }}</el-tag>
        </div>

        <el-steps :active="activeStep" finish-status="success" align-center class="steps">
          <el-step title="提交订单" :description="order.createTime" />
          <el-step title="支付成功" :description="order.payTime || '等待支付'" />
          <el-step title="商品发货" :description="order.deliveryTime || '等待发货'" />
          <el-step title="确认收货" :description="order.finishTime || '等待收货'" />
        </el-steps>
      </div>

      <div class="card">
        <h3 class="section-title">收货信息</h3>
        <div class="info-grid">
          <div><span>收货人</span>{{ order.receiverName }}</div>
          <div><span>联系电话</span>{{ order.receiverPhone }}</div>
          <div class="wide"><span>收货地址</span>{{ order.receiverAddress }}</div>
          <div><span>支付方式</span>{{ payText }}</div>
          <div><span>订单备注</span>{{ order.remark || '无' }}</div>
        </div>
      </div>

      <div class="card">
        <h3 class="section-title">商品清单</h3>
        <el-table :data="order.items" style="width: 100%">
          <el-table-column label="商品" min-width="300">
            <template #default="{ row }">
              <div class="goods-cell">
                <img :src="row.productImage" :alt="row.productName" />
                <span>{{ row.productName }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="单价" width="110">
            <template #default="{ row }">¥{{ row.price }}</template>
          </el-table-column>
          <el-table-column label="数量" width="90" prop="quantity" />
          <el-table-column label="小计" width="120">
            <template #default="{ row }">¥{{ row.subtotal }}</template>
          </el-table-column>
        </el-table>

        <div class="totals">
          <div><span>商品总额</span>¥{{ order.totalAmount }}</div>
          <div><span>优惠金额</span>{{ Number(order.discountAmount) > 0 ? '-¥' + order.discountAmount : '¥0.00' }}</div>
          <div><span>运费</span>¥{{ order.freight || '0.00' }}</div>
          <div class="final"><span>实付金额</span><b>¥{{ order.payAmount }}</b></div>
        </div>
      </div>

      <div class="ops">
        <el-button @click="$router.push('/orders')">返回订单列表</el-button>
        <el-button v-if="order.status === 0" type="danger" @click="pay">立即支付</el-button>
        <el-button v-if="order.status === 0 || order.status === 1" @click="cancel">取消订单</el-button>
        <el-button v-if="order.status === 2" type="success" @click="confirm">确认收货</el-button>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getOrderDetail, payOrder, cancelOrder, confirmOrder } from '../../api'

const route = useRoute()
const order = ref(null)
const loading = ref(false)

const statusMap = ['待付款', '待发货', '待收货', '已完成', '已取消']
const statusText = computed(() => (order.value ? statusMap[order.value.status] : ''))
const tagType = computed(() => ['danger', 'warning', 'primary', 'success', 'info'][order.value?.status] || 'info')
const activeStep = computed(() => {
  if (!order.value) return 0
  if (order.value.status === 0) return 1
  if (order.value.status === 1) return 2
  if (order.value.status === 2) return 3
  if (order.value.status === 3) return 4
  return 1
})
const payText = computed(() => ['', '微信支付', '支付宝', '银行卡', '现金'][order.value?.payType] || '未支付')

async function load() {
  loading.value = true
  try {
    const res = await getOrderDetail(route.params.id)
    order.value = res.data
  } finally {
    loading.value = false
  }
}

async function pay() {
  await ElMessageBox.confirm('确认支付 ¥' + order.value.payAmount + ' 吗？', '订单支付', { type: 'info' })
  await payOrder(order.value.id, order.value.payType)
  ElMessage.success('支付成功')
  load()
}

async function cancel() {
  await ElMessageBox.confirm('确定取消该订单吗？', '取消订单', { type: 'warning' })
  await cancelOrder(order.value.id)
  ElMessage.success('订单已取消')
  load()
}

async function confirm() {
  await ElMessageBox.confirm('确认已收到商品吗？', '确认收货', { type: 'info' })
  await confirmOrder(order.value.id)
  ElMessage.success('已确认收货')
  load()
}

onMounted(load)
</script>

<style scoped>
.card {
  background: #fff;
  border-radius: 14px;
  padding: 20px 24px;
  margin-bottom: 16px;
}

.head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}

.title {
  font-size: 18px;
  font-weight: 600;
  color: #1f2937;
}

.sub {
  font-size: 13px;
  color: #94a3b8;
  margin-top: 6px;
}

.steps {
  margin-top: 26px;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14px 30px;
  font-size: 14px;
  color: #1f2937;
}

.info-grid .wide {
  grid-column: span 2;
}

.info-grid span {
  color: #94a3b8;
  display: inline-block;
  width: 80px;
}

.goods-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.goods-cell img {
  width: 52px;
  height: 52px;
  border-radius: 8px;
  object-fit: cover;
  background: #f7f9fb;
}

.totals {
  margin-top: 18px;
  margin-left: auto;
  width: 280px;
  font-size: 14px;
  color: #64748b;
}

.totals div {
  display: flex;
  justify-content: space-between;
  padding: 7px 0;
}

.totals .final {
  border-top: 1px dashed #e6ecf2;
  margin-top: 6px;
  padding-top: 12px;
  color: #334155;
}

.totals .final b {
  font-size: 22px;
  color: #e5484d;
}

.ops {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin: 6px 0 20px;
}
</style>
