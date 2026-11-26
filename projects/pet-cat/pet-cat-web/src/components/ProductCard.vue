<template>
  <div class="p-card card hover-lift">
    <router-link :to="`/shop/${product.id}`" class="cover">
      <img :src="product.cover" :alt="product.name" loading="lazy" />
      <span v-if="off" class="off">{{ off }} 折</span>
    </router-link>
    <div class="body">
      <router-link :to="`/shop/${product.id}`">
        <h3 class="name clamp-2">{{ product.name }}</h3>
      </router-link>
      <p class="sub clamp-2">{{ product.subtitle }}</p>
      <div class="foot">
        <div class="money">
          <span class="price"><small>¥</small>{{ Number(product.price).toFixed(1) }}</span>
          <s v-if="product.originalPrice">¥{{ Number(product.originalPrice).toFixed(1) }}</s>
        </div>
        <span class="sales">已售 {{ product.sales || 0 }}</span>
      </div>
      <button class="add" @click.stop="add">
        <el-icon><Plus /></el-icon>
      </button>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { addCart } from '../api'
import { useUserStore } from '../store/user'

const props = defineProps({
  product: { type: Object, required: true }
})

const store = useUserStore()
const router = useRouter()

const off = computed(() => {
  const p = Number(props.product.price)
  const o = Number(props.product.originalPrice || 0)
  if (!o || o <= p) return ''
  return (p / o * 10).toFixed(0)
})

async function add() {
  if (!store.isLogin) {
    router.push('/login')
    return
  }
  await addCart({ productId: props.product.id, quantity: 1 })
  ElMessage.success('已加入购物车')
  store.refreshCart()
}
</script>

<style scoped>
.p-card {
  position: relative;
  background: #fff;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.cover {
  position: relative;
  display: block;
  aspect-ratio: 1 / 1;
  overflow: hidden;
  background: #f6f2ec;
  padding: 6px;
}

.cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 14px;
  transition: transform 0.7s cubic-bezier(0.2, 0.8, 0.3, 1);
}

.p-card:hover .cover img {
  transform: scale(1.05);
}

.off {
  position: absolute;
  top: 16px;
  left: 16px;
  padding: 2px 9px;
  border-radius: 6px;
  background: var(--orange);
  color: #fff;
  font-size: 11px;
  letter-spacing: 0.5px;
}

.body {
  padding: 14px 18px 20px;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.name {
  font-size: 15px;
  color: var(--ink);
  font-weight: 700;
  line-height: 1.55;
  min-height: 44px;
}

.sub {
  font-size: 12px;
  color: var(--ink-3);
  margin-top: 6px;
  min-height: 34px;
}

.foot {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-top: auto;
  padding-top: 10px;
}

.money {
  display: flex;
  align-items: baseline;
  gap: 6px;
}

.money .price {
  font-size: 21px;
}

.money s {
  font-size: 12px;
  color: var(--ink-4);
}

.sales {
  font-size: 11.5px;
  color: var(--ink-4);
}

.add {
  position: absolute;
  right: 18px;
  bottom: 18px;
  width: 34px;
  height: 34px;
  border-radius: 50%;
  border: 0;
  background: var(--orange-l);
  color: var(--orange-d);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transform: translateY(6px);
  transition: all 0.3s;
}

.p-card:hover .add {
  opacity: 1;
  transform: none;
}

.add:hover {
  background: var(--orange);
  color: #fff;
}
</style>
