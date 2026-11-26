<template>
  <div class="home">
    <div class="hero">
      <div class="hero-left">
        <el-carousel height="330px" :interval="4500" indicator-position="none" arrow="never">
          <el-carousel-item v-for="(b, i) in banners" :key="i">
            <div class="slide" :class="'slide-' + i">
              <div class="slide-text">
                <div class="slide-title">{{ b.title }}</div>
                <div class="slide-sub">{{ b.subtitle }}</div>
                <el-button round class="slide-btn" @click="$router.push('/products')">立即选购</el-button>
              </div>
            </div>
          </el-carousel-item>
        </el-carousel>
      </div>
      <div class="hero-right">
        <div class="quick-title">门店服务</div>
        <div class="quick-grid">
          <div class="quick-item" v-for="q in quicks" :key="q.text">
            <el-icon :size="22"><component :is="q.icon" /></el-icon>
            <span>{{ q.text }}</span>
          </div>
        </div>
        <div class="notice-box">
          <div class="notice-head">
            <span>门店公告</span>
            <a @click="$router.push('/notices')">更多</a>
          </div>
          <div class="notice-item" v-for="n in notices.slice(0, 3)" :key="n.id" @click="$router.push('/notices')">
            <el-tag size="small" effect="plain" :type="n.type === 2 ? 'warning' : 'success'">
              {{ n.type === 2 ? '促销' : '公告' }}
            </el-tag>
            <span class="notice-text">{{ n.title }}</span>
          </div>
        </div>
      </div>
    </div>

    <section class="cats">
      <div class="cat" v-for="c in categories" :key="c.id" @click="goCategory(c)">
        <div class="cat-icon" :class="'c' + c.id">
          <el-icon :size="24"><component :is="catIcon(c.name)" /></el-icon>
        </div>
        <div class="cat-name">{{ c.name }}</div>
      </div>
    </section>

    <section class="block">
      <div class="block-head">
        <h3 class="section-title">今日推荐</h3>
        <span class="more" @click="$router.push('/products')">查看全部 <el-icon><ArrowRight /></el-icon></span>
      </div>
      <div class="goods-grid">
        <div class="goods" v-for="p in recommend" :key="p.id" @click="goDetail(p.id)">
          <div class="thumb">
            <img :src="p.image" :alt="p.name" />
            <span v-if="p.stock <= p.warnStock" class="badge-warn">库存紧张</span>
          </div>
          <div class="goods-body">
            <div class="goods-name">{{ p.name }}</div>
            <div class="goods-spec">{{ p.spec }} · {{ p.brand }}</div>
            <div class="goods-foot">
              <span class="price">{{ p.price }}</span>
              <span class="sales">已售 {{ p.sales }}</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section class="block">
      <div class="block-head">
        <h3 class="section-title">按品类选购</h3>
      </div>
      <div class="cat-sections">
        <div class="cat-section" v-for="c in categories" :key="c.id">
          <div class="cat-section-head" @click="goCategory(c)">
            <span>{{ c.name }}</span>
            <el-icon><ArrowRight /></el-icon>
          </div>
          <div class="mini-goods" v-for="p in productsByCat(c.id)" :key="p.id" @click="goDetail(p.id)">
            <img :src="p.image" :alt="p.name" />
            <div class="mini-name">{{ p.name }}</div>
            <div class="price">{{ p.price }}</div>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getHome } from '../../api'

const router = useRouter()
const banners = ref([])
const categories = ref([])
const recommend = ref([])
const notices = ref([])
const allProducts = ref([])

const quicks = [
  { text: '门店自提', icon: 'Shop' },
  { text: '两小时达', icon: 'Van' },
  { text: '退换无忧', icon: 'RefreshLeft' },
  { text: '会员积分', icon: 'Present' }
]

const iconMap = {
  粮油调味: 'Bowl',
  休闲零食: 'IceCream',
  饮料酒水: 'Coffee',
  生鲜果蔬: 'Apple',
  日用百货: 'Brush',
  个护清洁: 'MagicStick',
  乳品烘焙: 'IceTea',
  家用电器: 'Monitor'
}

function catIcon(name) {
  return iconMap[name] || 'Goods'
}

function productsByCat(cid) {
  return allProducts.value.filter((p) => p.categoryId === cid).slice(0, 3)
}

function goCategory(c) {
  router.push({ path: '/products', query: { categoryId: c.id } })
}

function goDetail(id) {
  router.push('/product/' + id)
}

onMounted(async () => {
  const res = await getHome()
  banners.value = res.data.banners || []
  categories.value = res.data.categories || []
  recommend.value = res.data.recommend || []
  notices.value = res.data.notices || []

  // 各分类取少量商品用于分区展示
  const { getProductPage } = await import('../../api')
  const results = await Promise.all(
    categories.value.map((c) => getProductPage({ pageNum: 1, pageSize: 3, categoryId: c.id, sortType: 1 }))
  )
  allProducts.value = results.flatMap((r) => r.data.records || [])
})
</script>

<style scoped>
.hero {
  display: flex;
  gap: 18px;
}

.hero-left {
  flex: 1;
  border-radius: 14px;
  overflow: hidden;
}

.slide {
  height: 100%;
  display: flex;
  align-items: center;
  padding: 0 56px;
}

.slide-0 {
  background: linear-gradient(120deg, #17452c, #2f8f52 60%, #7bc47f);
}

.slide-1 {
  background: linear-gradient(120deg, #7a3e12, #c07a2e 60%, #e8b56a);
}

.slide-2 {
  background: linear-gradient(120deg, #14324f, #2a6f9e 60%, #74b4d6);
}

.slide-title {
  color: #fff;
  font-size: 34px;
  font-weight: 600;
  letter-spacing: 2px;
}

.slide-sub {
  color: rgba(255, 255, 255, 0.82);
  font-size: 15px;
  margin: 14px 0 26px;
}

.slide-btn {
  background: rgba(255, 255, 255, 0.92);
  border: none;
  color: #17452c;
  font-weight: 600;
}

.hero-right {
  width: 330px;
  background: #fff;
  border-radius: 14px;
  padding: 16px 18px;
  display: flex;
  flex-direction: column;
}

.quick-title {
  font-size: 15px;
  font-weight: 600;
  color: #14532d;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
  margin: 14px 0 16px;
}

.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #64748b;
  padding: 10px 0;
  border-radius: 10px;
  background: #f6faf7;
}

.quick-item:hover {
  background: #e9f7ec;
  color: #2f9e44;
}

.notice-box {
  border-top: 1px dashed #e6ecf2;
  padding-top: 12px;
  flex: 1;
}

.notice-head {
  display: flex;
  justify-content: space-between;
  font-size: 14px;
  font-weight: 600;
  color: #334155;
  margin-bottom: 10px;
}

.notice-head a {
  font-size: 12px;
  font-weight: 400;
  color: #94a3b8;
  cursor: pointer;
}

.notice-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px 0;
  cursor: pointer;
  font-size: 13px;
  color: #475569;
}

.notice-text {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.cats {
  margin-top: 18px;
  background: #fff;
  border-radius: 14px;
  padding: 18px 10px;
  display: grid;
  grid-template-columns: repeat(8, 1fr);
}

.cat {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 6px 0;
}

.cat-icon {
  width: 52px;
  height: 52px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #2f9e44;
  background: #eaf7ec;
  transition: 0.2s;
}

.cat:hover .cat-icon {
  background: #2f9e44;
  color: #fff;
  transform: translateY(-3px);
}

.cat-name {
  font-size: 13px;
  color: #475569;
}

.block {
  margin-top: 26px;
}

.block-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.more {
  font-size: 13px;
  color: #94a3b8;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 2px;
}

.goods-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.goods {
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  cursor: pointer;
  transition: 0.2s;
}

.goods:hover {
  transform: translateY(-3px);
  box-shadow: 0 10px 26px rgba(15, 23, 42, 0.1);
}

.thumb {
  position: relative;
  height: 180px;
  background: #f7f9fb;
}

.thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.badge-warn {
  position: absolute;
  left: 10px;
  top: 10px;
  background: rgba(229, 72, 77, 0.92);
  color: #fff;
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 10px;
}

.goods-body {
  padding: 12px 14px 14px;
}

.goods-name {
  font-size: 14px;
  color: #1f2937;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.goods-spec {
  font-size: 12px;
  color: #94a3b8;
  margin: 6px 0 10px;
}

.goods-foot {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}

.price {
  font-size: 18px;
}

.sales {
  font-size: 12px;
  color: #94a3b8;
}

.cat-sections {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.cat-section {
  background: #fff;
  border-radius: 12px;
  padding: 14px;
}

.cat-section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 15px;
  font-weight: 600;
  color: #14532d;
  cursor: pointer;
  margin-bottom: 12px;
}

.mini-goods {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 7px 0;
  cursor: pointer;
}

.mini-goods img {
  width: 44px;
  height: 44px;
  border-radius: 8px;
  object-fit: cover;
  background: #f7f9fb;
}

.mini-name {
  flex: 1;
  font-size: 13px;
  color: #475569;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mini-goods .price {
  font-size: 14px;
}
</style>
