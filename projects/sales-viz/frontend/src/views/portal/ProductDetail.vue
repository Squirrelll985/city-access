<template>
  <div class="detail" v-loading="loading">
    <div class="main-card" v-if="product">
      <div class="gallery">
        <img :src="product.image" :alt="product.name" />
      </div>
      <div class="info">
        <h1>{{ product.name }}</h1>
        <div class="sub">{{ product.brand }} · {{ product.spec }} · {{ product.unit }}</div>

        <div class="price-box">
          <div class="price-row">
            <span class="label">售价</span>
            <span class="big-price">¥{{ product.price }}</span>
            <span class="origin">市场价 ¥{{ (Number(product.price) * 1.2).toFixed(2) }}</span>
          </div>
          <div class="meta-row">
            <span>累计销量 {{ product.sales }}</span>
            <span>库存 {{ product.stock }}</span>
            <span>条形码 {{ product.barcode }}</span>
          </div>
        </div>

        <div class="line">
          <span class="label">分类</span>
          <el-tag effect="plain" type="success">{{ product.categoryName }}</el-tag>
        </div>
        <div class="line">
          <span class="label">配送</span>
          <span class="text">天津市内满 99 元免运费，门店 3 公里范围内 2 小时送达</span>
        </div>
        <div class="line">
          <span class="label">服务</span>
          <span class="text">七天无理由退换 · 坏果包赔 · 开封前可退</span>
        </div>

        <div class="line buy-line">
          <span class="label">数量</span>
          <el-input-number v-model="quantity" :min="1" :max="Math.max(1, product.stock)" />
          <span class="stock-tip" v-if="product.stock <= product.warnStock">库存紧张，仅剩 {{ product.stock }} 件</span>
        </div>

        <div class="actions">
          <el-button size="large" class="cart-btn" :icon="ShoppingCart" @click="addToCart">加入购物车</el-button>
          <el-button size="large" type="danger" class="buy-btn" @click="buyNow">立即购买</el-button>
        </div>
      </div>
    </div>

    <div class="extra">
      <div class="desc-card">
        <h3 class="section-title">商品详情</h3>
        <p class="desc-text">{{ product?.description }}</p>
        <table class="attr">
          <tbody>
            <tr><td>商品名称</td><td>{{ product?.name }}</td><td>品牌</td><td>{{ product?.brand }}</td></tr>
            <tr><td>规格</td><td>{{ product?.spec }}</td><td>计量单位</td><td>{{ product?.unit }}</td></tr>
            <tr><td>所属分类</td><td>{{ product?.categoryName }}</td><td>上架时间</td><td>{{ product?.createTime }}</td></tr>
          </tbody>
        </table>
      </div>
      <div class="recommend-card">
        <h3 class="section-title">同类推荐</h3>
        <div class="rec-item" v-for="p in recommends" :key="p.id" @click="go(p.id)">
          <img :src="p.image" :alt="p.name" />
          <div class="rec-info">
            <div class="rec-name">{{ p.name }}</div>
            <div class="price">{{ p.price }}</div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ShoppingCart } from '@element-plus/icons-vue'
import { getProductDetail, getRecommend, addCart } from '../../api'
import { useUserStore } from '../../stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const product = ref(null)
const recommends = ref([])
const quantity = ref(1)
const loading = ref(false)

function notifyCart() {
  window.dispatchEvent(new Event('smv-cart-change'))
}

async function load() {
  loading.value = true
  try {
    const res = await getProductDetail(route.params.id)
    product.value = res.data
    quantity.value = 1
    const rec = await getRecommend(5)
    recommends.value = (rec.data || []).filter((p) => p.id !== Number(route.params.id)).slice(0, 4)
  } finally {
    loading.value = false
  }
}

function go(id) {
  router.push('/product/' + id)
}

function requireLogin() {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return false
  }
  return true
}

async function addToCart() {
  if (!requireLogin()) return
  await addCart({ productId: product.value.id, quantity: quantity.value })
  ElMessage.success('已加入购物车')
  notifyCart()
}

async function buyNow() {
  if (!requireLogin()) return
  await addCart({ productId: product.value.id, quantity: quantity.value })
  notifyCart()
  router.push('/cart')
}

watch(() => route.params.id, load)

onMounted(load)
</script>

<style scoped>
.main-card {
  background: #fff;
  border-radius: 14px;
  padding: 24px;
  display: flex;
  gap: 34px;
}

.gallery {
  width: 380px;
  height: 380px;
  border-radius: 12px;
  overflow: hidden;
  background: #f7f9fb;
  flex-shrink: 0;
}

.gallery img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.info {
  flex: 1;
}

.info h1 {
  font-size: 24px;
  margin: 0 0 10px;
  color: #1f2937;
  font-weight: 600;
}

.sub {
  color: #94a3b8;
  font-size: 13px;
  margin-bottom: 18px;
}

.price-box {
  background: linear-gradient(100deg, #fff5f2, #fffaf8);
  border-radius: 10px;
  padding: 16px 18px;
  margin-bottom: 18px;
}

.price-row {
  display: flex;
  align-items: baseline;
  gap: 12px;
}

.label {
  font-size: 13px;
  color: #94a3b8;
  width: 42px;
  display: inline-block;
}

.big-price {
  font-size: 30px;
  color: #e5484d;
  font-weight: 600;
}

.origin {
  font-size: 12px;
  color: #b0b7c3;
  text-decoration: line-through;
}

.meta-row {
  display: flex;
  gap: 26px;
  margin-top: 12px;
  font-size: 12px;
  color: #94a3b8;
}

.line {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 0;
  font-size: 13px;
}

.line .text {
  color: #475569;
}

.buy-line {
  border-top: 1px dashed #eef2f6;
  margin-top: 8px;
  padding-top: 16px;
}

.stock-tip {
  color: #e5484d;
  font-size: 12px;
}

.actions {
  display: flex;
  gap: 14px;
  margin-top: 20px;
}

.cart-btn {
  width: 170px;
  background: #f0f9f2;
  border-color: #cfe9d5;
  color: #2f9e44;
  font-weight: 600;
}

.buy-btn {
  width: 170px;
  font-weight: 600;
}

.extra {
  display: flex;
  gap: 18px;
  margin-top: 18px;
}

.desc-card {
  flex: 1;
  background: #fff;
  border-radius: 14px;
  padding: 20px 24px;
}

.desc-text {
  color: #475569;
  font-size: 14px;
  line-height: 2;
}

.attr {
  width: 100%;
  border-collapse: collapse;
  margin-top: 16px;
  font-size: 13px;
}

.attr td {
  border: 1px solid #eef2f6;
  padding: 10px 14px;
  color: #475569;
}

.attr td:nth-child(odd) {
  background: #f8fafc;
  color: #94a3b8;
  width: 110px;
}

.recommend-card {
  width: 300px;
  background: #fff;
  border-radius: 14px;
  padding: 20px;
}

.rec-item {
  display: flex;
  gap: 10px;
  padding: 9px 0;
  cursor: pointer;
  border-bottom: 1px dashed #f1f5f9;
}

.rec-item img {
  width: 54px;
  height: 54px;
  border-radius: 8px;
  object-fit: cover;
  background: #f7f9fb;
}

.rec-name {
  font-size: 13px;
  color: #475569;
  margin-bottom: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 190px;
}

.rec-item .price {
  font-size: 14px;
}
</style>
