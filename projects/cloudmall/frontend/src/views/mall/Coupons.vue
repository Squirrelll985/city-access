<template>
  <div class="page">
    <div class="coupon-hero">
      <div class="hero-title">领券中心</div>
      <div class="hero-sub">下单立减，好券先到先得</div>
    </div>

    <div class="coupon-grid">
      <div v-for="coupon in coupons" :key="coupon.id" class="coupon-card">
        <div class="coupon-left">
          <div class="amount"><span class="symbol">¥</span>{{ money(coupon.discountAmount) }}</div>
          <div class="threshold">满 {{ money(coupon.thresholdAmount) }} 元可用</div>
        </div>
        <div class="coupon-right">
          <div class="coupon-name">{{ coupon.name }}</div>
          <div class="text-muted validity">有效期至 {{ coupon.endTime }}</div>
          <el-button type="danger" size="small" round :disabled="receivedIds.has(coupon.id)" @click="receive(coupon)">
            {{ receivedIds.has(coupon.id) ? '已领取' : '立即领取' }}
          </el-button>
        </div>
      </div>
    </div>

    <el-empty v-if="!coupons.length" description="暂无可领取的优惠券" />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { couponApi } from '../../api'
import { useUserStore } from '../../stores/user'
import { money } from '../../utils/constants'

const router = useRouter()
const userStore = useUserStore()
const coupons = ref([])
const mine = ref([])
const receivedIds = computed(() => new Set(mine.value.map((item) => item.couponId)))

async function load() {
  coupons.value = await couponApi.list()
  if (userStore.token) {
    mine.value = await couponApi.my()
  }
}

async function receive(coupon) {
  if (!userStore.token) {
    router.push({ path: '/login', query: { redirect: '/coupons' } })
    return
  }
  try {
    await couponApi.receive(coupon.id)
    ElMessage.success('领取成功，可在个人中心查看')
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

onMounted(async () => {
  try {
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  }
})
</script>

<style scoped>
.coupon-hero {
  background: linear-gradient(120deg, #ff7a45, #e4393c);
  color: #fff;
  border-radius: 16px;
  padding: 30px 34px;
  margin-bottom: 24px;
}

.hero-title {
  font-size: 26px;
  font-weight: 800;
  letter-spacing: 2px;
}

.hero-sub {
  margin-top: 8px;
  opacity: 0.9;
}

.coupon-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

@media (max-width: 900px) {
  .coupon-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

.coupon-card {
  display: flex;
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(31, 45, 61, 0.06);
}

.coupon-left {
  width: 130px;
  background: linear-gradient(160deg, #fff1ee, #ffe1da);
  color: #e4393c;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 18px 8px;
  border-right: 1px dashed #f3c5bd;
}

.amount {
  font-size: 30px;
  font-weight: 800;
}

.symbol {
  font-size: 16px;
  margin-right: 2px;
}

.threshold {
  font-size: 12px;
  margin-top: 4px;
}

.coupon-right {
  flex: 1;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  align-items: flex-start;
}

.coupon-name {
  font-weight: 600;
  font-size: 15px;
}

.validity {
  font-size: 12px;
}
</style>
