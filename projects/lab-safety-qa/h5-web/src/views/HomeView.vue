<template>
  <div class="page home-page">
    <div class="home-bg"></div>

    <header class="home-head">
      <div class="brand">
        <div class="brand-logo">
          <svg viewBox="0 0 32 32" aria-hidden="true">
            <path d="M12 4h8v3h-2v6l6.2 10.1A3 3 0 0 1 21.6 28H10.4a3 3 0 0 1-2.6-4.9L14 13V7h-2V4z" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round" />
            <path d="M11 21h10" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
          </svg>
        </div>
        <div>
          <div class="brand-title">实验室安全知识库</div>
          <div class="brand-sub">LAB SAFETY · KNOWLEDGE</div>
        </div>
      </div>
      <button class="user-entry" @click="goProfile">
        <van-icon :name="auth.isLoggedIn ? 'manager-o' : 'user-o'" />
        <span>{{ auth.isLoggedIn ? (auth.user?.nickname || '我的') : '登录' }}</span>
      </button>
    </header>

    <section class="hero">
      <div class="hero-orbit orbit-a"></div>
      <div class="hero-orbit orbit-b"></div>
      <div class="hero-copy">
        <div class="eyebrow">SAFETY FIRST · 2026</div>
        <h1>安全规范<br />随手可查</h1>
        <p>制度、危化品、设备 SOP 与应急处置，<br />一个入口找到可追溯的答案。</p>
      </div>
      <div class="hero-flask" aria-hidden="true">
        <svg viewBox="0 0 180 200">
          <path d="M70 18h40v20H98v42l47 76c9 15-2 34-20 34H55c-18 0-29-19-20-34l47-76V38H70z" fill="rgba(236,255,247,.09)" stroke="rgba(188,238,219,.63)" stroke-width="3" />
          <path d="M53 150h74l24 37c4 6-1 13-8 13H37c-7 0-12-7-8-13z" fill="rgba(126,211,180,.28)" />
          <circle cx="78" cy="168" r="4" fill="#bcebd9" opacity=".8" />
          <circle cx="98" cy="182" r="2.5" fill="#bcebd9" opacity=".65" />
          <circle cx="112" cy="162" r="3" fill="#bcebd9" opacity=".7" />
        </svg>
      </div>
      <div class="hero-stats">
        <div><b>{{ home.documentCount }}</b><span>篇规范</span></div>
        <i></i>
        <div><b>{{ home.categories.length }}</b><span>类知识</span></div>
        <i></i>
        <div><b>{{ home.questionCount }}</b><span>次问答</span></div>
      </div>
    </section>

    <div class="search-wrap">
      <div class="search-box" @click="goSearch">
        <van-icon name="search" />
        <span>搜索制度、危化品、设备操作...</span>
        <em>搜索</em>
      </div>
    </div>

    <div v-if="!auth.isLoggedIn" class="guest-banner" @click="goLogin">
      <div class="guest-icon"><van-icon name="shield-o" /></div>
      <div>
        <strong>登录后可查看全文与 AI 问答</strong>
        <span>游客仅可浏览首页文档缩略信息</span>
      </div>
      <van-icon name="arrow" />
    </div>

    <van-skeleton v-if="loading" title :row="7" style="padding: 16px" />
    <template v-else>
      <section class="section quick-section">
        <div class="section-head">
          <div>
            <h2>知识分类</h2>
            <p>按主题快速进入</p>
          </div>
        </div>
        <div class="quick-grid">
          <button v-for="(item, index) in home.categories" :key="item.id" class="quick-item" @click="openCategory(item)">
            <span class="quick-icon" :class="`tone-${index % 5}`">
              <van-icon :name="iconOf(item.icon)" />
            </span>
            <span class="quick-name">{{ item.name }}</span>
            <span class="quick-count">{{ item.docCount }} 篇</span>
          </button>
        </div>
      </section>

      <section v-for="group in home.categories" :key="group.id" class="section doc-section">
        <div class="section-head">
          <div>
            <h2>{{ group.name }}</h2>
            <p>{{ group.docs.length ? '最近更新的规范文档' : '暂无已上架文档' }}</p>
          </div>
          <button class="section-more" @click="openCategory(group)">
            全部 {{ group.docCount }} 篇<van-icon name="arrow" />
          </button>
        </div>
        <div v-if="group.docs.length" class="card-scroll">
          <DocCard v-for="doc in group.docs" :key="doc.id" :doc="doc" class="scroll-card" @open="openDoc" />
        </div>
        <div v-else class="empty-card">
          <van-icon name="notes-o" />
          <span>该分类暂未发布文档</span>
        </div>
      </section>

      <section class="ai-banner" @click="openChat">
        <div class="ai-orb"><van-icon name="chat-o" /></div>
        <div class="ai-copy">
          <span>AI SAFETY ASSISTANT</span>
          <h3>有安全规范问题？</h3>
          <p>基于本地知识库回答，并给出引用来源。</p>
        </div>
        <div class="ai-go"><van-icon name="arrow" /></div>
      </section>

      <footer class="home-foot">
        <div>实验室与设备管理处 · 安全知识服务</div>
        <div>知识库内容以学校正式发布文件为准</div>
      </footer>
    </template>

    <TabBar />
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showFailToast } from 'vant'
import { portalApi } from '../api'
import { useAuthStore } from '../stores/auth'
import DocCard from '../components/DocCard.vue'
import TabBar from '../components/TabBar.vue'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const loading = ref(true)
const home = reactive({
  categories: [],
  documentCount: 0,
  questionCount: 0
})

const iconMap = {
  shield: 'shield-o',
  flask: 'filter-o',
  microscope: 'desktop-o',
  alert: 'warning-o',
  book: 'bookmark-o',
  folder: 'folder-o'
}

function iconOf(icon) {
  return iconMap[icon] || 'notes-o'
}

async function load() {
  loading.value = true
  try {
    const data = await portalApi.home()
    Object.assign(home, data)
  } catch (error) {
    showFailToast(error.message || '首页加载失败')
  } finally {
    loading.value = false
  }
}

function goLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

function goProfile() {
  if (!auth.isLoggedIn) return goLogin()
  router.push('/profile')
}

function requireLogin() {
  if (auth.isLoggedIn) return true
  goLogin()
  return false
}

function goSearch() {
  if (!requireLogin()) return
  router.push('/search')
}

function openCategory(category) {
  if (!requireLogin()) return
  router.push({ path: `/category/${category.id}`, query: { name: category.name } })
}

function openDoc(doc) {
  if (!requireLogin()) return
  router.push(`/doc/${doc.id}`)
}

function openChat() {
  if (!requireLogin()) return
  router.push('/chat')
}

onMounted(load)
</script>

<style scoped>
.home-page {
  position: relative;
  background: #f4f7f4;
}

.home-bg {
  position: absolute;
  top: 0;
  right: 0;
  left: 0;
  z-index: 0;
  height: 360px;
  background:
    radial-gradient(circle at 86% 16%, rgba(133, 211, 181, 0.26), transparent 31%),
    radial-gradient(circle at 10% 60%, rgba(86, 156, 136, 0.2), transparent 28%),
    linear-gradient(150deg, #123f3c 0%, #0c302e 62%, #092725 100%);
}

.home-head {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 18px 0;
  color: #eafff7;
}

.brand {
  display: flex;
  align-items: center;
  gap: 9px;
}

.brand-logo {
  display: grid;
  width: 36px;
  height: 36px;
  color: #a8e3cd;
  border: 1px solid rgba(168, 227, 205, 0.34);
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.06);
  place-items: center;
}

.brand-logo svg {
  width: 23px;
  height: 23px;
}

.brand-title {
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0.4px;
}

.brand-sub {
  margin-top: 3px;
  color: #8cbcab;
  font-family: "Times New Roman", serif;
  font-size: 8px;
  letter-spacing: 1.1px;
}

.user-entry {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 7px 10px;
  color: #d9f4e9;
  font-size: 11px;
  cursor: pointer;
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(183, 233, 215, 0.17);
  border-radius: 20px;
}

.hero {
  position: relative;
  z-index: 1;
  height: 268px;
  padding: 26px 20px 0;
  color: #f0fff9;
}

.hero-copy {
  position: relative;
  z-index: 2;
}

.eyebrow {
  margin-bottom: 11px;
  color: #8bd2b8;
  font-family: "Times New Roman", serif;
  font-size: 8px;
  letter-spacing: 1.8px;
}

.hero h1 {
  margin: 0;
  font-size: 35px;
  font-weight: 600;
  line-height: 1.25;
  letter-spacing: 1.5px;
}

.hero p {
  margin: 13px 0 0;
  color: #a8cbbf;
  font-size: 11px;
  line-height: 1.8;
}

.hero-flask {
  position: absolute;
  right: 8px;
  bottom: 24px;
  width: 146px;
  opacity: 0.9;
}

.hero-flask svg {
  width: 100%;
}

.hero-orbit {
  position: absolute;
  border: 1px solid rgba(156, 225, 203, 0.13);
  border-radius: 50%;
}

.orbit-a {
  top: 20px;
  right: -46px;
  width: 250px;
  height: 250px;
}

.orbit-b {
  top: 62px;
  right: -8px;
  width: 166px;
  height: 166px;
  border-style: dashed;
}

.hero-stats {
  position: absolute;
  right: 20px;
  bottom: 20px;
  left: 20px;
  z-index: 2;
  display: flex;
  align-items: center;
  padding: 11px 4px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(197, 243, 226, 0.11);
  border-radius: 10px;
  backdrop-filter: blur(8px);
}

.hero-stats div {
  display: flex;
  flex: 1;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}

.hero-stats b {
  font-family: "Times New Roman", serif;
  font-size: 18px;
  font-weight: 500;
}

.hero-stats span {
  color: #8fb9aa;
  font-size: 8px;
}

.hero-stats i {
  width: 1px;
  height: 21px;
  background: rgba(203, 244, 228, 0.14);
}

.search-wrap {
  position: relative;
  z-index: 3;
  padding: 0 18px;
  margin-top: -2px;
}

.search-box {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 46px;
  padding: 0 7px 0 14px;
  color: #9aa9a1;
  font-size: 12px;
  cursor: pointer;
  background: #fff;
  border-radius: 13px;
  box-shadow: 0 9px 26px rgba(15, 48, 38, 0.13);
}

.search-box > span {
  flex: 1;
}

.search-box > .van-icon {
  color: #5d8576;
  font-size: 16px;
}

.search-box em {
  padding: 8px 14px;
  color: #f0fff8;
  font-size: 11px;
  font-style: normal;
  background: #1f6f5f;
  border-radius: 8px;
}

.guest-banner {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 14px 18px 0;
  padding: 12px;
  background: #edf7f1;
  border: 1px solid #dbece3;
  border-radius: 11px;
}

.guest-icon {
  display: grid;
  flex: 0 0 31px;
  width: 31px;
  height: 31px;
  color: #2f7b66;
  background: #dff1e8;
  border-radius: 8px;
  place-items: center;
}

.guest-banner div:nth-child(2) {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 3px;
}

.guest-banner strong {
  font-size: 11px;
  font-weight: 600;
}

.guest-banner span {
  color: #83958c;
  font-size: 9px;
}

.guest-banner > .van-icon {
  color: #7d9b8e;
}

.quick-section {
  margin-top: 16px;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 5px;
  padding: 14px 6px;
  background: #fff;
  border: 1px solid #e7eee9;
  border-radius: 14px;
}

.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 0;
  cursor: pointer;
  background: transparent;
  border: 0;
}

.quick-icon {
  display: grid;
  width: 42px;
  height: 42px;
  margin-bottom: 6px;
  font-size: 20px;
  border-radius: 12px;
  place-items: center;
}

.tone-0 {
  color: #2b7a63;
  background: #e7f3ec;
}

.tone-1 {
  color: #2b6c83;
  background: #e9f2f6;
}

.tone-2 {
  color: #776536;
  background: #f6f0e1;
}

.tone-3 {
  color: #a05843;
  background: #f8eae3;
}

.tone-4 {
  color: #527347;
  background: #edf3e4;
}

.quick-name {
  overflow: hidden;
  max-width: 100%;
  font-size: 10px;
  line-height: 1.3;
  text-align: center;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.quick-count {
  margin-top: 3px;
  color: #a3afa9;
  font-size: 8px;
}

.doc-section {
  margin-top: 4px;
}

.card-scroll {
  display: flex;
  gap: 11px;
  padding: 1px 16px 4px;
  margin: 0 -16px;
  overflow-x: auto;
  scrollbar-width: none;
}

.card-scroll::-webkit-scrollbar {
  display: none;
}

.scroll-card {
  flex: 0 0 214px;
}

.empty-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 25px;
  color: #9ba8a1;
  font-size: 10px;
  background: #fff;
  border: 1px dashed #dce7e1;
  border-radius: 12px;
}

.empty-card .van-icon {
  font-size: 20px;
}

.ai-banner {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 22px 16px 0;
  padding: 16px 14px;
  color: #eafff7;
  cursor: pointer;
  background:
    radial-gradient(circle at 85% 18%, rgba(128, 210, 179, 0.25), transparent 35%),
    linear-gradient(120deg, #15443e, #0d302e);
  border-radius: 14px;
  box-shadow: 0 10px 24px rgba(15, 48, 40, 0.15);
}

.ai-orb {
  display: grid;
  flex: 0 0 42px;
  width: 42px;
  height: 42px;
  color: #b5ebd7;
  font-size: 20px;
  border: 1px solid rgba(181, 235, 215, 0.25);
  border-radius: 13px;
  background: rgba(255, 255, 255, 0.06);
  place-items: center;
}

.ai-copy {
  flex: 1;
}

.ai-copy span {
  color: #7bbba4;
  font-family: "Times New Roman", serif;
  font-size: 7px;
  letter-spacing: 1.3px;
}

.ai-copy h3 {
  margin: 4px 0 3px;
  font-size: 14px;
  font-weight: 600;
}

.ai-copy p {
  margin: 0;
  color: #9ec4b5;
  font-size: 9px;
}

.ai-go {
  display: grid;
  width: 26px;
  height: 26px;
  color: #0d302e;
  background: #a9e0cb;
  border-radius: 50%;
  place-items: center;
}

.home-foot {
  padding: 30px 20px 10px;
  color: #9caaa3;
  font-size: 8px;
  line-height: 1.8;
  text-align: center;
}
</style>
