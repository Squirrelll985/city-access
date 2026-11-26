<template>
  <div class="page">
    <div class="section-title">我的购物车</div>

    <div v-loading="loading" class="panel cart-panel">
      <template v-if="items.length">
        <div class="cart-head">
          <el-checkbox :model-value="allChecked" @change="toggleAll">全选</el-checkbox>
          <span>商品信息</span>
          <span>单价</span>
          <span>数量</span>
          <span>小计</span>
          <span>操作</span>
        </div>

        <div v-for="item in items" :key="item.id" class="cart-row">
          <el-checkbox v-model="item.checked" :true-value="1" :false-value="0" :disabled="item.productStatus !== 1"
                       @change="updateItem(item)" />
          <div class="product">
            <img :src="item.image" class="thumb" alt="" @click="$router.push(`/product/${item.productId}`)" />
            <div>
              <div class="name" @click="$router.push(`/product/${item.productId}`)">{{ item.productName }}</div>
              <div v-if="item.productStatus !== 1" class="text-muted">该商品已下架</div>
              <div v-else-if="item.stock < item.quantity" class="text-muted">库存不足（剩余 {{ item.stock }} 件）</div>
            </div>
          </div>
          <div class="price">¥{{ money(item.price) }}</div>
          <el-input-number v-model="item.quantity" :min="1" :max="Math.max(item.stock, 1)" size="small"
                           @change="updateItem(item)" />
          <div class="price">¥{{ money(item.price * item.quantity) }}</div>
          <el-button link type="danger" @click="removeOne(item)">删除</el-button>
        </div>

        <div class="cart-footer">
          <div class="footer-left">
            <el-checkbox :model-value="allChecked" @change="toggleAll">全选</el-checkbox>
            <el-button link type="danger" :disabled="!selected.length" @click="removeSelected">删除选中</el-button>
          </div>
          <div class="footer-right">
            <span class="text-muted">已选 <b>{{ selected.length }}</b> 件商品</span>
            <span>合计：<span class="price big">¥{{ money(totalAmount) }}</span></span>
            <el-button type="danger" size="large" :disabled="!selected.length" @click="openCheckout">去结算</el-button>
          </div>
        </div>
      </template>

      <el-empty v-else description="购物车还是空的，去逛逛吧">
        <el-button type="danger" @click="$router.push('/')">去逛逛</el-button>
      </el-empty>
    </div>

    <el-dialog v-model="checkoutVisible" title="确认订单" width="620px">
      <div class="checkout-block">
        <div class="block-title">收货地址</div>
        <el-radio-group v-model="checkout.addressId" class="address-list">
          <el-radio v-for="a in addresses" :key="a.id" :value="a.id" class="address-item">
            <span class="receiver">{{ a.receiver }} {{ a.phone }}</span>
            <span class="text-muted">{{ a.region }} {{ a.detail }}</span>
            <el-tag v-if="a.isDefault === 1" size="small" type="danger" effect="plain">默认</el-tag>
          </el-radio>
        </el-radio-group>
      </div>

      <div class="checkout-block">
        <div class="block-title">优惠券</div>
        <el-select v-model="checkout.userCouponId" placeholder="不使用优惠券" clearable style="width: 100%">
          <el-option v-for="c in coupons" :key="c.userCouponId" :value="c.userCouponId"
                     :label="`满${money(c.thresholdAmount)}减${money(c.discountAmount)} · ${c.name}`" />
        </el-select>
      </div>

      <div class="checkout-block">
        <div class="block-title">订单备注</div>
        <el-input v-model="checkout.remark" type="textarea" :rows="2" maxlength="100"
                  placeholder="选填，如：请尽快发货" />
      </div>

      <div class="summary">
        <div class="summary-row"><span>商品总额</span><span>¥{{ money(totalAmount) }}</span></div>
        <div class="summary-row"><span>优惠金额</span><span>- ¥{{ money(discount) }}</span></div>
        <div class="summary-row total"><span>应付金额</span><span class="price big">¥{{ money(payable) }}</span></div>
      </div>

      <template #footer>
        <el-button @click="checkoutVisible = false">取消</el-button>
        <el-button type="danger" :loading="submitting" @click="submitOrder">提交订单</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { addressApi, cartApi, couponApi, orderApi } from '../../api'
import { useCartStore } from '../../stores/cart'
import { money } from '../../utils/constants'

const router = useRouter()
const cartStore = useCartStore()

const items = ref([])
const loading = ref(false)
const checkoutVisible = ref(false)
const submitting = ref(false)
const addresses = ref([])
const coupons = ref([])
const checkout = reactive({ addressId: null, userCouponId: null, remark: '' })

const selected = computed(() => items.value.filter((i) => i.checked === 1 && i.productStatus === 1))
const totalAmount = computed(() => selected.value.reduce((sum, i) => sum + Number(i.price) * i.quantity, 0))
const allChecked = computed(() => items.value.length > 0 && items.value.every((i) => i.checked === 1))
const discount = computed(() => {
  const coupon = coupons.value.find((c) => c.userCouponId === checkout.userCouponId)
  return coupon ? Number(coupon.discountAmount) : 0
})
const payable = computed(() => Math.max(totalAmount.value - discount.value, 0))

async function load() {
  loading.value = true
  try {
    items.value = await cartApi.list()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

async function updateItem(item) {
  try {
    await cartApi.update(item.id, { quantity: item.quantity, checked: item.checked })
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function toggleAll(value) {
  const checked = value ? 1 : 0
  try {
    await cartApi.checkAll(checked)
    items.value.forEach((i) => (i.checked = checked))
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function removeOne(item) {
  try {
    await cartApi.remove([item.id])
    await load()
    cartStore.refresh()
    ElMessage.success('已删除')
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function removeSelected() {
  try {
    await cartApi.remove(selected.value.map((i) => i.id))
    await load()
    cartStore.refresh()
    ElMessage.success('已删除选中商品')
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function openCheckout() {
  if (!selected.value.length) {
    ElMessage.warning('请先选择要结算的商品')
    return
  }
  try {
    addresses.value = await addressApi.list()
    if (!addresses.value.length) {
      ElMessage.warning('请先添加收货地址')
      router.push('/user')
      return
    }
    const defaultAddress = addresses.value.find((a) => a.isDefault === 1)
    checkout.addressId = defaultAddress ? defaultAddress.id : addresses.value[0].id
    checkout.userCouponId = null
    checkout.remark = ''
    coupons.value = await couponApi.available(totalAmount.value)
    checkoutVisible.value = true
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function submitOrder() {
  submitting.value = true
  try {
    const order = await orderApi.create({
      addressId: checkout.addressId,
      cartItemIds: selected.value.map((i) => i.id),
      userCouponId: checkout.userCouponId || null,
      remark: checkout.remark
    })
    checkoutVisible.value = false
    ElMessage.success(`下单成功，订单号 ${order.orderNo}`)
    await load()
    cartStore.refresh()
    try {
      await ElMessageBox.confirm(`订单应付金额 ¥${money(order.payAmount)}，是否立即支付？`, '模拟支付', {
        confirmButtonText: '立即支付',
        cancelButtonText: '稍后支付',
        type: 'success'
      })
      await orderApi.pay(order.id)
      ElMessage.success('支付成功')
    } catch (e) {
      if (e !== 'cancel' && e !== 'close' && e instanceof Error) ElMessage.error(e.message)
    }
    router.push('/orders')
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.cart-panel {
  padding: 6px 20px 0;
}

.cart-head,
.cart-row {
  display: grid;
  grid-template-columns: 56px 1fr 110px 130px 110px 80px;
  align-items: center;
  gap: 8px;
}

.cart-head {
  padding: 16px 0;
  color: #909399;
  font-size: 13px;
  border-bottom: 1px solid #f0f0f0;
}

.cart-row {
  padding: 16px 0;
  border-bottom: 1px solid #f5f5f5;
}

.product {
  display: flex;
  gap: 12px;
  align-items: center;
  min-width: 0;
}

.thumb {
  width: 72px;
  height: 72px;
  border-radius: 8px;
  object-fit: cover;
  background: #f2f3f5;
  cursor: pointer;
  flex-shrink: 0;
}

.name {
  font-size: 14px;
  line-height: 1.5;
  cursor: pointer;
}

.name:hover {
  color: #e4393c;
}

.price.big {
  font-size: 22px;
}

.cart-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 0;
  position: sticky;
  bottom: 0;
  background: #fff;
}

.footer-left,
.footer-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.address-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
}

.address-item {
  height: auto;
  margin-right: 0;
  padding: 10px 12px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  width: 100%;
}

.receiver {
  font-weight: 600;
  margin-right: 8px;
}

.checkout-block {
  margin-bottom: 18px;
}

.block-title {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 10px;
}

.summary {
  background: #fafafa;
  border-radius: 10px;
  padding: 14px 16px;
}

.summary-row {
  display: flex;
  justify-content: space-between;
  font-size: 14px;
  padding: 4px 0;
}

.summary-row.total {
  border-top: 1px dashed #e4e7ed;
  margin-top: 6px;
  padding-top: 10px;
  align-items: baseline;
}

@media (max-width: 760px) {
  .cart-head {
    display: none;
  }
  .cart-row {
    grid-template-columns: 36px 1fr;
    row-gap: 10px;
  }
}
</style>
