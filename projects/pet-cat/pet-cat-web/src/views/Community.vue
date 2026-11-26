<template>
  <div class="community">
    <section class="hero-band">
      <div class="wrap">
        <div class="crumb">
          <router-link to="/">首页</router-link>
          <i>/</i>
          <span>猫咪社区</span>
        </div>
        <div class="hero-main">
          <div class="hero-text">
            <p class="kicker">COMMUNITY · 铲屎官日常</p>
            <h1 class="display">铲屎官们的日常</h1>
            <p class="hero-desc">
              第一次接猫回家、换粮踩过的坑、半夜被叫醒的崩溃，都可以写在这里。
              没人会嫌你话多。
            </p>
          </div>
          <div class="hero-side">
            <div class="side-item">
              <b class="mono">{{ total }}</b>
              <span>条动态</span>
            </div>
            <button class="btn" @click="openPublish">发布动态</button>
          </div>
        </div>
      </div>
    </section>

    <div class="wrap page-body">
      <div v-loading="loading" class="waterfall">
        <article v-for="p in posts" :key="p.id" class="post card">
          <div class="post-head">
            <img class="avatar" :src="p.avatar || '/upload/avatar/1.jpg'" alt="" />
            <div class="who">
              <p class="nick">{{ p.nickname || '铲屎官' }}</p>
              <p class="time">{{ fmtTime(p.createTime) }}</p>
            </div>
            <span class="no mono">NO.{{ String(p.id).padStart(3, '0') }}</span>
          </div>

          <router-link :to="`/community/${p.id}`">
            <p class="content">{{ p.content }}</p>
          </router-link>

          <div v-if="p.imageList && p.imageList.length" class="imgs">
            <router-link
              v-for="(img, i) in p.imageList.slice(0, 3)"
              :key="i"
              :to="`/community/${p.id}`"
              class="img"
            >
              <img :src="img" :alt="`动态图片 ${i + 1}`" loading="lazy" />
              <span v-if="i === 2 && p.imageList.length > 3" class="more">
                +{{ p.imageList.length - 3 }}
              </span>
            </router-link>
          </div>

          <div class="post-foot">
            <button class="like" :class="{ on: p.liked }" @click="like(p)">
              <span class="heart">{{ p.liked ? '♥' : '♡' }}</span>
              <span>{{ p.likeCount || 0 }}</span>
            </button>
            <router-link :to="`/community/${p.id}`" class="cmt">
              评论 {{ p.commentCount || 0 }}
            </router-link>
            <router-link :to="`/community/${p.id}`" class="enter">查看详情 →</router-link>
          </div>
        </article>
      </div>

      <div v-if="!loading && !posts.length" class="empty">
        <div class="icon">📓</div>
        <p class="empty-title">还没有人发动态</p>
        <p class="empty-sub">把你家猫今天干的蠢事写下来，就是第一条</p>
        <button class="btn btn-sm" @click="openPublish">我来发第一条</button>
      </div>

      <div v-if="posts.length && posts.length < total" class="more-wrap">
        <button class="btn btn-ghost" :disabled="loadingMore" @click="loadMore">
          {{ loadingMore ? '加载中…' : '加载更多动态' }}
        </button>
      </div>
    </div>

    <el-dialog v-model="publishVisible" title="发布动态" width="580px" :close-on-click-modal="false">
      <textarea
        v-model="draftContent"
        class="textarea draft"
        rows="6"
        maxlength="300"
        placeholder="今天猫又干了什么？写下来，也给别人留个参考。"
      ></textarea>
      <div class="draft-meta">
        <span>最多可以带 3 张图</span>
        <span>{{ draftContent.length }} / 300</span>
      </div>

      <div class="uploader">
        <div v-for="(img, i) in draftImages" :key="i" class="up-item">
          <img :src="img" alt="" />
          <button class="rm" @click="draftImages.splice(i, 1)">×</button>
        </div>
        <button
          v-if="draftImages.length < 3"
          class="up-add"
          :disabled="uploading"
          @click="pickFile"
        >
          <span class="plus">{{ uploading ? '…' : '+' }}</span>
          <em>{{ uploading ? '上传中' : draftImages.length + ' / 3' }}</em>
        </button>
        <input ref="fileInput" type="file" accept="image/*" multiple hidden @change="onFiles" />
      </div>

      <template #footer>
        <div class="dialog-foot">
          <button class="btn btn-ghost" @click="publishVisible = false">先不发了</button>
          <button class="btn" :disabled="publishing || uploading" @click="publish">
            {{ publishing ? '发布中…' : '发布' }}
          </button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { addPost, getPosts, likePost, uploadImage } from '../api'
import { useUserStore } from '../store/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const posts = ref([])
const total = ref(0)
const page = ref(1)
const size = 6
const loading = ref(false)
const loadingMore = ref(false)

const publishVisible = ref(false)
const draftContent = ref('')
const draftImages = ref([])
const uploading = ref(false)
const publishing = ref(false)
const fileInput = ref(null)

function fmtTime(v) {
  if (!v) return ''
  const s = String(v).replace('T', ' ')
  const d = new Date(s.replace(/-/g, '/'))
  if (Number.isNaN(d.getTime())) return s.slice(0, 16)
  const diff = Date.now() - d.getTime()
  const min = Math.floor(diff / 60000)
  if (min < 1) return '刚刚'
  if (min < 60) return `${min} 分钟前`
  const hour = Math.floor(min / 60)
  if (hour < 24) return `${hour} 小时前`
  const day = Math.floor(hour / 24)
  if (day < 7) return `${day} 天前`
  return s.slice(0, 10)
}

async function load() {
  loading.value = true
  try {
    const res = await getPosts({ page: 1, size })
    const d = res.data || {}
    posts.value = d.records || []
    total.value = d.total || 0
    page.value = 1
  } catch (e) {
    posts.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

async function loadMore() {
  loadingMore.value = true
  try {
    const next = page.value + 1
    const res = await getPosts({ page: next, size })
    const d = res.data || {}
    posts.value = posts.value.concat(d.records || [])
    total.value = d.total || 0
    page.value = next
  } finally {
    loadingMore.value = false
  }
}

async function like(post) {
  if (!store.isLogin) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  try {
    const res = await likePost(post.id)
    const d = res.data || {}
    post.liked = !!d.liked
    if (typeof d.likeCount === 'number') post.likeCount = d.likeCount
  } catch (e) {
    /* 失败原因由请求拦截器提示 */
  }
}

function openPublish() {
  if (!store.isLogin) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  draftContent.value = ''
  draftImages.value = []
  publishVisible.value = true
}

function pickFile() {
  fileInput.value?.click()
}

async function onFiles(e) {
  const files = Array.from(e.target.files || [])
  e.target.value = ''
  const room = 3 - draftImages.value.length
  if (room <= 0) return
  uploading.value = true
  try {
    for (const file of files.slice(0, room)) {
      if (!file.type.startsWith('image/')) continue
      const fd = new FormData()
      fd.append('file', file)
      const res = await uploadImage(fd)
      const url = res.data?.url
      if (url) draftImages.value.push(url)
    }
  } catch (e) {
    /* 上传失败的原因由请求拦截器提示 */
  } finally {
    uploading.value = false
  }
}

async function publish() {
  if (!draftContent.value.trim() && !draftImages.value.length) {
    ElMessage.warning('写点什么，或者放一张图再发布')
    return
  }
  publishing.value = true
  try {
    await addPost({
      content: draftContent.value.trim() || '（只放了一张图）',
      images: draftImages.value.join(',')
    })
    ElMessage.success('发布成功')
    publishVisible.value = false
    load()
  } catch (e) {
    /* 发布失败的原因由请求拦截器提示 */
  } finally {
    publishing.value = false
  }
}

load()
</script>

<style scoped>
.hero-band {
  position: relative;
  padding: 30px 0 40px;
  background: linear-gradient(150deg, #fdf8f2 0%, #f6efe5 100%);
  border-bottom: 1px solid var(--line);
  overflow: hidden;
}

.hero-band::before {
  content: '';
  position: absolute;
  right: -90px;
  top: -180px;
  width: 440px;
  height: 440px;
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
  gap: 40px;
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
  max-width: 600px;
  font-size: 14.5px;
  line-height: 1.9;
  color: var(--ink-2);
}

.hero-side {
  display: flex;
  align-items: center;
  gap: 27px;
  padding-bottom: 4px;
}

.side-item {
  display: flex;
  flex-direction: column;
}

.side-item b {
  font-size: 28px;
  color: var(--ink);
  line-height: 1.1;
}

.side-item span {
  font-size: 12px;
  color: var(--ink-3);
  margin-top: 2px;
}

.page-body {
  padding: 32px 0 80px;
}

.waterfall {
  column-count: 2;
  column-gap: 24px;
  min-height: 160px;
}

.post {
  display: inline-block;
  width: 100%;
  break-inside: avoid;
  margin-bottom: 24px;
  padding: 18px 20px 14px;
  background: #fff;
  transition: transform 0.35s ease, box-shadow 0.35s ease;
}

.post:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-lg);
}

.post-head {
  display: flex;
  align-items: center;
  gap: 10px;
}

.avatar {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  object-fit: cover;
  flex: 0 0 38px;
  background: var(--cream-2);
}

.who {
  flex: 1;
  min-width: 0;
}

.nick {
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink);
  line-height: 1.4;
}

.time {
  font-size: 11.5px;
  color: var(--ink-4);
  line-height: 1.4;
}

.no {
  font-size: 10.5px;
  letter-spacing: 1px;
  color: var(--ink-4);
}

.content {
  font-size: 14px;
  line-height: 1.95;
  color: var(--ink-2);
  margin-top: 14px;
  white-space: pre-line;
  word-break: break-word;
}

.imgs {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
  margin-top: 14px;
}

.imgs .img {
  position: relative;
  display: block;
  border-radius: 12px;
  overflow: hidden;
  aspect-ratio: 1 / 1;
  background: var(--cream-2);
}

.imgs .img:first-child:last-child {
  grid-column: span 2;
  aspect-ratio: 4 / 3;
}

.imgs .img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.6s ease;
}

.imgs .img:hover img {
  transform: scale(1.04);
}

.imgs .more {
  position: absolute;
  inset: 0;
  background: rgba(30, 25, 20, 0.5);
  color: #fff;
  font-size: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.post-foot {
  display: flex;
  align-items: center;
  gap: 18px;
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px solid var(--line);
  font-size: 12.5px;
  color: var(--ink-3);
}

.like {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  border: 0;
  background: transparent;
  font-size: 12.5px;
  color: var(--ink-3);
  padding: 0;
  transition: color 0.2s;
}

.like .heart {
  font-size: 16px;
  line-height: 1;
}

.like:hover {
  color: var(--orange);
}

.like.on {
  color: var(--orange-d);
}

.like.on .heart {
  color: var(--orange);
}

.cmt:hover {
  color: var(--orange);
}

.enter {
  margin-left: auto;
  color: var(--orange);
  font-size: 12px;
  opacity: 0;
  transform: translateX(-4px);
  transition: all 0.3s;
}

.post:hover .enter {
  opacity: 1;
  transform: none;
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

.more-wrap {
  display: flex;
  justify-content: center;
  margin-top: 12px;
}

.draft {
  min-height: 150px;
}

.draft-meta {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: var(--ink-3);
  margin-top: 8px;
}

.uploader {
  display: flex;
  gap: 10px;
  margin-top: 16px;
}

.up-item {
  position: relative;
  width: 88px;
  height: 88px;
  border-radius: 12px;
  overflow: hidden;
  border: 1px solid var(--line);
}

.up-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.up-item .rm {
  position: absolute;
  top: 4px;
  right: 4px;
  width: 20px;
  height: 20px;
  border: 0;
  border-radius: 50%;
  background: rgba(30, 25, 20, 0.6);
  color: #fff;
  font-size: 13px;
  line-height: 20px;
  padding: 0;
}

.up-add {
  width: 88px;
  height: 88px;
  border: 1px dashed var(--line);
  border-radius: 12px;
  background: var(--cream);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  color: var(--ink-3);
  transition: border-color 0.2s, color 0.2s;
}

.up-add:hover {
  border-color: var(--orange);
  color: var(--orange);
}

.up-add .plus {
  font-size: 22px;
  line-height: 1;
}

.up-add em {
  font-style: normal;
  font-size: 11px;
}

.dialog-foot {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 960px) {
  .waterfall {
    column-count: 1;
  }

  .hero-main {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
