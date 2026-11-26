<template>
  <div class="cart-page">
    <div class="cart-list">
      <div class="cart-head">
        <h3 class="section-title">我的购物车</h3>
        <span class="text-muted">共 {{ list.length }} 种商品</span>
      </div>

      <el-table :data="list" style="width: 100%" empty-text="购物车还是空的，去挑几件商品吧">
        <el-table-column label="商品" min-width="320">
          <template #default="{ row }">
            <div class="goods-cell">
              <img :src="row.image" :alt="row.name" />
              <div>
                <div class="name">{{ row.name }}</div>
                <div class="spec">{{ row.spec }} · {{ row.brand }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="单价" width="110">
          <template #default="{ row }">
            <span class="price">{{ row.price }}</span>
          </template>
        </el-table-column>
        <el-table-column label="数量" width="150">
          <template #default="{ row }">
            <el-input-number
              v-model="row.quantity"
              :min="1"
              :max="row.stock"
              size="small"
              @change="(v) => changeQty(row, v)"
            />
          </template>
        </el-table-column>
        <el-table-column label="小计" width="120">
          <template #default="{ row }">
            <span class="price">{{ row.subtotal }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90">
          <template #default="{ row }">
            <el-button text type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="settle-card">
      <div class="settle-title">订单结算</div>
      <div class="settle-row">
        <span>商品件数</span>
        <span>{{ totalQty }} 件</span>
      </div>
      <div class="settle-row">
        <span>商品总额</span>
        <span>¥{{ totalAmount }}</span>
      </div>
      <div class="settle-row">
        <span>会员优惠</span>
        <span class="discount">-¥{{ discount }}</span>
      </div>
      <div class="settle-row">
        <span>运费</span>
        <span>{{ freight === '0.00' ? '免运费' : '¥' + freight }}</span>
      </div>
      <div class="settle-total">
        <span>应付金额</span>
        <span class="amount">¥{{ payAmount }}</span>
      </div>

      <el-input
        v-model="address.receiverName"
        placeholder="收货人姓名"
        class="field"
        size="large"
      />
      <el-input
        v-model="address.receiverPhone"
        placeholder="联系电话"
        class="field"
        size="large"
      />
      <el-input
        v-model="address.receiverAddress"
        placeholder="收货地址"
        class="field"
        size="large"
      />
      <el-input
        v-model="address.remark"
        placeholder="订单备注（选填）"
        class="field"
        size="large"
      />
      <el-select v-model="address.payType" class="field" size="large" style="width: 100%">
        <el-option label="微信支付" :value="1" />
        <el-option label="支付宝" :value="2" />
        <el-option label="银行卡" :value="3" />
      </el-select>

      <el-button type="danger" size="large" class="submit" :disabled="list.length === 0" @click="submit">
        提交订单
      </el-button>
      <div class="tip">提交后可在「我的订单」中完成支付</div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getCartList, updateCart, removeCart, createOrder, getUserInfo } from '../../api'

const router = useRouter()
const list = ref([])
const address = ref({ receiverName: '', receiverPhone: '', receiverAddress: '', remark: '', payType: 1 })

const totalQty = computed(() => list.value.reduce((s, i) => s + i.quantity, 0))
const totalAmount = computed(() =>
  list.value.reduce((s, i) => s + Number(i.price) * i.quantity, 0).toFixed(2)
)
const discount = computed(() => {
  const amount = Number(totalAmount.value)
  const points = Number(JSON.parse(localStorage.getItem('smv_user') || '{}').points || 0)
  if (points >= 5000) return (amount * 0.05).toFixed(2)
  if (points >= 2000) return (amount * 0.03).toFixed(2)
  if (points >= 500) return (amount * 0.02).toFixed(2)
  return '0.00'
})
const freight = computed(() => (Number(totalAmount.value) >= 99 ? '0.00' : '6.00'))
const payAmount = computed(() =>
  (Number(totalAmount.value) - Number(discount.value) + Number(freight.value)).toFixed(2)
)

async function load() {
  const res = await getCartList()
  list.value = res.data || []
}

async function changeQty(row, value) {
  await updateCart({ id: row.id, quantity: value })
  load()
}

async function remove(row) {
  await ElMessageBox.confirm('确定从购物车移除「' + row.name + '」吗？', '提示', { type: 'warning' })
  await removeCart(row.id)
  ElMessage.success('已移除')
  load()
}

async function submit() {
  if (!address.value.receiverName || !address.value.receiverPhone || !address.value.receiverAddress) {
    ElMessage.warning('请填写完整的收货信息')
    return
  }
  const res = await createOrder({
    items: list.value.map((i) => ({ productId: i.productId, quantity: i.quantity })),
    receiverName: address.value.receiverName,
    receiverPhone: address.value.receiverPhone,
    receiverAddress: address.value.receiverAddress,
    remark: address.value.remark,
    payType: address.value.payType
  })
  ElMessage.success('下单成功，请完成支付')
  window.dispatchEvent(new Event('smv-cart-change'))
  router.push('/order/' + res.data)
}

onMounted(async () => {
  load()
  const info = await getUserInfo()
  address.value.receiverName = info.data.realName || ''
  address.value.receiverPhone = info.data.phone || ''
  address.value.receiverAddress = '天津市南开区白堤路 88 号 3 号楼 1201'
})
</script>

<style scoped>
.cart-page {
  display: flex;
  gap: 18px;
  align-items: flex-start;
}

.cart-list {
  flex: 1;
  background: #fff;
  border-radius: 14px;
  padding: 18px 20px;
}

.cart-head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 6px;
}

.goods-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.goods-cell img {
  width: 58px;
  height: 58px;
  border-radius: 8px;
  object-fit: cover;
  background: #f7f9fb;
}

.name {
  font-size: 14px;
  color: #1f2937;
}

.spec {
  font-size: 12px;
  color: #94a3b8;
  margin-top: 4px;
}

.settle-card {
  width: 330px;
  background: #fff;
  border-radius: 14px;
  padding: 22px;
  position: sticky;
  top: 130px;
}

.settle-title {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 16px;
  color: #14532d;
}

.settle-row {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  color: #64748b;
  padding: 7px 0;
}

.discount {
  color: #2f9e44;
}

.settle-total {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  border-top: 1px dashed #e6ecf2;
  margin-top: 10px;
  padding-top: 14px;
  font-size: 14px;
  color: #334155;
}

.amount {
  font-size: 24px;
  color: #e5484d;
  font-weight: 600;
}

.field {
  margin-top: 10px;
}

.submit {
  width: 100%;
  margin-top: 16px;
  height: 46px;
  font-weight: 600;
}

.tip {
  text-align: center;
  font-size: 12px;
  color: #94a3b8;
  margin-top: 10px;
}
</style>
