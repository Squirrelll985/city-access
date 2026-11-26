<template>
  <div class="page-plain search-page">
    <header class="search-head">
      <button class="back" @click="$router.back()"><van-icon name="arrow-left" /></button>
      <div class="search-field">
        <van-icon name="search" />
        <input v-model="keyword" type="search" placeholder="搜索制度、危化品、设备..." enterkeyhint="search"
          @keyup.enter="search" />
        <button v-if="keyword" class="clear" @click="clear"><van-icon name="cross" /></button>
      </div>
      <button class="search-btn" @click="search">搜索</button>
    </header>

    <template v-if="!searched">
      <section class="hot-section">
        <div class="section-head">
          <div>
            <h2>常用搜索</h2>
            <p>试试这些安全场景</p>
          </div>
        </div>
        <div class="hot-tags">
          <button v-for="item in hotWords" :key="item" @click="useHot(item)">{{ item }}</button>
        </div>
      </section>
      <div class="search-tip">
        <van-icon name="bulb-o" />
        <span>可搜索文档标题与摘要，AI 问答会进一步检索文档正文。</span>
      </div>
    </template>

    <template v-else>
      <div class="result-summary">
        <span>“{{ submittedKeyword }}”</span>
        <em>共 {{ total }} 条结果</em>
      </div>
      <div v-if="records.length" class="result-list">
        <DocCard v-for="doc in records" :key="doc.id" :doc="doc" mode="list" @open="openDoc" />
      </div>
      <van-empty v-else-if="!loading" description="没有找到相关文档，换个关键词试试" image="search" />
      <div v-if="records.length < total" class="load-more">
        <van-button size="small" plain :loading="loading" @click="loadMore">加载更多</van-button>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { showFailToast } from 'vant'
import { portalApi } from '../api'
import DocCard from '../components/DocCard.vue'

const router = useRouter()
const keyword = ref('')
const submittedKeyword = ref('')
const records = ref([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const searched = ref(false)

const hotWords = ['乙醚应如何存放', '高压灭菌锅异常处置', '化学品泄漏', '气瓶固定要求', '废液分类', '实验室准入']

async function search() {
  const value = keyword.value.trim()
  if (!value) {
    showFailToast('请输入搜索关键词')
    return
  }
  submittedKeyword.value = value
  records.value = []
  total.value = 0
  page.value = 1
  searched.value = true
  await load(true)
}

async function load(reset = false) {
  loading.value = true
  try {
    const data = await portalApi.search(submittedKeyword.value, page.value, 10)
    if (reset) records.value = data.records
    else records.value.push(...data.records)
    total.value = data.total
    page.value += 1
  } catch (error) {
    showFailToast(error.message || '搜索失败')
  } finally {
    loading.value = false
  }
}

function loadMore() {
  load(false)
}

function useHot(value) {
  keyword.value = value
  search()
}

function clear() {
  keyword.value = ''
  records.value = []
  total.value = 0
  searched.value = false
}

function openDoc(doc) {
  router.push(`/doc/${doc.id}`)
}
</script>

<style scoped>
.search-page {
  min-height: 100vh;
  padding-bottom: 30px;
  background: #f4f7f4;
}

.search-head {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 16px 14px;
  background: #123f3c;
}

.back {
  display: grid;
  flex: 0 0 32px;
  width: 32px;
  height: 32px;
  color: #d6f2e7;
  font-size: 16px;
  cursor: pointer;
  background: transparent;
  border: 0;
  place-items: center;
}

.search-field {
  display: flex;
  align-items: center;
  flex: 1;
  gap: 6px;
  height: 38px;
  padding: 0 10px;
  background: #fff;
  border-radius: 10px;
}

.search-field > .van-icon {
  color: #6c8a7d;
  font-size: 15px;
}

.search-field input {
  flex: 1;
  min-width: 0;
  color: #263a31;
  font-size: 12px;
  background: transparent;
  border: 0;
  outline: none;
}

.clear {
  display: grid;
  width: 20px;
  height: 20px;
  color: #95a49c;
  font-size: 12px;
  cursor: pointer;
  background: #f1f5f3;
  border: 0;
  border-radius: 50%;
  place-items: center;
}

.search-btn {
  padding: 0 3px;
  color: #c5eadd;
  font-size: 11px;
  cursor: pointer;
  background: transparent;
  border: 0;
}

.hot-section {
  padding: 22px 18px 0;
}

.hot-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.hot-tags button {
  padding: 8px 12px;
  color: #5e776c;
  font-size: 10px;
  cursor: pointer;
  background: #fff;
  border: 1px solid #e2ebe6;
  border-radius: 20px;
}

.hot-tags button:active {
  color: #1f6f5f;
  background: #eaf5f0;
}

.search-tip {
  display: flex;
  gap: 7px;
  align-items: flex-start;
  margin: 26px 18px;
  padding: 12px;
  color: #8e9d96;
  font-size: 9px;
  line-height: 1.7;
  background: #edf5f0;
  border-radius: 9px;
}

.search-tip .van-icon {
  margin-top: 1px;
  color: #6d9585;
}

.result-summary {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  padding: 15px 18px 8px;
}

.result-summary span {
  color: #5e7369;
  font-size: 11px;
}

.result-summary em {
  color: #9ba8a2;
  font-size: 9px;
  font-style: normal;
}

.result-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 4px 16px;
}

.load-more {
  padding: 18px;
  text-align: center;
}
</style>
