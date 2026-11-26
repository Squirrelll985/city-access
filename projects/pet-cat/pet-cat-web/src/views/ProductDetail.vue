<template>
  <div class="product-detail">
    <section class="hero-band">
      <div class="wrap">
        <div class="crumb">
          <router-link to="/">首页</router-link>
          <i>/</i>
          <router-link to="/shop">宠物商城</router-link>
          <i>/</i>
          <span>商品详情</span>
        </div>
        <div class="hero-main">
          <div>
            <p class="kicker">SHOP · 商品详情</p>
            <h1 class="display">看好再下单</h1>
            <p class="hero-desc">48 小时内发出，满 99 元包邮，收到七天内不满意可以退换。</p>
          </div>
        </div>
      </div>
    </section>

    <div class="wrap page-body">
      <div v-if="product" class="main-card card">
        <div class="gallery">
          <div class="main-img">
            <img :src="activeImage" :alt="product.name" />
            <span v-if="off" class="off">{{ off }} 折</span>
          </div>
          <div v-if="gallery.length > 1" class="thumbs">
            <button
              v-for="(img, i) in gallery"
              :key="i"
              class="thumb"
              :class="{ on: i === active }"
              @click="active = i"
            >
              <img :src="img" :alt="`${product.name} 图 ${i + 1}`" />
            </button>
          </div>
        </div>

        <div class="info">
          <div class="row gap-12">
            <span class="tag tag-orange">{{ product.categoryName || '猫咪用品' }}</span>
            <span class="tag tag-sage">现货</span>
          </div>
          <h2 class="p-name">{{ product.name }}</h2>
          <p class="p-sub">{{ product.subtitle }}</p>

          <div class="price-block">
            <span class="price big"><small>¥</small>{{ Number(product.price).toFixed(2) }}</span>
            <s v-if="product.originalPrice">¥{{ Number(product.originalPrice).toFixed(2) }}</s>
            <span v-if="off" class="save">比原价省 ¥{{ (Number(product.originalPrice) - Number(product.price)).toFixed(2) }}</span>
          </div>

          <div class="meta-row">
            <span>已售 {{ product.sales || 0 }} {{ product.unit || '件' }}</span>
            <i></i>
            <span :class="{ low: product.stock < 20 }">库存 {{ product.stock || 0 }}</span>
            <i></i>
            <span>累计评价 {{ Math.max(0, Math.round((product.sales || 0) * 0.18)) }} 条</span>
          </div>

          <div class="qty-row">
            <span class="qty-label">数量</span>
            <div class="stepper">
              <button :disabled="qty <= 1" @click="qty = Math.max(1, qty - 1)">−</button>
              <input v-model.number="qty" class="qty-input" type="number" min="1" :max="maxQty" @blur="normalizeQty" />
              <button :disabled="qty >= maxQty" @click="qty = Math.min(maxQty, qty + 1)">＋</button>
            </div>
            <span class="qty-tip">{{ maxQty > 0 ? `最多可买 ${maxQty} ${product.unit || '件'}` : '暂时缺货' }}</span>
          </div>

          <div class="actions">
            <button class="btn btn-ghost" :disabled="adding || maxQty < 1" @click="addToCart">
              {{ adding ? '加入中…' : '加入购物车' }}
            </button>
            <button class="btn" :disabled="maxQty < 1" @click="buyNow">立即购买</button>
          </div>

          <ul class="promise">
            <li><span>·</span> 天津仓发货，下午三点前下单当天出库</li>
            <li><span>·</span> 猫粮类商品可查生产批次与保质期</li>
            <li><span>·</span> 拆封后非质量问题不支持退货，请确认规格再买</li>
          </ul>
        </div>
      </div>

      <div v-else class="main-loading card" v-loading="loading"></div>

      <div v-if="product" class="detail-block card">
        <div class="block-head">
          <p class="eyebrow">DETAIL</p>
          <h2 class="display">商品详情</h2>
        </div>
        <p class="detail-text">{{ product.detail || '这款商品的详细说明还在补充，可以联系客服了解成分、尺寸和适用阶段。' }}</p>
        <div class="spec-grid">
          <div class="spec">
            <span>规格</span>
            <b>{{ product.unit || '件' }}</b>
          </div>
          <div class="spec">
            <span>分类</span>
            <b>{{ product.categoryName || '猫咪用品' }}</b>
          </div>
          <div class="spec">
            <span>发货地</span>
            <b>天津 · 西青</b>
          </div>
          <div class="spec">
            <span>售后</span>
            <b>七天无理由退换</b>
          </div>
        </div>
      </div>

      <section v-if="others.length" class="recommend">
        <div class="sec-head">
          <div>
            <p class="eyebrow">YOU MAY ALSO LIKE</p>
            <h2 class="display">一起买更划算</h2>
            <p class="sub">同类目里回购比较多的几件</p>
          </div>
          <router-link to="/shop" class="sec-more">继续逛 →</router-link>
        </div>
        <div class="product-grid">
          <ProductCard v-for="p in others" :key="p.id" :product="p" />
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { addCart, getProductDetail, getProducts } from '../api'
import { useUserStore } from '../store/user'
import ProductCard from '../components/ProductCard.vue'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const product = ref(null)
const others = ref([])
const loading = ref(true)
const active = ref(0)
const qty = ref(1)
const adding = ref(false)

const gallery = computed(() => {
  if (!product.value) return []
  const imgs = String(product.value.images || '')
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)
  const all = [product.value.cover, ...imgs].filter(Boolean)
  return all.filter((v, i) => all.indexOf(v) === i)
})

const activeImage = computed(
  () => gallery.value[active.value] || product.value?.cover || '/upload/product/1.jpg'
)

const off = computed(() => {
  if (!product.value) return ''
  const p = Number(product.value.price)
  const o = Number(product.value.originalPrice || 0)
  if (!o || o <= p) return ''
  return (p / o * 10).toFixed(1)
})

const maxQty = computed(() => Number(product.value?.stock || 0))

async function loadDetail() {
  loading.value = true
  try {
    const res = await getProductDetail(route.params.id)
    product.value = res.data || null
    active.value = 0
    qty.value = 1
  } catch (e) {
    product.value = null
  } finally {
    loading.value = false
  }
}

async function loadOthers() {
  try {
    const params = { page: 1, size: 8, sort: 'sales' }
    if (product.value?.categoryId) params.categoryId = product.value.categoryId
    const res = await getProducts(params)
    const records = res.data?.records || []
    others.value = records.filter((p) => String(p.id) !== String(route.params.id)).slice(0, 4)
  } catch (e) {
    others.value = []
  }
}

function needLogin() {
  if (store.isLogin) return false
  router.push({ path: '/login', query: { redirect: route.fullPath } })
  return true
}

function normalizeQty() {
  const max = Math.max(1, maxQty.value)
  const n = Math.round(Number(qty.value) || 1)
  qty.value = Math.min(Math.max(1, n), max)
  return qty.value
}

async function addToCart() {
  if (needLogin()) return
  const quantity = normalizeQty()
  adding.value = true
  try {
    await addCart({ productId: product.value.id, quantity })
    ElMessage.success('已加入购物车')
    store.refreshCart()
  } catch (e) {
    /* 加入失败的原因由请求拦截器提示 */
  } finally {
    adding.value = false
  }
}

function buyNow() {
  if (needLogin()) return
  const quantity = normalizeQty()
  router.push({
    path: '/checkout',
    query: { productId: product.value.id, quantity }
  })
}

watch(
  () => route.params.id,
  async () => {
    await loadDetail()
    loadOthers()
  }
)

async function init() {
  await loadDetail()
  loadOthers()
}

init()
</script>

<style scoped>
.hero-band {
  position: relative;
  padding: 28px 0 34px;
  background: linear-gradient(150deg, #fdf8f2 0%, #f7eee3 100%);
  border-bottom: 1px solid var(--line);
  overflow: hidden;
}

.hero-band::before {
  content: '';
  position: absolute;
  right: -70px;
  top: -200px;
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

.page-body {
  padding: 32px 0 80px;
}

.main-card {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 48px;
  padding: 30px;
}

.main-img {
  position: relative;
  aspect-ratio: 1 / 1;
  border-radius: 18px;
  overflow: hidden;
  background: #f6f2ec;
}

.main-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.off {
  position: absolute;
  top: 16px;
  left: 16px;
  padding: 3px 10px;
  border-radius: 8px;
  background: var(--orange);
  color: #fff;
  font-size: 12px;
  letter-spacing: 0.5px;
}

.thumbs {
  display: flex;
  gap: 10px;
  margin-top: 12px;
}

.thumb {
  width: 74px;
  height: 74px;
  padding: 3px;
  border: 1px solid var(--line);
  border-radius: 13px;
  background: #fff;
  overflow: hidden;
  transition: border-color 0.2s;
}

.thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 9px;
}

.thumb.on {
  border-color: var(--orange);
}

.info {
  padding: 8px 6px 0 0;
}

.p-name {
  font-family: var(--serif);
  font-size: 29px;
  color: var(--ink);
  letter-spacing: 1px;
  line-height: 1.45;
  margin-top: 14px;
}

.p-sub {
  font-size: 13.5px;
  color: var(--ink-3);
  margin-top: 8px;
  line-height: 1.8;
}

.price-block {
  display: flex;
  align-items: baseline;
  gap: 12px;
  flex-wrap: wrap;
  margin-top: 22px;
  padding: 18px 20px;
  border-radius: 14px;
  background: linear-gradient(100deg, #fdf1e8 0%, #faf6f0 100%);
}

.price.big {
  font-size: 36px;
  line-height: 1;
}

.price-block s {
  font-size: 13px;
  color: var(--ink-4);
}

.price-block .save {
  font-size: 12px;
  color: var(--orange-d);
  background: rgba(255, 255, 255, 0.8);
  padding: 2px 9px;
  border-radius: 999px;
}

.meta-row {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12.5px;
  color: var(--ink-3);
  margin-top: 16px;
}

.meta-row i {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: var(--ink-4);
}

.meta-row .low {
  color: var(--orange-d);
}

.qty-row {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 24px;
}

.qty-label {
  font-size: 13px;
  color: var(--ink-2);
  font-weight: 700;
}

.stepper {
  display: flex;
  align-items: center;
  height: 40px;
  border: 1px solid var(--line);
  border-radius: 999px;
  overflow: hidden;
  background: #fff;
}

.stepper button {
  width: 38px;
  height: 100%;
  border: 0;
  background: transparent;
  font-size: 16px;
  color: var(--ink-2);
  transition: background 0.2s;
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
  width: 48px;
  height: 100%;
  border: 0;
  outline: none;
  text-align: center;
  font-family: inherit;
  font-size: 14px;
  color: var(--ink);
  background: transparent;
  -moz-appearance: textfield;
}

.qty-input::-webkit-outer-spin-button,
.qty-input::-webkit-inner-spin-button {
  -webkit-appearance: none;
  margin: 0;
}

.qty-tip {
  font-size: 12px;
  color: var(--ink-3);
}

.actions {
  display: flex;
  gap: 12px;
  margin-top: 26px;
}

.actions .btn {
  flex: 1;
}

.promise {
  margin-top: 26px;
  padding-top: 20px;
  border-top: 1px dashed var(--line);
}

.promise li {
  font-size: 12.5px;
  color: var(--ink-3);
  line-height: 2;
  display: flex;
  gap: 8px;
}

.promise li span {
  color: var(--orange);
}

.main-loading {
  height: 520px;
}

.detail-block {
  margin-top: 26px;
  padding: 34px 36px 30px;
}

.block-head .eyebrow {
  font-size: 11.5px;
  letter-spacing: 3px;
  color: var(--orange);
  margin-bottom: 6px;
}

.block-head h2 {
  font-size: 27px;
}

.detail-text {
  margin-top: 18px;
  font-size: 14.5px;
  line-height: 2.05;
  color: var(--ink-2);
  white-space: pre-line;
}

.spec-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
  margin-top: 26px;
  padding-top: 24px;
  border-top: 1px solid var(--line);
}

.spec {
  padding: 16px 18px;
  border-radius: 14px;
  background: var(--cream);
}

.spec span {
  display: block;
  font-size: 11.5px;
  color: var(--ink-3);
  margin-bottom: 4px;
}

.spec b {
  font-size: 13.5px;
  color: var(--ink);
}

.recommend {
  padding-top: 60px;
}

.product-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 22px;
}

@media (max-width: 1080px) {
  .main-card {
    grid-template-columns: 1fr;
    gap: 26px;
  }

  .product-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .spec-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
