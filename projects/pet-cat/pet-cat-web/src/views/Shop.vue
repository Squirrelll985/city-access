<template>
  <div class="shop">
    <section class="hero-band">
      <div class="wrap">
        <div class="crumb">
          <router-link to="/">首页</router-link>
          <i>/</i>
          <span>宠物商城</span>
        </div>
        <div class="hero-main">
          <div class="hero-text">
            <p class="kicker">SHOP · 猫咪日常</p>
            <h1 class="display">给猫挑点用得上的</h1>
            <p class="hero-desc">
              主粮、猫砂、玩具和出行用品，都是我们自己家里在用的牌子。
              满 99 元包邮，48 小时内发出。
            </p>
          </div>
          <div class="hero-search">
            <input
              v-model="keywordInput"
              class="hero-input"
              placeholder="搜猫粮、猫砂、猫窝"
              @keyup.enter="applyKeyword"
            />
            <button class="hero-search-btn" @click="applyKeyword">搜索</button>
          </div>
        </div>
      </div>
    </section>

    <div class="wrap shop-body">
      <aside class="side card">
        <p class="side-title">商品分类</p>
        <ul class="cat-list">
          <li>
            <button :class="{ on: !categoryId }" @click="selectCategory('')">
              <span>全部商品</span>
              <em>ALL</em>
            </button>
          </li>
          <li v-for="c in categories" :key="c.id">
            <button :class="{ on: String(categoryId) === String(c.id) }" @click="selectCategory(c.id)">
              <span>{{ c.name }}</span>
              <em>{{ String(c.id).padStart(2, '0') }}</em>
            </button>
          </li>
        </ul>
        <div class="side-tip">
          <p class="tip-title">不确定买什么？</p>
          <p class="tip-text">先看看社区里其他人回购最多的几样，再决定也不迟。</p>
          <router-link to="/community" class="tip-link">去社区看看 →</router-link>
        </div>
      </aside>

      <div class="main">
        <div class="sort-bar card">
          <div class="sorts">
            <button
              v-for="s in sorts"
              :key="s.value"
              class="sort"
              :class="{ on: sort === s.value }"
              @click="selectSort(s.value)"
            >
              {{ s.label }}
            </button>
          </div>
          <p class="sort-info">
            共 <b class="mono">{{ total }}</b> 件商品
            <em v-if="keyword">· 关键词 “{{ keyword }}”</em>
          </p>
        </div>

        <div v-loading="loading" class="product-grid">
          <ProductCard v-for="p in list" :key="p.id" :product="p" />
        </div>

        <div v-if="!loading && !list.length" class="empty">
          <div class="icon">🐈</div>
          <p class="empty-title">这个分类下暂时没有商品</p>
          <p class="empty-sub">换一个分类，或者到全部商品里翻一翻</p>
          <button class="btn btn-sm btn-ghost" @click="resetAll">看全部商品</button>
        </div>

        <div v-if="total > size" class="pager">
          <el-pagination
            background
            layout="prev, pager, next"
            :total="total"
            :page-size="size"
            :current-page="page"
            @current-change="onPage"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getCategories, getProducts } from '../api'
import ProductCard from '../components/ProductCard.vue'

const route = useRoute()
const router = useRouter()

const categories = ref([])
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 12
const loading = ref(false)
const keyword = ref('')
const keywordInput = ref('')
const categoryId = ref('')
const sort = ref('')

const sorts = [
  { label: '综合', value: '' },
  { label: '销量', value: 'sales' },
  { label: '价格从低到高', value: 'price_asc' },
  { label: '价格从高到低', value: 'price_desc' },
  { label: '最新上架', value: 'new' }
]

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size }
    if (categoryId.value) params.categoryId = categoryId.value
    if (keyword.value) params.keyword = keyword.value
    if (sort.value) params.sort = sort.value
    const res = await getProducts(params)
    const d = res.data || {}
    list.value = d.records || []
    total.value = d.total || 0
  } catch (e) {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function syncFromRoute() {
  keyword.value = String(route.query.keyword || '')
  keywordInput.value = keyword.value
  categoryId.value = route.query.categoryId ? String(route.query.categoryId) : ''
  const s = String(route.query.sort || '')
  sort.value = sorts.some((x) => x.value === s) ? s : ''
}

function pushQuery(patch) {
  const q = { ...route.query, ...patch }
  Object.keys(q).forEach((k) => {
    if (q[k] === '' || q[k] === null || q[k] === undefined) delete q[k]
  })
  page.value = 1
  router.replace({ path: '/shop', query: q })
}

function applyKeyword() {
  pushQuery({ keyword: keywordInput.value.trim() })
}

function selectCategory(id) {
  pushQuery({ categoryId: id ? String(id) : '' })
}

function selectSort(value) {
  pushQuery({ sort: value })
}

function resetAll() {
  router.replace({ path: '/shop' })
  page.value = 1
}

function onPage(p) {
  page.value = p
  load()
  window.scrollTo({ top: 260, behavior: 'smooth' })
}

watch(
  () => route.query,
  () => {
    syncFromRoute()
    page.value = 1
    load()
  }
)

onMounted(async () => {
  syncFromRoute()
  load()
  try {
    const res = await getCategories()
    categories.value = res.data || []
  } catch (e) {
    categories.value = []
  }
})
</script>

<style scoped>
.hero-band {
  position: relative;
  padding: 30px 0 40px;
  background: linear-gradient(150deg, #fdf8f2 0%, #f7eee3 100%);
  border-bottom: 1px solid var(--line);
  overflow: hidden;
}

.hero-band::before {
  content: '';
  position: absolute;
  left: -90px;
  top: -180px;
  width: 420px;
  height: 420px;
  border-radius: 50%;
  background: #dfe9d9;
  filter: blur(90px);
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
  gap: 36px;
  margin-top: 22px;
}

.kicker {
  font-size: 11.5px;
  letter-spacing: 3.2px;
  color: var(--orange);
}

.hero-main h1 {
  font-size: 42px;
  letter-spacing: 2px;
  margin-top: 10px;
}

.hero-desc {
  margin-top: 12px;
  max-width: 540px;
  font-size: 14.5px;
  line-height: 1.9;
  color: var(--ink-2);
}

.hero-search {
  display: flex;
  align-items: center;
  height: 46px;
  border-radius: 999px;
  background: #fff;
  border: 1px solid var(--line);
  padding: 4px 4px 4px 18px;
  width: 330px;
  flex: 0 0 330px;
  box-shadow: var(--shadow);
}

.hero-input {
  flex: 1;
  min-width: 0;
  border: 0;
  outline: none;
  background: transparent;
  font-family: inherit;
  font-size: 14px;
  color: var(--ink);
}

.hero-search-btn {
  height: 38px;
  padding: 0 20px;
  border: 0;
  border-radius: 999px;
  background: var(--orange);
  color: #fff;
  font-size: 13.5px;
  font-weight: 700;
  transition: background 0.2s;
}

.hero-search-btn:hover {
  background: var(--orange-d);
}

.shop-body {
  display: grid;
  grid-template-columns: 218px 1fr;
  gap: 28px;
  padding: 32px 0 78px;
  align-items: start;
}

.side {
  padding: 22px 18px 20px;
  position: sticky;
  top: 130px;
}

.side-title {
  font-size: 12px;
  letter-spacing: 2px;
  color: var(--ink-3);
  padding: 0 8px 12px;
  border-bottom: 1px solid var(--line);
}

.cat-list {
  margin-top: 8px;
}

.cat-list button {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 42px;
  padding: 0 12px;
  margin-top: 3px;
  border: 0;
  border-radius: 11px;
  background: transparent;
  font-size: 14px;
  color: var(--ink-2);
  text-align: left;
  transition: all 0.2s;
}

.cat-list button em {
  font-style: normal;
  font-size: 10.5px;
  letter-spacing: 1px;
  color: var(--ink-4);
}

.cat-list button:hover {
  background: var(--cream);
  color: var(--ink);
}

.cat-list button.on {
  background: var(--orange-l);
  color: var(--orange-d);
  font-weight: 700;
}

.cat-list button.on em {
  color: var(--orange);
}

.side-tip {
  margin-top: 20px;
  padding: 16px;
  border-radius: 14px;
  background: var(--cream);
}

.tip-title {
  font-size: 13px;
  font-weight: 700;
  color: var(--ink);
}

.tip-text {
  font-size: 12px;
  color: var(--ink-3);
  line-height: 1.75;
  margin-top: 5px;
}

.tip-link {
  display: inline-block;
  margin-top: 9px;
  font-size: 12px;
  color: var(--orange);
}

.main {
  min-width: 0;
}

.sort-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 16px;
  margin-bottom: 22px;
}

.sorts {
  display: flex;
  gap: 4px;
}

.sort {
  height: 36px;
  padding: 0 16px;
  border: 0;
  border-radius: 999px;
  background: transparent;
  font-size: 13.5px;
  color: var(--ink-2);
  transition: all 0.2s;
}

.sort:hover {
  color: var(--orange);
}

.sort.on {
  background: var(--ink);
  color: #fff;
  font-weight: 700;
}

.sort-info {
  font-size: 12.5px;
  color: var(--ink-3);
}

.sort-info b {
  color: var(--ink);
  font-size: 14px;
}

.sort-info em {
  font-style: normal;
}

.product-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 22px;
  min-height: 120px;
}

.empty-title {
  font-size: 16px;
  color: var(--ink);
  font-weight: 700;
}

.empty-sub {
  font-size: 13px;
  margin: 6px 0 18px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 40px;
}

@media (max-width: 1100px) {
  .shop-body {
    grid-template-columns: 1fr;
  }

  .side {
    position: static;
  }

  .cat-list {
    display: flex;
    flex-wrap: wrap;
    gap: 4px;
  }

  .cat-list li {
    flex: 0 0 auto;
  }

  .cat-list button {
    width: auto;
  }

  .product-grid {
    grid-template-columns: repeat(3, 1fr);
  }

  .hero-search {
    display: none;
  }
}
</style>
