<template>
  <div class="cart">
    <section class="hero-band">
      <div class="wrap">
        <div class="crumb">
          <router-link to="/">首页</router-link>
          <i>/</i>
          <span>购物车</span>
        </div>
        <div class="hero-main">
          <div>
            <p class="kicker">CART · 待结算</p>
            <h1 class="display">购物车</h1>
            <p class="hero-desc">满 99 元包邮，不足 99 元加 10 元运费。下单前再看一眼规格和数量。</p>
          </div>
          <div class="hero-side">
            <div class="side-item">
              <b class="mono">{{ items.length }}</b>
              <span>种商品</span>
            </div>
            <router-link to="/shop" class="btn btn-ghost btn-sm">继续逛逛</router-link>
          </div>
        </div>
      </div>
    </section>

    <div v-loading="loading" class="wrap page-body">
      <template v-if="items.length">
        <div class="cart-card card">
          <div class="thead">
            <div class="col-check">
              <span class="check" :class="{ on: allChecked }" @click="toggleAll"></span>
              <span>全选</span>
            </div>
            <span>商品</span>
            <span class="t-right">单价</span>
            <span class="t-center">数量</span>
            <span class="t-right">小计</span>
            <span class="t-center">操作</span>
          </div>

          <div v-for="item in items" :key="item.id" class="row">
            <div class="col-check">
              <span
                class="check"
                :class="{ on: selected.includes(item.id) }"
                @click="toggle(item.id)"
              ></span>
            </div>

            <div class="goods">
              <router-link :to="`/shop/${item.productId}`" class="thumb">
                <img :src="item.productCover || '/upload/product/1.jpg'" :alt="item.productName" />
              </router-link>
              <div class="g-info">
                <router-link :to="`/shop/${item.productId}`" class="g-name clamp-2">
                  {{ item.productName }}
                </router-link>
                <p class="g-meta">库存 {{ item.stock ?? '—' }} 件 · 天津仓发货</p>
              </div>
            </div>

            <span class="t-right price">¥{{ Number(item.price).toFixed(2) }}</span>

            <div class="stepper">
              <button :disabled="item.quantity <= 1" @click="changeQty(item, -1)">−</button>
              <input :value="item.quantity" class="qty-input" readonly />
              <button :disabled="item.quantity >= (item.stock || 1)" @click="changeQty(item, 1)">＋</button>
            </div>

            <span class="t-right price subtotal">
              ¥{{ (Number(item.price) * item.quantity).toFixed(2) }}
            </span>

            <div class="t-center">
              <button class="del" @click="remove(item)">删除</button>
            </div>
          </div>
        </div>

        <div class="summary card">
          <div class="sum-left">
            <span class="check-label" @click="toggleAll">
              <span class="check" :class="{ on: allChecked }"></span>
              全选
            </span>
            <button class="link" :disabled="!selected.length" @click="removeSelected">删除选中</button>
            <button class="link" @click="clearAll">清空购物车</button>
          </div>
          <div class="sum-right">
            <div class="sum-text">
              <p>
                已选 <b class="mono">{{ selected.length }}</b> 件商品，共
                <b class="mono">{{ selectedQty }}</b> 件
              </p>
              <p class="sum-total">
                合计
                <span class="price big"><small>¥</small>{{ selectedTotal.toFixed(2) }}</span>
              </p>
              <p class="sum-freight">
                {{ selectedTotal >= 99 ? '已满足包邮条件' : '还差 ¥' + (99 - selectedTotal).toFixed(2) + ' 包邮' }}
              </p>
            </div>
            <button class="btn checkout" :disabled="!selected.length" @click="goCheckout">去结算</button>
          </div>
        </div>
      </template>

      <div v-else-if="!loading" class="empty cart-empty">
        <div class="icon">🛒</div>
        <p class="empty-title">购物车里还没有东西</p>
        <p class="empty-sub">猫粮快见底的时候，人会突然想起来这件事</p>
        <div class="empty-actions">
          <router-link to="/shop" class="btn">去商城挑点</router-link>
          <router-link to="/cats" class="btn btn-ghost">看看待领养的猫</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { clearCart, deleteCart, getCart, updateCart } from '../api'
import { useUserStore } from '../store/user'

const router = useRouter()
const store = useUserStore()

const items = ref([])
const selected = ref([])
const loading = ref(true)

const allChecked = computed(
  () => items.value.length > 0 && selected.value.length === items.value.length
)

const selectedItems = computed(() => items.value.filter((i) => selected.value.includes(i.id)))

const selectedQty = computed(() =>
  selectedItems.value.reduce((sum, i) => sum + (i.quantity || 0), 0)
)

const selectedTotal = computed(() =>
  selectedItems.value.reduce((sum, i) => sum + Number(i.price || 0) * (i.quantity || 0), 0)
)

async function load() {
  loading.value = true
  try {
    const res = await getCart()
    items.value = res.data || []
    selected.value = items.value.map((i) => i.id)
  } catch (e) {
    items.value = []
    selected.value = []
  } finally {
    loading.value = false
  }
}

function toggle(id) {
  if (selected.value.includes(id)) {
    selected.value = selected.value.filter((x) => x !== id)
  } else {
    selected.value = selected.value.concat(id)
  }
}

function toggleAll() {
  selected.value = allChecked.value ? [] : items.value.map((i) => i.id)
}

async function changeQty(item, delta) {
  const next = item.quantity + delta
  if (next < 1 || next > (item.stock || 1)) return
  const prev = item.quantity
  item.quantity = next
  try {
    await updateCart(item.id, next)
    store.refreshCart()
  } catch (e) {
    item.quantity = prev
  }
}

async function remove(item) {
  try {
    await ElMessageBox.confirm(`确定把「${item.productName}」从购物车里删掉吗？`, '删除商品', {
      confirmButtonText: '删除',
      cancelButtonText: '再想想',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteCart(item.id)
    items.value = items.value.filter((i) => i.id !== item.id)
    selected.value = selected.value.filter((x) => x !== item.id)
    store.refreshCart()
    ElMessage.success('已删除')
  } catch (e) {
    /* 失败原因由请求拦截器提示 */
  }
}

async function removeSelected() {
  if (!selected.value.length) return
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${selected.value.length} 种商品吗？`, '删除商品', {
      confirmButtonText: '删除',
      cancelButtonText: '再想想',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  const ids = selected.value.slice()
  try {
    for (const id of ids) {
      await deleteCart(id)
    }
    items.value = items.value.filter((i) => !ids.includes(i.id))
    selected.value = []
    store.refreshCart()
    ElMessage.success('已删除')
  } catch (e) {
    /* 失败原因由请求拦截器提示 */
    load()
  }
}

async function clearAll() {
  try {
    await ElMessageBox.confirm('清空后购物车里的商品需要重新添加，确定吗？', '清空购物车', {
      confirmButtonText: '清空',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await clearCart()
    items.value = []
    selected.value = []
    store.refreshCart()
    ElMessage.success('购物车已清空')
  } catch (e) {
    /* 失败原因由请求拦截器提示 */
  }
}

function goCheckout() {
  if (!selected.value.length) {
    ElMessage.warning('请先选择要结算的商品')
    return
  }
  router.push({ path: '/checkout', query: { cartIds: selected.value.join(',') } })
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
  right: -70px;
  top: -190px;
  width: 420px;
  height: 420px;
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
  gap: 26px;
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

.cart-card {
  padding: 0 26px;
  overflow: hidden;
}

.thead,
.row {
  display: grid;
  grid-template-columns: 104px 1fr 112px 132px 112px 72px;
  align-items: center;
  gap: 8px;
}

.thead {
  height: 54px;
  font-size: 12px;
  color: var(--ink-3);
  border-bottom: 1px solid var(--line);
}

.row {
  padding: 18px 0;
  border-bottom: 1px solid var(--line);
}

.row:last-child {
  border-bottom: 0;
}

.col-check {
  display: flex;
  align-items: center;
  gap: 9px;
  font-size: 12.5px;
  color: var(--ink-2);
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
  cursor: pointer;
  flex: 0 0 18px;
  transition: all 0.18s ease;
}

.check:hover {
  border-color: var(--orange);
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

.goods {
  display: flex;
  gap: 14px;
  align-items: center;
  min-width: 0;
}

.thumb {
  width: 82px;
  height: 82px;
  flex: 0 0 82px;
  border-radius: 12px;
  overflow: hidden;
  background: var(--cream-2);
}

.thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.g-info {
  min-width: 0;
}

.g-name {
  font-size: 14px;
  color: var(--ink);
  font-weight: 700;
  line-height: 1.6;
  transition: color 0.2s;
}

.g-name:hover {
  color: var(--orange);
}

.g-meta {
  font-size: 11.5px;
  color: var(--ink-4);
  margin-top: 5px;
}

.t-right {
  text-align: right;
}

.t-center {
  text-align: center;
}

.price {
  font-size: 14px;
}

.subtotal {
  font-size: 16px;
}

.stepper {
  display: inline-flex;
  align-items: center;
  justify-self: center;
  height: 34px;
  border: 1px solid var(--line);
  border-radius: 999px;
  overflow: hidden;
  background: #fff;
}

.stepper button {
  width: 32px;
  height: 100%;
  border: 0;
  background: transparent;
  color: var(--ink-2);
  font-size: 14px;
  transition: background 0.18s;
}

.stepper button:hover:not([disabled]) {
  background: var(--cream);
  color: var(--orange);
}

.stepper button[disabled] {
  color: var(--ink-4);
  cursor: not-allowed;
}

.qty-input {
  width: 40px;
  border: 0;
  outline: none;
  text-align: center;
  font-family: inherit;
  font-size: 13.5px;
  color: var(--ink);
  background: transparent;
}

.del {
  border: 0;
  background: transparent;
  font-size: 12.5px;
  color: var(--ink-3);
  padding: 4px;
  transition: color 0.2s;
}

.del:hover {
  color: var(--orange-d);
}

.summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-top: 22px;
  padding: 18px 26px;
}

.sum-left {
  display: flex;
  align-items: center;
  gap: 22px;
}

.check-label {
  display: flex;
  align-items: center;
  gap: 9px;
  font-size: 13px;
  color: var(--ink-2);
  cursor: pointer;
}

.link {
  border: 0;
  background: transparent;
  font-size: 12.5px;
  color: var(--ink-3);
  padding: 0;
  transition: color 0.2s;
}

.link:hover:not([disabled]) {
  color: var(--orange);
}

.link[disabled] {
  color: var(--ink-4);
  cursor: not-allowed;
}

.sum-right {
  display: flex;
  align-items: center;
  gap: 26px;
}

.sum-text {
  text-align: right;
  font-size: 12.5px;
  color: var(--ink-3);
  line-height: 1.7;
}

.sum-text b {
  color: var(--ink);
  font-size: 14px;
}

.sum-total {
  display: flex;
  align-items: baseline;
  justify-content: flex-end;
  gap: 8px;
  color: var(--ink-2);
  font-size: 13px;
}

.price.big {
  font-size: 28px;
  line-height: 1;
}

.sum-freight {
  font-size: 11.5px;
  color: var(--sage);
}

.checkout {
  min-width: 148px;
}

.cart-empty {
  padding: 96px 0;
  background: #fff;
  border-radius: var(--radius);
  border: 1px solid var(--line);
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
  .thead,
  .row {
    grid-template-columns: 40px 1fr 90px;
    row-gap: 10px;
  }

  .thead span:nth-child(2) {
    display: none;
  }

  .thead {
    display: none;
  }

  .row {
    grid-template-columns: 40px 1fr;
  }

  .row .price,
  .row .stepper,
  .row .t-center {
    grid-column: 2;
    justify-self: start;
    text-align: left;
  }

  .summary {
    flex-direction: column;
    align-items: flex-start;
  }

  .sum-right {
    width: 100%;
    justify-content: space-between;
  }
}
</style>
