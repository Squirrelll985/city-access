<template>
  <div class="page-plain category-page">
    <header class="sub-head">
      <button class="icon-btn" @click="$router.back()"><van-icon name="arrow-left" /></button>
      <div class="head-title">
        <span>KNOWLEDGE CATEGORY</span>
        <h1>{{ categoryName }}</h1>
      </div>
      <button class="icon-btn" @click="$router.push('/search')"><van-icon name="search" /></button>
    </header>

    <div class="list-summary">
      <div>
        <strong>{{ total }}</strong>
        <span>篇已上架文档</span>
      </div>
      <p>点击卡片查看完整正文</p>
    </div>

    <van-list v-model:loading="loading" :finished="finished" finished-text="没有更多文档了" @load="load">
      <div class="doc-list">
        <DocCard v-for="doc in records" :key="doc.id" :doc="doc" mode="list" @open="openDoc" />
      </div>
    </van-list>

    <van-empty v-if="!loading && !records.length" description="该分类暂未发布文档" image="search" />

    <div class="category-note">
      <van-icon name="info-o" />
      <span>文档内容以学校正式发布版本为准，如有疑问请联系实验室安全员。</span>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showFailToast } from 'vant'
import { portalApi } from '../api'
import DocCard from '../components/DocCard.vue'

const route = useRoute()
const router = useRouter()
const records = ref([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const finished = ref(false)
const categoryName = computed(() => route.query.name || '分类文档')

async function load() {
  if (loading.value) return
  loading.value = true
  try {
    const data = await portalApi.categoryDocs(route.params.id, page.value, 10)
    records.value.push(...data.records)
    total.value = data.total
    page.value += 1
    if (records.value.length >= data.total) finished.value = true
  } catch (error) {
    finished.value = true
    showFailToast(error.message || '文档加载失败')
  } finally {
    loading.value = false
  }
}

function openDoc(doc) {
  router.push(`/doc/${doc.id}`)
}

onMounted(() => {
  // van-list 会自动触发首次加载
})
</script>

<style scoped>
.category-page {
  min-height: 100vh;
  padding-bottom: 30px;
  background: #f4f7f4;
}

.sub-head {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 18px 16px 18px;
  color: #eafff7;
  background:
    radial-gradient(circle at 88% 10%, rgba(137, 213, 184, 0.23), transparent 32%),
    linear-gradient(145deg, #123f3c, #0b2d2b);
}

.icon-btn {
  display: grid;
  flex: 0 0 36px;
  width: 36px;
  height: 36px;
  color: #d6f2e7;
  font-size: 17px;
  cursor: pointer;
  background: rgba(255, 255, 255, 0.07);
  border: 1px solid rgba(196, 240, 224, 0.15);
  border-radius: 10px;
  place-items: center;
}

.head-title {
  flex: 1;
}

.head-title span {
  color: #7fc5ac;
  font-family: "Times New Roman", serif;
  font-size: 7px;
  letter-spacing: 1.6px;
}

.head-title h1 {
  margin: 5px 0 0;
  font-size: 20px;
  font-weight: 600;
  letter-spacing: 0.4px;
}

.list-summary {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  padding: 20px 18px 10px;
}

.list-summary strong {
  color: #1f6f5f;
  font-family: "Times New Roman", serif;
  font-size: 26px;
  font-weight: 500;
}

.list-summary span {
  margin-left: 5px;
  color: #798b82;
  font-size: 10px;
}

.list-summary p {
  margin: 0;
  color: #9aa8a1;
  font-size: 9px;
}

.doc-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 4px 16px 16px;
}

.category-note {
  display: flex;
  gap: 6px;
  align-items: flex-start;
  margin: 8px 20px;
  padding: 12px 0 0;
  color: #9ca9a3;
  font-size: 9px;
  line-height: 1.7;
  border-top: 1px solid #e5ece8;
}

.category-note .van-icon {
  margin-top: 1px;
  color: #7e9c8f;
}
</style>
