<template>
  <div class="home">
    <!-- 首屏 -->
    <section class="hero">
      <div class="hero-bg">
        <span class="blob b1"></span>
        <span class="blob b2"></span>
        <span class="grid-dots"></span>
      </div>
      <div class="wrap hero-inner">
        <div class="hero-text fade-up">
          <p class="eyebrow">
            <span class="line"></span>
            ADOPT · LOVE · REPEAT
          </p>
          <h1 class="display">
            让每一只猫<br />
            都有一个<span class="hl">家</span>
          </h1>
          <p class="lead">
            我们把待领养的猫咪、放心的猫粮用品、专业的上门洗护放在同一个地方。
            从看见它到接它回家，中间需要走的每一步，这里都替你想好了。
          </p>
          <div class="hero-actions">
            <router-link to="/cats" class="btn">去看看待领养的猫</router-link>
            <router-link to="/shop" class="btn btn-ghost">逛宠物商城</router-link>
          </div>
          <div class="trust">
            <div class="item">
              <b class="mono">{{ stat.catCount ?? 0 }}</b>
              <span>只猫咪待领养</span>
            </div>
            <div class="item">
              <b class="mono">{{ stat.adoptedCount ?? 0 }}</b>
              <span>只已经回家</span>
            </div>
            <div class="item">
              <b class="mono">{{ stat.userCount ?? 0 }}</b>
              <span>位铲屎官加入</span>
            </div>
          </div>
        </div>

        <div class="hero-visual">
          <div class="photo-stack">
            <div
              v-for="(b, i) in banners"
              :key="b.id"
              class="photo"
              :class="{ on: i === active }"
            >
              <img :src="b.image" :alt="b.title" />
            </div>
            <span class="paw">🐾</span>
          </div>

          <div class="float-card">
            <img :src="banners[active]?.image || '/upload/banner/1.jpg'" alt="轮播" />
            <div class="fc-body">
              <p class="fc-title">{{ banners[active]?.title || '给流浪的它一个家' }}</p>
              <p class="fc-sub">{{ banners[active]?.subtitle || '每一只等待领养的猫，都值得被认真对待' }}</p>
              <div class="fc-dots">
                <i
                  v-for="(b, i) in banners"
                  :key="i"
                  :class="{ on: i === active }"
                  @click="active = i"
                ></i>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- 公告条 -->
    <div class="notice-bar">
      <div class="wrap row gap-16">
        <span class="nb-tag">平台公告</span>
        <div class="nb-list">
          <router-link v-for="n in notices" :key="n.id" :to="'/notices'" class="nb-item">
            {{ n.title }}
          </router-link>
        </div>
        <router-link to="/notices" class="nb-more">全部公告 →</router-link>
      </div>
    </div>

    <!-- 待领养猫咪 -->
    <section class="section wrap">
      <div class="sec-head">
        <div>
          <p class="eyebrow">ADOPTION</p>
          <h2>等待被领养的小家伙</h2>
          <p class="sub">它们都已经完成体检和驱虫，只差一个愿意长期负责的家</p>
        </div>
        <router-link to="/cats" class="sec-more">查看全部猫咪 →</router-link>
      </div>
      <div class="cats-grid">
        <CatCard v-for="c in cats" :key="c.id" :cat="c" />
      </div>
    </section>

    <!-- 服务 -->
    <section class="service-band">
      <div class="wrap">
        <div class="sec-head light">
          <div>
            <p class="eyebrow">SERVICE</p>
            <h2>洗护、寄养、上门喂养</h2>
            <p class="sub">持证美容师一对一，猫咪不关笼，服务过程可以随时看监控</p>
          </div>
          <router-link to="/services" class="sec-more light">预约服务 →</router-link>
        </div>
        <div class="svc-grid">
          <router-link
            v-for="s in services.slice(0, 4)"
            :key="s.id"
            to="/services"
            class="svc-card"
          >
            <img :src="s.cover" :alt="s.name" loading="lazy" />
            <div class="svc-mask"></div>
            <div class="svc-body">
              <h3>{{ s.name }}</h3>
              <p class="clamp-2">{{ s.intro }}</p>
              <div class="svc-foot">
                <span class="price">¥{{ Number(s.price).toFixed(0) }}</span>
                <span class="dur">{{ s.duration }}</span>
              </div>
            </div>
          </router-link>
        </div>
      </div>
    </section>

    <!-- 商城 -->
    <section class="section wrap">
      <div class="sec-head">
        <div>
          <p class="eyebrow">SHOP</p>
          <h2>给猫挑点日常用的</h2>
          <p class="sub">满 99 元包邮，48 小时内发出，收到不满意可以退</p>
        </div>
        <router-link to="/shop" class="sec-more">进入商城 →</router-link>
      </div>
      <div class="product-grid">
        <ProductCard v-for="p in products.slice(0, 8)" :key="p.id" :product="p" />
      </div>
    </section>

    <!-- 社区 -->
    <section class="section wrap community-sec">
      <div class="sec-head">
        <div>
          <p class="eyebrow">COMMUNITY</p>
          <h2>铲屎官们都在聊什么</h2>
          <p class="sub">记录猫咪的日常，也把踩过的坑留给后来的人</p>
        </div>
        <router-link to="/community" class="sec-more">进入社区 →</router-link>
      </div>
      <div class="posts">
        <router-link v-for="p in posts" :key="p.id" :to="`/community/${p.id}`" class="post card">
          <div class="post-img">
            <img :src="p.imageList?.[0] || '/upload/post/1.jpg'" :alt="p.id" loading="lazy" />
          </div>
          <div class="post-body">
            <p class="clamp-3">{{ p.content }}</p>
            <div class="post-meta row between">
              <span class="row gap-8">
                <img class="av" :src="p.avatar || '/upload/avatar/1.jpg'" alt="" />
                {{ p.nickname || '铲屎官' }}
              </span>
              <span class="row gap-12">
                <em>♡ {{ p.likeCount }}</em>
                <em>💬 {{ p.commentCount }}</em>
              </span>
            </div>
          </div>
        </router-link>
      </div>
    </section>

    <!-- 领养流程 -->
    <section class="flow">
      <div class="wrap">
        <div class="flow-head">
          <p class="eyebrow">HOW IT WORKS</p>
          <h2 class="display">领养一只猫，需要走四步</h2>
        </div>
        <div class="steps">
          <div v-for="(s, i) in steps" :key="i" class="step">
            <span class="num mono">0{{ i + 1 }}</span>
            <h4>{{ s.t }}</h4>
            <p>{{ s.d }}</p>
          </div>
        </div>
        <div class="flow-cta">
          <p>我们不收取任何领养费用，只希望你想清楚了再来。</p>
          <router-link to="/cats" class="btn btn-dark">开始挑选</router-link>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import { getHome } from '../api'
import CatCard from '../components/CatCard.vue'
import ProductCard from '../components/ProductCard.vue'

const banners = ref([])
const notices = ref([])
const cats = ref([])
const products = ref([])
const services = ref([])
const posts = ref([])
const stat = ref({})
const active = ref(0)
let timer = null

const steps = [
  { t: '先看一眼', d: '在领养列表里按品种、年龄和城市筛选，觉得合适再点进去看它的故事。' },
  { t: '填一张表', d: '填写真实姓名、联系方式和居住情况，我们会确认家人是否同意养宠。' },
  { t: '等一次回访', d: '志愿者会电话沟通，必要时安排一次见面，看看猫咪和你合不合得来。' },
  { t: '接它回家', d: '审核通过后带上身份证到协会办理手续，之后我们还会定期回访。' }
]

onMounted(async () => {
  try {
    const res = await getHome()
    const d = res.data || {}
    banners.value = d.banners?.length ? d.banners : [{ id: 1, image: '/upload/banner/1.jpg', title: '给流浪的它一个家', subtitle: '每一只等待领养的猫，都值得被认真对待' }]
    notices.value = d.notices || []
    cats.value = d.cats || []
    products.value = d.products || []
    services.value = d.services || []
    posts.value = d.posts || []
    stat.value = d.statistics || {}
    timer = setInterval(() => {
      active.value = (active.value + 1) % banners.value.length
    }, 4600)
  } catch (e) {
    /* 首页数据加载失败时保留空状态 */
  }
})

onUnmounted(() => clearInterval(timer))
</script>

<style scoped>
/* ---------- 首屏 ---------- */
.hero {
  position: relative;
  overflow: hidden;
  padding: 74px 0 84px;
  background: linear-gradient(180deg, #fbf7f1 0%, #f7efe4 100%);
}

.hero-bg {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

.blob {
  position: absolute;
  border-radius: 50%;
  filter: blur(70px);
  opacity: 0.55;
}

.b1 {
  width: 420px;
  height: 420px;
  background: #f6d3bd;
  top: -120px;
  right: 8%;
}

.b2 {
  width: 360px;
  height: 360px;
  background: #dfe9d9;
  bottom: -140px;
  left: -60px;
}

.grid-dots {
  position: absolute;
  right: 44%;
  top: 44px;
  width: 120px;
  height: 120px;
  background-image: radial-gradient(var(--ink-4) 1.2px, transparent 1.2px);
  background-size: 14px 14px;
  opacity: 0.35;
}

.hero-inner {
  position: relative;
  display: grid;
  grid-template-columns: 1.02fr 0.98fr;
  gap: 60px;
  align-items: center;
}

.eyebrow {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 11.5px;
  letter-spacing: 3.2px;
  color: var(--orange);
  margin-bottom: 22px;
}

.eyebrow .line {
  width: 34px;
  height: 1px;
  background: var(--orange);
  display: inline-block;
}

.hero h1 {
  font-size: 62px;
  line-height: 1.24;
  letter-spacing: 2px;
}

.hero h1 .hl {
  position: relative;
  color: var(--orange);
}

.hero h1 .hl::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: 6px;
  height: 12px;
  background: rgba(232, 112, 58, 0.16);
  border-radius: 5px;
  z-index: -1;
}

.lead {
  margin-top: 26px;
  font-size: 15.5px;
  line-height: 2;
  color: var(--ink-2);
  max-width: 470px;
}

.hero-actions {
  display: flex;
  gap: 14px;
  margin-top: 34px;
}

.trust {
  display: flex;
  gap: 44px;
  margin-top: 48px;
  padding-top: 28px;
  border-top: 1px solid rgba(42, 38, 34, 0.1);
}

.trust .item {
  display: flex;
  flex-direction: column;
}

.trust b {
  font-size: 30px;
  color: var(--ink);
  line-height: 1.2;
}

.trust span {
  font-size: 12.5px;
  color: var(--ink-3);
  margin-top: 2px;
}

/* ---------- 首屏图片 ---------- */
.hero-visual {
  position: relative;
  height: 520px;
}

.photo-stack {
  position: absolute;
  inset: 0 0 40px 30px;
  border-radius: 28px;
  overflow: hidden;
  box-shadow: 0 30px 60px rgba(58, 44, 32, 0.18);
}

.photo {
  position: absolute;
  inset: 0;
  opacity: 0;
  transition: opacity 1.1s ease;
}

.photo.on {
  opacity: 1;
}

.photo img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transform: scale(1.04);
}

.paw {
  position: absolute;
  right: 18px;
  top: 18px;
  width: 44px;
  height: 44px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.86);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
}

.float-card {
  position: absolute;
  left: -22px;
  bottom: 0;
  width: 264px;
  background: #fff;
  border-radius: 18px;
  padding: 12px;
  box-shadow: 0 18px 40px rgba(58, 44, 32, 0.16);
  display: flex;
  gap: 12px;
}

.float-card > img {
  width: 62px;
  height: 62px;
  border-radius: 12px;
  object-fit: cover;
  flex: 0 0 62px;
}

.fc-title {
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink);
  line-height: 1.5;
}

.fc-sub {
  font-size: 11.5px;
  color: var(--ink-3);
  line-height: 1.5;
  margin-top: 2px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.fc-dots {
  display: flex;
  gap: 5px;
  margin-top: 6px;
}

.fc-dots i {
  width: 14px;
  height: 3px;
  border-radius: 2px;
  background: var(--line);
  cursor: pointer;
  transition: background 0.2s;
}

.fc-dots i.on {
  background: var(--orange);
  width: 20px;
}

/* ---------- 公告条 ---------- */
.notice-bar {
  background: #fff;
  border-top: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
}

.notice-bar .wrap {
  height: 56px;
}

.nb-tag {
  flex: 0 0 auto;
  font-size: 12px;
  color: var(--orange-d);
  background: var(--orange-l);
  border-radius: 999px;
  padding: 3px 12px;
}

.nb-list {
  flex: 1;
  display: flex;
  gap: 38px;
  overflow: hidden;
}

.nb-item {
  font-size: 13.5px;
  color: var(--ink-2);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 280px;
  transition: color 0.2s;
}

.nb-item:hover {
  color: var(--orange);
}

.nb-more {
  flex: 0 0 auto;
  font-size: 12.5px;
  color: var(--ink-3);
}

/* ---------- 通用区块 ---------- */
.section {
  padding: 78px 0;
}

.cats-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 26px;
}

/* ---------- 服务 ---------- */
.service-band {
  background: var(--ink);
  padding: 76px 0 80px;
  margin: 10px 0;
}

.sec-head.light h2 {
  color: #fff;
}

.sec-head.light .sub {
  color: rgba(255, 255, 255, 0.5);
}

.sec-more.light {
  color: rgba(255, 255, 255, 0.6);
}

.sec-more.light:hover {
  color: var(--orange);
}

.svc-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 22px;
}

.svc-card {
  position: relative;
  border-radius: 18px;
  overflow: hidden;
  height: 330px;
  display: block;
}

.svc-card img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.8s cubic-bezier(0.2, 0.8, 0.3, 1);
}

.svc-card:hover img {
  transform: scale(1.08);
}

.svc-mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(20, 16, 12, 0) 34%, rgba(20, 16, 12, 0.86) 100%);
}

.svc-body {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 22px;
  color: #fff;
}

.svc-body h3 {
  font-size: 17px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.svc-body p {
  font-size: 12.5px;
  color: rgba(255, 255, 255, 0.66);
  margin-top: 6px;
  line-height: 1.7;
}

.svc-foot {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-top: 12px;
}

.svc-foot .price {
  color: #ffb98f;
  font-size: 20px;
}

.svc-foot .dur {
  font-size: 11.5px;
  color: rgba(255, 255, 255, 0.45);
}

/* ---------- 商城 ---------- */
.product-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 24px;
}

/* ---------- 社区 ---------- */
.posts {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 24px;
}

.post {
  display: flex;
  gap: 18px;
  padding: 16px;
  transition: transform 0.35s ease, box-shadow 0.35s ease;
}

.post:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-lg);
}

.post-img {
  width: 168px;
  height: 168px;
  flex: 0 0 168px;
  border-radius: 14px;
  overflow: hidden;
  background: var(--cream-2);
}

.post-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.post-body {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 6px 4px 6px 0;
}

.post-body p {
  font-size: 14px;
  line-height: 1.85;
  color: var(--ink-2);
}

.post-meta {
  font-size: 12.5px;
  color: var(--ink-3);
}

.post-meta .av {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  object-fit: cover;
}

.post-meta em {
  font-style: normal;
  color: var(--ink-4);
}

/* ---------- 流程 ---------- */
.flow {
  background: var(--cream-2);
  padding: 80px 0 88px;
  margin-top: 20px;
}

.flow-head {
  text-align: center;
  margin-bottom: 54px;
}

.flow-head .eyebrow {
  justify-content: center;
}

.flow-head h2 {
  font-size: 34px;
}

.steps {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 30px;
}

.step {
  position: relative;
  padding: 28px 24px 26px;
  background: #fff;
  border-radius: 18px;
  border: 1px solid var(--line);
}

.step .num {
  font-size: 15px;
  color: var(--orange);
  letter-spacing: 1px;
}

.step h4 {
  font-size: 16.5px;
  color: var(--ink);
  margin: 10px 0 8px;
  font-weight: 700;
}

.step p {
  font-size: 13px;
  line-height: 1.85;
  color: var(--ink-3);
}

.flow-cta {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 26px;
  margin-top: 48px;
}

.flow-cta p {
  font-size: 14px;
  color: var(--ink-2);
}

@media (max-width: 1100px) {
  .hero-inner {
    grid-template-columns: 1fr;
  }

  .hero-visual {
    height: 420px;
  }

  .cats-grid,
  .product-grid,
  .svc-grid,
  .steps,
  .posts {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
