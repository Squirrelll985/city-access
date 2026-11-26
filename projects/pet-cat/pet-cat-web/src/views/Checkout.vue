<template>
  <div class="checkout">
    <section class="hero-band">
      <div class="wrap">
        <div class="crumb">
          <router-link to="/">首页</router-link>
          <i>/</i>
          <router-link to="/cart">购物车</router-link>
          <i>/</i>
          <span>确认订单</span>
        </div>
        <div class="hero-main">
          <div>
            <p class="kicker">CHECKOUT · 确认订单</p>
            <h1 class="display">确认订单</h1>
            <p class="hero-desc">核对一下收货地址和商品数量，提交后可以在“我的订单”里完成支付。</p>
          </div>
          <span class="step-tip"><b>01</b> 确认信息 <i></i> <b>02</b> 提交订单 <i></i> <b>03</b> 完成支付</span>
        </div>
      </div>
    </section>

    <div v-loading="loading" class="wrap page-body">
      <div v-if="items.length" class="layout">
        <div class="main">
          <section class="block card">
            <div class="block-head">
              <h2 class="display">收货地址</h2>
              <button class="btn btn-sm btn-ghost" @click="openAddress">新增地址</button>
            </div>

            <div v-if="addresses.length" class="addr-grid">
              <button
                v-for="a in addresses"
                :key="a.id"
                class="addr"
                :class="{ on: addressId === a.id }"
                @click="addressId = a.id"
              >
                <div class="addr-top">
                  <span class="receiver">{{ a.receiver }}</span>
                  <span class="phone">{{ a.phone }}</span>
                  <span v-if="a.isDefault === 1" class="tag tag-orange def">默认</span>
                </div>
                <p class="addr-text">
                  {{ a.province }}{{ a.city }}{{ a.district }} {{ a.detail }}
                </p>
                <span class="pick">{{ addressId === a.id ? '已选择' : '选择这个地址' }}</span>
              </button>
            </div>
            <div v-else class="addr-empty">
              <p>还没有收货地址，先添加一个吧。</p>
              <button class="btn btn-sm" @click="openAddress">添加收货地址</button>
            </div>
          </section>

          <section class="block card">
            <div class="block-head">
              <h2 class="display">商品清单</h2>
              <span class="head-note">共 {{ items.length }} 种，{{ totalQty }} 件</span>
            </div>

            <div class="goods-list">
              <div v-for="(it, i) in items" :key="i" class="goods">
                <img :src="it.cover || '/upload/product/1.jpg'" :alt="it.name" />
                <div class="g-info">
                  <p class="g-name clamp-2">{{ it.name }}</p>
                  <p class="g-meta">¥{{ Number(it.price).toFixed(2) }} × {{ it.quantity }}</p>
                </div>
                <span class="g-sub price">¥{{ (Number(it.price) * it.quantity).toFixed(2) }}</span>
              </div>
            </div>

            <label class="field remark">
              <span>订单备注</span>
              <textarea
                v-model="remark"
                class="textarea"
                rows="3"
                maxlength="120"
                placeholder="例如 放在门口快递柜、猫粮要近效期的，可以不写"
              ></textarea>
            </label>
          </section>
        </div>

        <aside class="side card">
          <h3 class="side-title">金额明细</h3>
          <ul class="amounts">
            <li>
              <span>商品总额</span>
              <b class="mono">¥{{ goodsTotal.toFixed(2) }}</b>
            </li>
            <li>
              <span>运费</span>
              <b class="mono">{{ freight === 0 ? '包邮' : '¥' + freight.toFixed(2) }}</b>
            </li>
            <li class="freight-tip" v-if="freight > 0">
              再买 ¥{{ (99 - goodsTotal).toFixed(2) }} 就可以包邮
            </li>
            <li class="total">
              <span>应付金额</span>
              <b class="price big"><small>¥</small>{{ payable.toFixed(2) }}</b>
            </li>
          </ul>

          <div class="side-addr" v-if="selectedAddress">
            <p class="sa-label">寄往</p>
            <p class="sa-text">
              {{ selectedAddress.receiver }} · {{ selectedAddress.phone }}<br />
              {{ selectedAddress.province }}{{ selectedAddress.city }}{{ selectedAddress.district }}
              {{ selectedAddress.detail }}
            </p>
          </div>

          <button class="btn submit" :disabled="submitting" @click="submit">
            {{ submitting ? '提交中…' : '提交订单' }}
          </button>
          <p class="side-note">提交后生成待付款订单，七天内未支付会自动关闭。</p>
        </aside>
      </div>

      <div v-else-if="!loading" class="empty">
        <div class="icon">🧾</div>
        <p class="empty-title">没有可以结算的商品</p>
        <p class="empty-sub">可能是购物车已清空，或者商品已经下架</p>
        <div class="empty-actions">
          <router-link to="/shop" class="btn">去商城逛逛</router-link>
          <router-link to="/cart" class="btn btn-ghost">回到购物车</router-link>
        </div>
      </div>
    </div>

    <el-dialog v-model="addrVisible" title="新增收货地址" width="560px" :close-on-click-modal="false">
      <div class="form-grid">
        <label class="field">
          <span>收货人</span>
          <input v-model="addrForm.receiver" class="input" placeholder="真实姓名" />
        </label>
        <label class="field">
          <span>联系电话</span>
          <input v-model="addrForm.phone" class="input" maxlength="11" placeholder="11 位手机号" />
        </label>
        <label class="field">
          <span>省份</span>
          <input v-model="addrForm.province" class="input" placeholder="天津市" />
        </label>
        <label class="field">
          <span>城市</span>
          <input v-model="addrForm.city" class="input" placeholder="天津市" />
        </label>
        <label class="field">
          <span>区县</span>
          <input v-model="addrForm.district" class="input" placeholder="西青区" />
        </label>
        <label class="field">
          <span>详细地址</span>
          <input v-model="addrForm.detail" class="input" placeholder="街道、小区、门牌号" />
        </label>
      </div>
      <label class="default-line" @click="addrForm.isDefault = addrForm.isDefault ? 0 : 1">
        <span class="check" :class="{ on: addrForm.isDefault === 1 }"></span>
        设为默认地址
      </label>
      <template #footer>
        <div class="dialog-foot">
          <button class="btn btn-ghost" @click="addrVisible = false">取消</button>
          <button class="btn" :disabled="savingAddr" @click="saveNewAddress">
            {{ savingAddr ? '保存中…' : '保存地址' }}
          </button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  createOrder,
  getAddressList,
  getCart,
  getProductDetail,
  saveAddress
} from '../api'
import { useUserStore } from '../store/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const items = ref([])
const cartIds = ref([])
const addresses = ref([])
const addressId = ref(null)
const remark = ref('')
const loading = ref(true)
const submitting = ref(false)

const addrVisible = ref(false)
const savingAddr = ref(false)
const addrForm = reactive({
  receiver: '',
  phone: '',
  province: '天津市',
  city: '天津市',
  district: '',
  detail: '',
  isDefault: 0
})

const totalQty = computed(() => items.value.reduce((s, i) => s + i.quantity, 0))
const goodsTotal = computed(() =>
  items.value.reduce((s, i) => s + Number(i.price) * i.quantity, 0)
)
const freight = computed(() => (goodsTotal.value >= 99 ? 0 : 10))
const payable = computed(() => goodsTotal.value + freight.value)
const selectedAddress = computed(() => addresses.value.find((a) => a.id === addressId.value))

async function loadAddresses() {
  try {
    const res = await getAddressList()
    addresses.value = res.data || []
    if (!addressId.value && addresses.value.length) {
      const def = addresses.value.find((a) => a.isDefault === 1) || addresses.value[0]
      addressId.value = def.id
    }
  } catch (e) {
    addresses.value = []
  }
}

async function loadItems() {
  const productId = route.query.productId
  if (productId) {
    const res = await getProductDetail(productId)
    const p = res.data
    if (!p) {
      items.value = []
      return
    }
    const q = Math.max(1, Number(route.query.quantity || 1))
    const quantity = Math.min(q, p.stock || q)
    items.value = [
      {
        productId: p.id,
        name: p.name,
        cover: p.cover,
        price: p.price,
        quantity
      }
    ]
    cartIds.value = []
    return
  }

  const res = await getCart()
  let list = res.data || []
  const raw = String(route.query.cartIds || '')
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)
  if (raw.length) {
    list = list.filter((i) => raw.includes(String(i.id)))
  }
  items.value = list.map((i) => ({
    productId: i.productId,
    name: i.productName,
    cover: i.productCover,
    price: i.price,
    quantity: i.quantity
  }))
  cartIds.value = list.map((i) => i.id)
}

function openAddress() {
  addrForm.receiver = store.user?.nickname || ''
  addrForm.phone = store.user?.phone || ''
  addrForm.province = '天津市'
  addrForm.city = '天津市'
  addrForm.district = ''
  addrForm.detail = ''
  addrForm.isDefault = addresses.value.length ? 0 : 1
  addrVisible.value = true
}

async function saveNewAddress() {
  if (!addrForm.receiver.trim()) {
    ElMessage.warning('请填写收货人姓名')
    return
  }
  if (!/^1\d{10}$/.test(String(addrForm.phone).trim())) {
    ElMessage.warning('请填写正确的 11 位手机号')
    return
  }
  if (!addrForm.district.trim() || !addrForm.detail.trim()) {
    ElMessage.warning('请把区县和详细地址填完整')
    return
  }
  savingAddr.value = true
  try {
    await saveAddress({
      receiver: addrForm.receiver.trim(),
      phone: String(addrForm.phone).trim(),
      province: addrForm.province.trim(),
      city: addrForm.city.trim(),
      district: addrForm.district.trim(),
      detail: addrForm.detail.trim(),
      isDefault: addrForm.isDefault
    })
    ElMessage.success('地址已保存')
    addrVisible.value = false
    const before = addresses.value.length
    await loadAddresses()
    if (addresses.value.length > before) {
      const added = addresses.value.reduce((a, b) => (a.id > b.id ? a : b))
      addressId.value = added.id
    }
  } catch (e) {
    /* 保存失败的原因由请求拦截器提示 */
  } finally {
    savingAddr.value = false
  }
}

async function submit() {
  if (!addressId.value) {
    ElMessage.warning('请先选择一个收货地址')
    return
  }
  if (!items.value.length) {
    ElMessage.warning('订单里没有商品')
    return
  }
  submitting.value = true
  try {
    await createOrder({
      addressId: addressId.value,
      items: items.value.map((i) => ({ productId: i.productId, quantity: i.quantity })),
      cartIds: cartIds.value,
      remark: remark.value.trim()
    })
    ElMessage.success('下单成功，记得在订单里完成支付')
    store.refreshCart()
    router.push('/orders')
  } catch (e) {
    /* 下单失败的原因由请求拦截器提示 */
  } finally {
    submitting.value = false
  }
}

async function init() {
  loading.value = true
  try {
    await Promise.all([loadItems(), loadAddresses()])
  } catch (e) {
    /* 数据加载失败时保留空状态，拦截器已提示 */
  } finally {
    loading.value = false
  }
}

init()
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
  background: #dfe9d9;
  filter: blur(95px);
  opacity: 0.55;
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
  font-size: 36px;
  letter-spacing: 2px;
  margin-top: 8px;
}

.hero-desc {
  margin-top: 8px;
  font-size: 13.5px;
  color: var(--ink-3);
}

.step-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 11.5px;
  color: var(--ink-3);
  letter-spacing: 0.5px;
  padding-bottom: 4px;
}

.step-tip b {
  color: var(--orange);
  font-family: var(--serif);
  font-size: 13px;
}

.step-tip i {
  width: 14px;
  height: 1px;
  background: var(--ink-4);
  opacity: 0.5;
}

.page-body {
  padding: 32px 0 80px;
}

.layout {
  display: grid;
  grid-template-columns: 1fr 336px;
  gap: 26px;
  align-items: start;
}

.block {
  padding: 26px 28px 28px;
  margin-bottom: 22px;
}

.block-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.block-head h2 {
  font-size: 22px;
}

.head-note {
  font-size: 12.5px;
  color: var(--ink-3);
}

.addr-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
}

.addr {
  position: relative;
  text-align: left;
  padding: 16px 18px 14px;
  border: 1px solid var(--line);
  border-radius: 14px;
  background: #fff;
  transition: all 0.22s ease;
}

.addr:hover {
  border-color: var(--orange);
  transform: translateY(-2px);
}

.addr.on {
  border-color: var(--orange);
  background: var(--orange-l);
}

.addr-top {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.receiver {
  font-size: 14px;
  font-weight: 700;
  color: var(--ink);
}

.phone {
  font-size: 12.5px;
  color: var(--ink-3);
}

.def {
  height: 22px;
  padding: 0 9px;
  font-size: 11px;
}

.addr-text {
  font-size: 12.5px;
  color: var(--ink-2);
  line-height: 1.75;
  margin-top: 6px;
}

.pick {
  display: inline-block;
  font-size: 11px;
  color: var(--orange-d);
  margin-top: 8px;
}

.addr-empty {
  padding: 24px;
  border-radius: 14px;
  background: var(--cream);
  text-align: center;
  font-size: 13px;
  color: var(--ink-3);
}

.addr-empty p {
  margin-bottom: 14px;
}

.goods-list {
  display: flex;
  flex-direction: column;
}

.goods {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 0;
  border-top: 1px solid var(--line);
}

.goods:first-child {
  border-top: 0;
  padding-top: 0;
}

.goods img {
  width: 72px;
  height: 72px;
  border-radius: 12px;
  object-fit: cover;
  flex: 0 0 72px;
  background: var(--cream-2);
}

.g-info {
  flex: 1;
  min-width: 0;
}

.g-name {
  font-size: 13.5px;
  color: var(--ink);
  font-weight: 700;
  line-height: 1.6;
}

.g-meta {
  font-size: 12px;
  color: var(--ink-3);
  margin-top: 4px;
}

.g-sub {
  font-size: 15px;
}

.remark {
  margin: 18px 0 0;
}

.side {
  position: sticky;
  top: 130px;
  padding: 26px 24px 24px;
}

.side-title {
  font-family: var(--serif);
  font-size: 20px;
  color: var(--ink);
  padding-bottom: 14px;
  border-bottom: 1px solid var(--line);
}

.amounts {
  padding: 8px 0 4px;
}

.amounts li {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  font-size: 13px;
  color: var(--ink-2);
  padding: 6px 0;
}

.amounts li b {
  color: var(--ink);
  font-size: 14px;
}

.amounts .freight-tip {
  display: block;
  font-size: 11.5px;
  color: var(--sage);
  text-align: right;
  padding: 0 0 8px;
}

.amounts .total {
  margin-top: 8px;
  padding-top: 14px;
  border-top: 1px dashed var(--line);
}

.price.big {
  font-size: 27px;
  line-height: 1;
}

.side-addr {
  margin-top: 14px;
  padding: 12px 14px;
  border-radius: 12px;
  background: var(--cream);
}

.sa-label {
  font-size: 11px;
  color: var(--ink-3);
  margin-bottom: 4px;
}

.sa-text {
  font-size: 12px;
  color: var(--ink-2);
  line-height: 1.7;
}

.submit {
  width: 100%;
  margin-top: 18px;
}

.side-note {
  font-size: 11.5px;
  color: var(--ink-4);
  text-align: center;
  margin-top: 10px;
  line-height: 1.7;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 16px;
}

.default-line {
  display: flex;
  align-items: center;
  gap: 9px;
  font-size: 13px;
  color: var(--ink-2);
  cursor: pointer;
  margin-top: 4px;
}

.check {
  width: 18px;
  height: 18px;
  border-radius: 6px;
  border: 1px solid var(--ink-4);
  background: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 18px;
  transition: all 0.18s ease;
}

.check.on {
  background: var(--orange);
  border-color: var(--orange);
}

.check.on::after {
  content: '';
  width: 9px;
  height: 5px;
  border-left: 2px solid #fff;
  border-bottom: 2px solid #fff;
  transform: rotate(-45deg) translate(1px, -1px);
}

.dialog-foot {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.empty-title {
  font-size: 17px;
  color: var(--ink);
  font-weight: 700;
}

.empty-sub {
  font-size: 13px;
  margin: 6px 0 22px;
}

.empty-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
}

@media (max-width: 1000px) {
  .layout {
    grid-template-columns: 1fr;
  }

  .side {
    position: static;
  }

  .addr-grid {
    grid-template-columns: 1fr;
  }

  .step-tip {
    display: none;
  }
}
</style>
