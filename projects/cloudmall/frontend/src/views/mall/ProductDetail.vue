<template>
  <div class="page">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item>{{ product?.categoryName || '商品详情' }}</el-breadcrumb-item>
    </el-breadcrumb>

    <div v-if="product" class="detail panel">
      <div class="gallery">
        <img :src="product.mainImage" class="main-image" :alt="product.name" />
      </div>

      <div class="info">
        <h1 class="title">{{ product.name }}</h1>
        <div class="sales">已售 {{ product.sales }} 件 · 库存 {{ product.stock }}</div>

        <div class="price-box">
          <span class="text-muted">促销价</span>
          <span class="price big"><span class="price-symbol">¥</span>{{ money(product.price) }}</span>
          <span v-if="product.marketPrice" class="market">¥{{ money(product.marketPrice) }}</span>
        </div>

        <div class="row">
          <span class="label">分类</span>
          <el-tag size="small" type="info">{{ product.categoryName }}</el-tag>
        </div>

        <div class="row">
          <span class="label">数量</span>
          <el-input-number v-model="quantity" :min="1" :max="Math.max(product.stock, 1)" />
          <span class="text-muted stock-tip">库存 {{ product.stock }} 件</span>
        </div>

        <div class="actions">
          <el-button size="large" type="danger" plain :disabled="product.stock <= 0" @click="add(false)">
            <el-icon style="margin-right: 5px"><ShoppingCart /></el-icon>加入购物车
          </el-button>
          <el-button size="large" type="danger" :disabled="product.stock <= 0" @click="add(true)">立即购买</el-button>
        </div>

        <el-alert v-if="product.stock <= 0" title="该商品暂时缺货" type="warning" :closable="false" show-icon />
      </div>
    </div>

    <el-skeleton v-else :rows="8" animated />

    <div v-if="product" class="desc panel">
      <div class="section-title">商品详情</div>
      <p class="detail-text">{{ product.detail || '暂无详细描述' }}</p>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { cartApi, productApi } from '../../api'
import { useUserStore } from '../../stores/user'
import { useCartStore } from '../../stores/cart'
import { money } from '../../utils/constants'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const cartStore = useCartStore()

const product = ref(null)
const quantity = ref(1)

async function add(goCart) {
  if (!userStore.token) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  try {
    await cartApi.add({ productId: product.value.id, quantity: quantity.value })
    cartStore.refresh()
    ElMessage.success('已加入购物车')
    if (goCart) router.push('/cart')
  } catch (e) {
    ElMessage.error(e.message)
  }
}

onMounted(async () => {
  try {
    product.value = await productApi.detail(route.params.id)
  } catch (e) {
    ElMessage.error(e.message)
  }
})
</script>

<style scoped>
.crumb {
  margin-bottom: 16px;
}

.detail {
  display: flex;
  gap: 36px;
  padding: 26px;
}

.gallery {
  width: 380px;
  flex-shrink: 0;
}

.main-image {
  width: 100%;
  aspect-ratio: 1 / 1;
  object-fit: cover;
  border-radius: 12px;
  background: #f2f3f5;
}

.info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.title {
  font-size: 24px;
  margin: 0;
  line-height: 1.4;
}

.sales {
  color: #909399;
  font-size: 13px;
}

.price-box {
  background: #fff4f2;
  border-radius: 10px;
  padding: 16px 18px;
  display: flex;
  align-items: baseline;
  gap: 10px;
}

.price.big {
  font-size: 32px;
}

.market {
  color: #a8abb2;
  text-decoration: line-through;
  font-size: 14px;
}

.row {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 14px;
}

.label {
  width: 42px;
  color: #909399;
}

.stock-tip {
  margin-left: 4px;
}

.actions {
  display: flex;
  gap: 14px;
  margin-top: 8px;
}

.desc {
  margin-top: 20px;
  padding: 10px 26px 26px;
}

.detail-text {
  line-height: 2;
  color: #4b5563;
  white-space: pre-wrap;
}

@media (max-width: 860px) {
  .detail {
    flex-direction: column;
  }
  .gallery {
    width: 100%;
  }
}
</style>
