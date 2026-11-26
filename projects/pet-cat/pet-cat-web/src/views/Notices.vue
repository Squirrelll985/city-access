<template>
  <div class="notices">
    <section class="hero-band">
      <div class="wrap">
        <div class="crumb">
          <router-link to="/">首页</router-link>
          <i>/</i>
          <span>平台公告</span>
        </div>
        <div class="hero-main">
          <div>
            <p class="kicker">NOTICE · 平台公告</p>
            <h1 class="display">平台公告</h1>
            <p class="hero-desc">领养流程、服务价格和商城活动有变化时，会先在这里说明。</p>
          </div>
          <div class="hero-side">
            <div class="side-item">
              <b class="mono">{{ list.length }}</b>
              <span>条公告</span>
            </div>
            <span class="side-note">最近更新 {{ lastDate }}</span>
          </div>
        </div>
      </div>
    </section>

    <div v-loading="loading" class="wrap page-body">
      <div v-if="list.length" class="layout">
        <aside class="list card">
          <div class="list-head">
            <h2>公告列表</h2>
            <span>共 {{ list.length }} 条</span>
          </div>
          <ul>
            <li v-for="(n, i) in list" :key="n.id">
              <button class="list-item" :class="{ on: activeId === n.id }" @click="select(n)">
                <span class="idx mono">{{ String(i + 1).padStart(2, '0') }}</span>
                <span class="li-main">
                  <span class="li-title clamp-2">{{ n.title }}</span>
                  <span class="li-time">{{ fmt(n.createTime).slice(0, 10) }}</span>
                </span>
              </button>
            </li>
          </ul>
          <div class="list-foot">
            公告内容如有调整，以最新一条为准。
          </div>
        </aside>

        <article v-loading="detailLoading" class="detail card">
          <template v-if="detail">
            <div class="d-head">
              <p class="kicker">MIAOQU NOTICE</p>
              <h2 class="display">{{ detail.title }}</h2>
              <p class="d-meta">
                <span>发布时间 {{ fmt(detail.createTime) }}</span>
                <i></i>
                <span>喵趣运营团队</span>
              </p>
            </div>
            <hr class="divider" />
            <p class="d-content">{{ detail.content }}</p>
            <div class="d-note">
              <span class="dot"></span>
              对公告内容有疑问，可以拨打 022-5863 2100 咨询，服务时间 09:00 - 21:00。
            </div>
            <div class="d-foot">
              <router-link to="/cats" class="btn btn-sm">去看看待领养的猫</router-link>
              <router-link to="/shop" class="btn btn-sm btn-ghost">进入商城</router-link>
            </div>
          </template>
          <div v-else class="empty">
            <div class="icon">📄</div>
            <p>选择左侧的一条公告查看内容</p>
          </div>
        </article>
      </div>

      <div v-else-if="!loading" class="empty">
        <div class="icon">📄</div>
        <p class="empty-title">暂时还没有公告</p>
        <p class="empty-sub">有新的调整时我们会第一时间发布在这里</p>
        <router-link to="/" class="btn btn-sm">回到首页</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { getNoticeDetail, getNotices } from '../api'

const list = ref([])
const detail = ref(null)
const activeId = ref(null)
const loading = ref(true)
const detailLoading = ref(false)

const lastDate = computed(() => {
  if (!list.value.length) return '—'
  return fmt(list.value[0].createTime).slice(0, 10)
})

function fmt(v) {
  if (!v) return '—'
  return String(v).replace('T', ' ').slice(0, 16)
}

async function select(n) {
  activeId.value = n.id
  detail.value = n
  detailLoading.value = true
  try {
    const res = await getNoticeDetail(n.id)
    if (res.data) detail.value = res.data
  } catch (e) {
    /* 详情失败时保留列表里的内容 */
  } finally {
    detailLoading.value = false
  }
}

async function load() {
  loading.value = true
  try {
    const res = await getNotices({ page: 1, size: 20 })
    list.value = res.data?.records || []
    if (list.value.length) select(list.value[0])
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

load()
</script>

<style scoped>
.hero-band {
  position: relative;
  padding: 28px 0 34px;
  background: linear-gradient(150deg, #fdf8f2 0%, #f6efe5 100%);
  border-bottom: 1px solid var(--line);
  overflow: hidden;
}

.hero-band::before {
  content: '';
  position: absolute;
  right: -80px;
  top: -190px;
  width: 430px;
  height: 430px;
  border-radius: 50%;
  background: #f6d8c3;
  filter: blur(95px);
  opacity: 0.5;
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
  gap: 30px;
  margin-top: 20px;
}

.kicker {
  font-size: 11.5px;
  letter-spacing: 3.2px;
  color: var(--orange);
}

.hero-main h1 {
  font-size: 38px;
  letter-spacing: 2px;
  margin-top: 8px;
}

.hero-desc {
  margin-top: 8px;
  font-size: 13.5px;
  color: var(--ink-3);
}

.hero-side {
  display: flex;
  align-items: center;
  gap: 22px;
  padding-bottom: 4px;
}

.side-item {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
}

.side-item b {
  font-size: 26px;
  color: var(--ink);
  line-height: 1.1;
}

.side-item span {
  font-size: 11.5px;
  color: var(--ink-3);
}

.side-note {
  font-size: 11.5px;
  color: var(--ink-4);
  padding-left: 22px;
  border-left: 1px solid rgba(42, 38, 34, 0.12);
}

.page-body {
  padding: 32px 0 80px;
}

.layout {
  display: grid;
  grid-template-columns: 328px 1fr;
  gap: 26px;
  align-items: start;
}

.list {
  padding: 20px 14px 14px;
  position: sticky;
  top: 130px;
}

.list-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  padding: 0 10px 14px;
  border-bottom: 1px solid var(--line);
}

.list-head h2 {
  font-family: var(--serif);
  font-size: 18px;
  color: var(--ink);
  letter-spacing: 0.5px;
}

.list-head span {
  font-size: 11px;
  color: var(--ink-4);
}

.list-item {
  width: 100%;
  display: flex;
  gap: 12px;
  padding: 13px 12px;
  margin-top: 4px;
  border: 0;
  border-radius: 12px;
  background: transparent;
  text-align: left;
  transition: background 0.2s;
}

.list-item:hover {
  background: var(--cream);
}

.list-item.on {
  background: var(--orange-l);
}

.idx {
  font-size: 10.5px;
  color: var(--ink-4);
  letter-spacing: 1px;
  padding-top: 3px;
  flex: 0 0 18px;
}

.list-item.on .idx {
  color: var(--orange);
}

.li-main {
  flex: 1;
  min-width: 0;
}

.li-title {
  display: block;
  font-size: 13px;
  color: var(--ink-2);
  line-height: 1.65;
}

.list-item.on .li-title {
  color: var(--orange-d);
  font-weight: 700;
}

.li-time {
  display: block;
  font-size: 11px;
  color: var(--ink-4);
  margin-top: 3px;
}

.list-foot {
  margin-top: 14px;
  padding: 12px 10px 4px;
  border-top: 1px dashed var(--line);
  font-size: 11px;
  color: var(--ink-4);
  line-height: 1.7;
}

.detail {
  padding: 42px 48px 38px;
  min-height: 520px;
}

.d-head .kicker {
  margin-bottom: 12px;
}

.d-head h2 {
  font-size: 30px;
  line-height: 1.5;
  letter-spacing: 1px;
}

.d-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 12px;
  color: var(--ink-4);
  margin-top: 14px;
}

.d-meta i {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: var(--ink-4);
}

.d-content {
  font-size: 15px;
  line-height: 2.15;
  color: var(--ink-2);
  white-space: pre-line;
}

.d-note {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-top: 30px;
  padding: 14px 18px;
  border-radius: 12px;
  background: var(--sage-l);
  font-size: 12.5px;
  color: #4c7a58;
  line-height: 1.8;
}

.d-note .dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--sage);
  margin-top: 8px;
  flex: 0 0 6px;
}

.d-foot {
  display: flex;
  gap: 12px;
  margin-top: 30px;
}

.empty-title {
  font-size: 17px;
  color: var(--ink);
  font-weight: 700;
}

.empty-sub {
  font-size: 13px;
  margin: 6px 0 20px;
}

@media (max-width: 1000px) {
  .layout {
    grid-template-columns: 1fr;
  }

  .list {
    position: static;
  }

  .detail {
    padding: 28px 24px 26px;
  }

  .hero-side {
    display: none;
  }
}
</style>
