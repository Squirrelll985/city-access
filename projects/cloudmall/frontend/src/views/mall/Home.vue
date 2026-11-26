<template>
  <div class="page">
    <el-carousel v-if="banners.length" height="280px" class="banner" :interval="4500" arrow="hover">
      <el-carousel-item v-for="item in banners" :key="item.id">
        <img :src="item.image" class="banner-img" alt="" @click="openBanner(item)" />
      </el-carousel-item>
    </el-carousel>

    <div class="section-title">全部分类</div>
    <div class="category-row">
      <el-tag :effect="!categoryId ? 'dark' : 'plain'" size="large" round class="category-tag"
              @click="selectCategory(null)">全部商品</el-tag>
      <el-tag v-for="c in categories" :key="c.id" :effect="categoryId === c.id ? 'dark' : 'plain'"
              size="large" round class="category-tag" @click="selectCategory(c.id)">{{ c.name }}</el-tag>
    </div>

    <div class="toolbar">
      <div class="toolbar-left">
        <span class="text-muted">共 {{ total }} 件商品</span>
        <el-radio-group v-model="sort" size="small" @change="reload">
          <el-radio-button value="">综合</el-radio-button>
          <el-radio-button value="sales">销量</el-radio-button>
          <el-radio-button value="priceAsc">价格从低到高</el-radio-button>
          <el-radio-button value="priceDesc">价格从高到低</el-radio-button>
        </el-radio-group>
      </div>
      <el-input v-model="keywordInput" class="toolbar-search" placeholder="搜索商品名称" clearable
                @keyup.enter="search" @clear="search">
        <template #append>
          <el-button @click="search"><el-icon><Search /></el-icon></el-button>
        </template>
      </el-input>
    </div>

    <div v-loading="loading" class="grid">
      <div v-for="p in products" :key="p.id" class="product-card" @click="$router.push(`/product/${p.id}`)">
        <img :src="p.mainImage" class="product-cover" :alt="p.name" />
        <div class="product-body">
          <div class="product-name">{{ p.name }}</div>
          <div class="product-meta">
            <div class="price"><span class="price-symbol">¥</span>{{ money(p.price) }}</div>
            <span class="text-muted">已售 {{ p.sales }}</span>
          </div>
          <el-button class="add-btn" type="danger" plain size="small" @click.stop="addToCart(p)">加入购物车</el-button>
        </div>
      </div>
    </div>

    <el-empty v-if="!loading && products.length === 0" description="没有找到相关商品，换个关键词试试" />

    <div class="pager">
      <el-pagination v-model:current-page="pageNum" v-model:page-size="pageSize" background
                     layout="prev, pager, next, total" :total="total" @current-change="load" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { bannerApi, cartApi, categoryApi, productApi } from '../../api'
import { useUserStore } from '../../stores/user'
import { useCartStore } from '../../stores/cart'
import { money } from '../../utils/constants'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const cartStore = useCartStore()

const banners = ref([])
const categories = ref([])
const products = ref([])
const loading = ref(false)
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(12)
const sort = ref('')
const keywordInput = ref('')
const keyword = ref('')
const categoryId = ref(null)

async function load() {
  loading.value = true
  try {
    const data = await productApi.page({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      sort: sort.value || undefined,
      keyword: keyword.value || undefined,
      categoryId: categoryId.value || undefined
    })
    products.value = data.list
    total.value = data.total
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

function reload() {
  pageNum.value = 1
  load()
}

function search() {
  keyword.value = keywordInput.value.trim()
  reload()
}

function selectCategory(id) {
  categoryId.value = id
  reload()
}

function openBanner(item) {
  if (item.link) router.push(item.link)
}

async function addToCart(product) {
  if (!userStore.token) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  try {
    await cartApi.add({ productId: product.id, quantity: 1 })
    cartStore.refresh()
    ElMessage.success('已加入购物车')
  } catch (e) {
    ElMessage.error(e.message)
  }
}

watch(
  () => route.query,
  (query) => {
    categoryId.value = query.categoryId ? Number(query.categoryId) : null
    keyword.value = query.keyword || ''
    keywordInput.value = keyword.value
    pageNum.value = 1
    load()
  }
)

onMounted(async () => {
  try {
    const [bannerList, categoryList] = await Promise.all([bannerApi.list(), categoryApi.tree()])
    banners.value = bannerList
    categories.value = categoryList
  } catch (e) {
    ElMessage.error(e.message)
  }
  load()
})
</script>

<style scoped>
.banner {
  border-radius: 14px;
  overflow: hidden;
  box-shadow: 0 10px 30px rgba(31, 45, 61, 0.1);
}

.banner-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  cursor: pointer;
  display: block;
}

.category-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 16px;
}

.category-tag {
  cursor: pointer;
  padding: 0 18px;
  height: 34px;
  line-height: 32px;
  font-size: 14px;
}

.toolbar {
  background: #fff;
  border-radius: 12px;
  padding: 12px 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 18px;
}

.toolbar-search {
  width: 280px;
}

.grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  min-height: 200px;
}

@media (max-width: 1100px) {
  .grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 820px) {
  .grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .toolbar {
    flex-direction: column;
    align-items: stretch;
  }
  .toolbar-search {
    width: 100%;
  }
}

.add-btn {
  width: 100%;
  margin-top: 10px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 26px;
}
</style>
