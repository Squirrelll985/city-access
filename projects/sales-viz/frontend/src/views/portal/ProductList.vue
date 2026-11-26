<template>
  <div class="list-page">
    <div class="filter">
      <div class="filter-row">
        <span class="label">分类</span>
        <div class="chips">
          <span class="chip" :class="{ on: !query.categoryId }" @click="pickCategory(null)">全部</span>
          <span
            v-for="c in categories"
            :key="c.id"
            class="chip"
            :class="{ on: query.categoryId === c.id }"
            @click="pickCategory(c.id)"
          >
            {{ c.name }}
          </span>
        </div>
      </div>
      <div class="filter-row">
        <span class="label">排序</span>
        <div class="chips">
          <span class="chip" :class="{ on: query.sortType === 0 }" @click="pickSort(0)">综合</span>
          <span class="chip" :class="{ on: query.sortType === 1 }" @click="pickSort(1)">销量优先</span>
          <span class="chip" :class="{ on: query.sortType === 2 }" @click="pickSort(2)">价格从低到高</span>
          <span class="chip" :class="{ on: query.sortType === 3 }" @click="pickSort(3)">价格从高到低</span>
        </div>
      </div>
      <div class="result-bar">
        <span v-if="query.keyword">“{{ query.keyword }}” 的搜索结果</span>
        <span v-else>全部商品</span>
        <span class="count">共 {{ total }} 件</span>
      </div>
    </div>

    <div v-loading="loading" class="goods-grid">
      <div class="goods" v-for="p in list" :key="p.id" @click="$router.push('/product/' + p.id)">
        <div class="thumb">
          <img :src="p.image" :alt="p.name" />
          <span v-if="p.stock <= p.warnStock" class="badge-warn">仅剩 {{ p.stock }}</span>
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

    <el-empty v-if="!loading && list.length === 0" description="没有找到相关商品" />

    <div class="pager">
      <el-pagination
        v-model:current-page="query.pageNum"
        :page-size="query.pageSize"
        :total="total"
        layout="prev, pager, next, total"
        background
        @current-change="load"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { getProductPage, getCategories } from '../../api'

const route = useRoute()
const loading = ref(false)
const list = ref([])
const total = ref(0)
const categories = ref([])

const query = reactive({
  pageNum: 1,
  pageSize: 12,
  keyword: route.query.keyword || '',
  categoryId: route.query.categoryId ? Number(route.query.categoryId) : null,
  sortType: 0
})

async function load() {
  loading.value = true
  try {
    const res = await getProductPage(query)
    list.value = res.data.records
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

function pickCategory(id) {
  query.categoryId = id
  query.pageNum = 1
  load()
}

function pickSort(type) {
  query.sortType = type
  query.pageNum = 1
  load()
}

watch(
  () => route.query,
  (q) => {
    query.keyword = q.keyword || ''
    query.categoryId = q.categoryId ? Number(q.categoryId) : null
    query.pageNum = 1
    load()
  }
)

onMounted(async () => {
  const res = await getCategories()
  categories.value = res.data || []
  load()
})
</script>

<style scoped>
.filter {
  background: #fff;
  border-radius: 12px;
  padding: 12px 18px 4px;
  margin-bottom: 18px;
}

.filter-row {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 10px 0;
  border-bottom: 1px dashed #eef2f6;
}

.label {
  font-size: 13px;
  color: #94a3b8;
  line-height: 30px;
  width: 40px;
  flex-shrink: 0;
}

.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.chip {
  padding: 5px 14px;
  border-radius: 16px;
  font-size: 13px;
  color: #475569;
  cursor: pointer;
  background: #f6f8fa;
}

.chip:hover {
  color: #2f9e44;
}

.chip.on {
  background: #2f9e44;
  color: #fff;
}

.result-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 0;
  font-size: 14px;
  color: #334155;
}

.result-bar .count {
  font-size: 12px;
  color: #94a3b8;
}

.goods-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  min-height: 200px;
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
  height: 190px;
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

.pager {
  display: flex;
  justify-content: center;
  margin: 26px 0 10px;
}
</style>
