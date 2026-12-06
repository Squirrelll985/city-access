<script setup>
import { onMounted, ref, computed } from 'vue'
import { RouterLink } from 'vue-router'
import * as api from '../../api.js'
import { categoryLabel, statusLabel } from '../../utils.js'
import { itemImageSrc, onItemImageError } from '../../utils/itemImage.js'

const items = ref([])
const bulletins = ref([])
const slide = ref(0)

const unsold = computed(() => items.value.filter((i) => i.status === 0))
const latest = computed(() => [...unsold.value].reverse().slice(0, 8))
const heroItems = computed(() => latest.value.slice(0, 3))
const heroCurrent = computed(() => heroItems.value[slide.value] || { itemId: 'banner' })

const demoSteps = [
  { n: 1, title: '用户浏览购买', desc: 'u003 登录 → 选商品 → 详情页购买 → 我的订单', link: '/mall/items', role: 'USER' },
  { n: 2, title: '商家上架货源', desc: 'u002 登录 → 我的货源 → 上架并上传图片 → 成交订单', link: '/merchant/items', role: 'MERCHANT' },
  { n: 3, title: '管理员运维', desc: 'u001 登录 → 公告/订单/全站统计', link: '/admin', role: 'ADMIN' },
]

onMounted(async () => {
  const [it, an] = await Promise.all([api.getItems(), api.getAnnouncements()])
  items.value = it
  bulletins.value = an
  setInterval(() => {
    if (heroItems.value.length) {
      slide.value = (slide.value + 1) % heroItems.value.length
    }
  }, 4500)
})

function imgUrl(it) {
  return itemImageSrc(it, 640, 280)
}
</script>

<template>
  <div class="mall-home">
    <section class="demo card">
      <div class="sec-head">
        <span class="bar" />
        <h2>演示流程（密码均为 123456）</h2>
      </div>
      <div class="steps">
        <div v-for="s in demoSteps" :key="s.n" class="step">
          <span class="num">{{ s.n }}</span>
          <div>
            <strong>{{ s.title }}</strong>
            <p class="muted">{{ s.desc }}</p>
            <RouterLink :to="s.link" class="go">开始体验 →</RouterLink>
          </div>
        </div>
      </div>
    </section>

    <section class="hero card" v-if="heroItems.length">
      <RouterLink :to="`/mall/items/${heroCurrent.itemId}`" class="hero-link">
        <div
          class="hero-bg"
          :style="{ backgroundImage: `url(${imgUrl(heroCurrent)})` }"
        />
        <div class="hero-cap">
          <span class="hero-title">{{ heroCurrent.itemName }}</span>
          <span class="hero-price">¥ {{ Number(heroCurrent.price).toFixed(0) }}</span>
        </div>
      </RouterLink>
      <div class="dots">
        <span v-for="(_, i) in heroItems" :key="i" :class="{ on: slide === i }" />
      </div>
    </section>

    <section class="notice card">
      <div class="sec-head">
        <span class="bar" />
        <h2>通知公告</h2>
      </div>
      <div v-for="b in bulletins" :key="b.id" class="notice-block">
        <h3>{{ b.title }}</h3>
        <p class="muted">{{ b.content }}</p>
      </div>
    </section>

    <section class="latest">
      <div class="sec-head">
        <span class="bar" />
        <h2>最新在售</h2>
        <RouterLink to="/mall/items" class="more">查看更多 →</RouterLink>
      </div>
      <div class="grid">
        <RouterLink
          v-for="it in latest"
          :key="it.itemId"
          :to="`/mall/items/${it.itemId}`"
          class="pcard card"
        >
          <div class="ph">
            <img :src="imgUrl(it)" :alt="it.itemName" loading="lazy" @error="onItemImageError($event, it, 640, 280)" />
            <span class="price">¥ {{ Number(it.price).toFixed(0) }}</span>
          </div>
          <div class="pb">
            <div class="t">{{ it.itemName }}</div>
            <div class="muted s">{{ it.sellerName }} · {{ categoryLabel(it.category) }}</div>
            <span class="badge badge-ok">{{ statusLabel(it.status) }}</span>
          </div>
        </RouterLink>
      </div>
    </section>
  </div>
</template>

<style scoped>
.mall-home {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
}
.demo {
  padding: 1.1rem 1.25rem;
  background: linear-gradient(135deg, #f0fdfa 0%, #fff 60%);
  border: 1px solid #99f6e4;
}
.steps {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 1rem;
}
.step {
  display: flex;
  gap: 0.75rem;
  align-items: flex-start;
}
.num {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: #0d9488;
  color: #fff;
  font-weight: 700;
  font-size: 0.85rem;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.step strong {
  display: block;
  margin-bottom: 0.2rem;
  font-size: 0.92rem;
}
.step p {
  margin: 0 0 0.35rem;
  font-size: 0.8rem;
  line-height: 1.45;
}
.go {
  font-size: 0.82rem;
  font-weight: 600;
  color: var(--primary);
}
.hero {
  position: relative;
  overflow: hidden;
  padding: 0;
  min-height: 200px;
}
.hero-link {
  display: block;
  position: relative;
}
.hero-bg {
  height: 220px;
  background-size: cover;
  background-position: center;
  filter: saturate(1.05);
  transition: background-image 0.4s ease;
}
.hero-cap {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 1rem 1.25rem;
  background: linear-gradient(transparent, rgba(0, 0, 0, 0.55));
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  color: #fff;
}
.hero-title {
  font-weight: 700;
  font-size: 1.05rem;
}
.hero-price {
  font-weight: 800;
  font-size: 1.2rem;
}
.dots {
  position: absolute;
  bottom: 10px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  gap: 6px;
}
.dots span {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.5);
}
.dots span.on {
  background: #fff;
  width: 18px;
  border-radius: 999px;
}
.notice {
  padding: 1.1rem 1.25rem;
}
.sec-head {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  margin-bottom: 0.85rem;
}
.sec-head h2 {
  margin: 0;
  flex: 1;
  font-size: 1.05rem;
}
.bar {
  width: 4px;
  height: 18px;
  background: var(--primary);
  border-radius: 2px;
}
.more {
  font-size: 0.85rem;
  color: var(--primary);
  font-weight: 600;
}
.notice-block h3 {
  margin: 0 0 0.35rem;
  font-size: 0.95rem;
}
.notice-block p {
  margin: 0;
  line-height: 1.55;
}
.latest .grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 1rem;
}
.pcard {
  overflow: hidden;
  padding: 0;
  transition: transform 0.15s ease, box-shadow 0.15s ease;
}
.pcard:hover {
  transform: translateY(-3px);
  box-shadow: 0 12px 32px rgba(15, 23, 42, 0.12);
}
.ph {
  position: relative;
}
.ph img {
  width: 100%;
  height: 140px;
  object-fit: cover;
  display: block;
}
.price {
  position: absolute;
  top: 8px;
  right: 8px;
  background: #e11d48;
  color: #fff;
  font-size: 0.78rem;
  font-weight: 700;
  padding: 0.2rem 0.45rem;
  border-radius: 6px;
}
.pb {
  padding: 0.65rem 0.75rem 0.85rem;
}
.t {
  font-weight: 600;
  font-size: 0.92rem;
}
.s {
  font-size: 0.78rem;
  margin: 0.25rem 0 0.4rem;
}
</style>
