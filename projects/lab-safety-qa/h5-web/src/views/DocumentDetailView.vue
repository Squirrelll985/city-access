<template>
  <div class="page-plain detail-page">
    <div v-if="loading" class="detail-loading">
      <van-skeleton title :row="12" />
    </div>

    <template v-else-if="doc">
      <header class="doc-hero">
        <img :src="doc.coverUrl || '/covers/default.svg'" :alt="doc.title" class="hero-cover" @error="onImageError" />
        <div class="hero-shade"></div>
        <button class="back" @click="$router.back()"><van-icon name="arrow-left" /></button>
        <button class="share" @click="copyLink"><van-icon name="share-o" /></button>
        <div class="hero-copy">
          <span class="cat">{{ doc.categoryName }}</span>
          <h1>{{ doc.title }}</h1>
        </div>
      </header>

      <main class="doc-body">
        <div class="doc-meta">
          <span><van-icon name="eye-o" /> {{ doc.viewCount }} 次浏览</span>
          <span><van-icon name="clock-o" /> {{ formatDate(doc.updatedAt) }} 更新</span>
        </div>

        <div v-if="doc.summary" class="summary-box">
          <div class="summary-label">内容摘要</div>
          <p>{{ doc.summary }}</p>
        </div>

        <article class="content">
          <template v-for="(block, index) in blocks" :key="index">
            <h2 v-if="block.type === 'heading'" class="content-heading">{{ block.text }}</h2>
            <p v-else class="content-paragraph">{{ block.text }}</p>
          </template>
        </article>

        <div class="disclaimer">
          <van-icon name="info-o" />
          <span>本文档来自学校实验室安全知识库。具体操作以正式发布文件、现场安全员指令及化学品 SDS 为准。</span>
        </div>
      </main>

      <div class="action-bar">
        <button class="outline-btn" @click="askAboutDoc">
          <van-icon name="chat-o" />
          <span>向 AI 提问</span>
        </button>
        <button class="primary-btn" @click="$router.push('/chat')">
          <van-icon name="service-o" />
          <span>进入智能问答</span>
        </button>
      </div>
    </template>

    <van-empty v-else description="文档不存在或已下架" image="error">
      <van-button round type="primary" size="small" @click="$router.replace('/home')">返回首页</van-button>
    </van-empty>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showFailToast, showSuccessToast } from 'vant'
import { portalApi } from '../api'

const route = useRoute()
const router = useRouter()
const doc = ref(null)
const loading = ref(true)

const blocks = computed(() => {
  if (!doc.value?.content) return []
  const headingPattern = /^(第[一二三四五六七八九十百]+[章节]|[一二三四五六七八九十]+、|\d+(\.\d+)*\s+)/
  const lines = doc.value.content
    .split(/\r?\n/)
    .map((line) => line.replace(/^#{1,6}\s*/, '').trim())
    .filter((line) => line.length > 0)
  if (lines.length && lines[0] === doc.value.title) {
    lines.shift()
  }
  return lines.map((line) => ({
    type: headingPattern.test(line) && line.length < 60 ? 'heading' : 'paragraph',
    text: line
  }))
})

async function load() {
  loading.value = true
  try {
    doc.value = await portalApi.document(route.params.id)
  } catch (error) {
    showFailToast(error.message || '文档加载失败')
    doc.value = null
  } finally {
    loading.value = false
  }
}

function formatDate(value) {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 10)
}

function onImageError(event) {
  event.target.src = '/covers/default.svg'
}

function askAboutDoc() {
  const prompt = `请根据《${doc.value.title}》说明主要安全要求。`
  router.push({ path: '/chat', query: { prompt } })
}

async function copyLink() {
  try {
    await navigator.clipboard.writeText(window.location.href)
    showSuccessToast('链接已复制')
  } catch (error) {
    showFailToast('复制失败，请手动复制地址栏链接')
  }
}

onMounted(load)
</script>

<style scoped>
.detail-page {
  min-height: 100vh;
  padding-bottom: 90px;
  background: #f5f8f6;
}

.detail-loading {
  padding-top: 20px;
}

.doc-hero {
  position: relative;
  height: 252px;
  overflow: hidden;
  background: #123f3c;
}

.hero-cover {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.hero-shade {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(7, 31, 27, 0.2) 0%, rgba(7, 31, 27, 0.25) 38%, rgba(7, 31, 27, 0.88) 100%);
}

.back,
.share {
  position: absolute;
  top: 16px;
  display: grid;
  width: 34px;
  height: 34px;
  color: #effff8;
  font-size: 16px;
  cursor: pointer;
  background: rgba(10, 41, 35, 0.35);
  border: 1px solid rgba(224, 255, 244, 0.2);
  border-radius: 10px;
  backdrop-filter: blur(8px);
  place-items: center;
}

.back {
  left: 16px;
}

.share {
  right: 16px;
}

.hero-copy {
  position: absolute;
  right: 20px;
  bottom: 22px;
  left: 20px;
  color: #fff;
}

.cat {
  display: inline-block;
  padding: 3px 8px;
  color: #d4f5e8;
  font-size: 9px;
  background: rgba(255, 255, 255, 0.13);
  border: 1px solid rgba(213, 249, 235, 0.2);
  border-radius: 4px;
  backdrop-filter: blur(4px);
}

.hero-copy h1 {
  margin: 9px 0 0;
  font-size: 24px;
  font-weight: 600;
  line-height: 1.4;
  letter-spacing: 0.4px;
}

.doc-body {
  position: relative;
  z-index: 2;
  margin-top: -1px;
  padding: 17px 18px 0;
  background: #f5f8f6;
}

.doc-meta {
  display: flex;
  gap: 16px;
  color: #8d9c95;
  font-size: 9px;
}

.doc-meta span {
  display: flex;
  align-items: center;
  gap: 4px;
}

.summary-box {
  margin-top: 16px;
  padding: 14px;
  background: #eaf5ef;
  border-left: 3px solid #4b967e;
  border-radius: 0 9px 9px 0;
}

.summary-label {
  margin-bottom: 6px;
  color: #2f7a66;
  font-size: 9px;
  font-weight: 600;
  letter-spacing: 0.8px;
}

.summary-box p {
  margin: 0;
  color: #5b7166;
  font-size: 11px;
  line-height: 1.8;
}

.content {
  padding: 22px 0 8px;
}

.content-heading {
  margin: 23px 0 9px;
  padding-left: 10px;
  color: #243a30;
  font-size: 15px;
  font-weight: 650;
  line-height: 1.5;
  border-left: 3px solid #6aa690;
}

.content-heading:first-child {
  margin-top: 0;
}

.content-paragraph {
  margin: 0 0 13px;
  color: #41564b;
  font-size: 13px;
  line-height: 2;
  text-align: justify;
}

.disclaimer {
  display: flex;
  gap: 7px;
  align-items: flex-start;
  margin: 18px 0 8px;
  padding: 12px;
  color: #8e9d96;
  font-size: 9px;
  line-height: 1.7;
  background: #edf3ef;
  border-radius: 8px;
}

.disclaimer .van-icon {
  flex: 0 0 auto;
  margin-top: 1px;
  color: #749486;
}

.action-bar {
  position: fixed;
  bottom: 0;
  left: 50%;
  z-index: 10;
  display: flex;
  gap: 9px;
  width: 100%;
  max-width: 480px;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.96);
  border-top: 1px solid #e5ece8;
  transform: translateX(-50%);
  backdrop-filter: blur(12px);
}

.action-bar button {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  height: 42px;
  font-size: 12px;
  cursor: pointer;
  border-radius: 10px;
}

.outline-btn {
  flex: 0 0 128px;
  color: #276f5e;
  background: #eff8f3;
  border: 1px solid #cfe5da;
}

.primary-btn {
  flex: 1;
  color: #effff8;
  background: linear-gradient(100deg, #1f6f5f, #2e836e);
  border: 0;
}
</style>
