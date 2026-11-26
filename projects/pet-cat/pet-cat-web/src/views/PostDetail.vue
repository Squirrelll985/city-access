<template>
  <div class="post-detail">
    <section class="hero-band">
      <div class="wrap">
        <div class="crumb">
          <router-link to="/">首页</router-link>
          <i>/</i>
          <router-link to="/community">猫咪社区</router-link>
          <i>/</i>
          <span>动态详情</span>
        </div>
        <div class="hero-main">
          <div>
            <p class="kicker">COMMUNITY · 一条动态</p>
            <h1 class="display">铲屎官的手记</h1>
            <p class="hero-desc">看看别人家猫的日常，也留一句自己的经验。</p>
          </div>
          <router-link to="/community" class="btn btn-ghost btn-sm">返回社区</router-link>
        </div>
      </div>
    </section>

    <div v-loading="loading" class="wrap page-body">
      <div v-if="post" class="layout">
        <div class="main">
          <article class="post card">
            <div class="author">
              <img class="avatar" :src="post.avatar || '/upload/avatar/1.jpg'" alt="" />
              <div class="who">
                <p class="nick">{{ post.nickname || '铲屎官' }}</p>
                <p class="time">{{ fmtFull(post.createTime) }} · {{ post.viewCount || 0 }} 次浏览</p>
              </div>
              <span class="no mono">NO.{{ String(post.id).padStart(3, '0') }}</span>
            </div>

            <p class="content">{{ post.content }}</p>

            <div v-if="images.length" class="imgs" :class="{ single: images.length === 1 }">
              <el-image
                v-for="(img, i) in images"
                :key="i"
                :src="img"
                :preview-src-list="images"
                :initial-index="i"
                fit="cover"
                preview-teleported
                class="img"
              />
            </div>

            <div class="post-foot">
              <button class="like" :class="{ on: liked }" @click="like">
                <span class="heart">{{ liked ? '♥' : '♡' }}</span>
                <span>{{ likeCount }}</span>
              </button>
              <span class="cmt">评论 {{ comments.length }}</span>
              <span class="tip">喜欢就留个赞，让作者知道有人看</span>
            </div>
          </article>

          <section class="comments card">
            <div class="block-head">
              <div>
                <p class="eyebrow">COMMENTS</p>
                <h2 class="display">评论区</h2>
              </div>
              <span class="count">{{ comments.length }} 条</span>
            </div>

            <ul v-if="comments.length" class="comment-list">
              <li v-for="c in comments" :key="c.id" class="comment">
                <img class="c-avatar" :src="c.avatar || '/upload/avatar/1.jpg'" alt="" />
                <div class="c-main">
                  <div class="c-head">
                    <span class="c-nick">{{ c.nickname || '铲屎官' }}</span>
                    <span class="c-time">{{ fmtFull(c.createTime) }}</span>
                  </div>
                  <p class="c-content">{{ c.content }}</p>
                </div>
              </li>
            </ul>
            <div v-else class="empty comment-empty">
              <div class="icon">💬</div>
              <p>还没有人评论，来说第一句吧</p>
            </div>

            <div class="composer">
              <img class="c-avatar" :src="store.user?.avatar || '/upload/avatar/1.jpg'" alt="" />
              <textarea
                v-model="commentText"
                class="textarea"
                rows="3"
                maxlength="200"
                :placeholder="store.isLogin ? '说点什么，尽量友善一点' : '登录后可以参与评论'"
                @focus="ensureLogin"
              ></textarea>
              <div class="composer-foot">
                <span class="word-count">{{ commentText.length }} / 200</span>
                <button class="btn btn-sm" :disabled="sending" @click="sendComment">
                  {{ sending ? '发送中…' : '发表评论' }}
                </button>
              </div>
            </div>
          </section>
        </div>

        <aside class="side">
          <div class="author-card card">
            <img :src="post.avatar || '/upload/avatar/1.jpg'" alt="" class="side-avatar" />
            <p class="side-nick">{{ post.nickname || '铲屎官' }}</p>
            <p class="side-desc">在喵趣记录猫咪的日常，也把踩过的坑留给后来的人。</p>
            <router-link to="/community" class="btn btn-ghost btn-sm side-btn">看 TA 更多动态</router-link>
          </div>

          <div class="tip-card card">
            <p class="tip-title">社区里请记得</p>
            <ul>
              <li>不发布领养、送养之外的交易信息</li>
              <li>分享医疗建议前，先说明不是专业诊断</li>
              <li>不同意见可以讨论，不要攻击别人</li>
            </ul>
          </div>
        </aside>
      </div>

      <div v-else-if="!loading" class="empty">
        <div class="icon">📓</div>
        <p class="empty-title">这条动态不存在或已被删除</p>
        <router-link to="/community" class="btn btn-sm">回社区看看</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { commentPost, getPostDetail, likePost } from '../api'
import { useUserStore } from '../store/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const post = ref(null)
const comments = ref([])
const loading = ref(true)
const liked = ref(false)
const likeCount = ref(0)
const commentText = ref('')
const sending = ref(false)

const images = computed(() => {
  const list = post.value?.imageList
  if (Array.isArray(list) && list.length) return list
  return String(post.value?.images || '')
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)
})

function fmtFull(v) {
  if (!v) return ''
  return String(v).replace('T', ' ').slice(0, 16)
}

async function load() {
  loading.value = true
  try {
    const res = await getPostDetail(route.params.id)
    const d = res.data || {}
    post.value = d.post || null
    comments.value = d.comments || []
    likeCount.value = post.value?.likeCount || 0
    liked.value = !!post.value?.liked
  } catch (e) {
    post.value = null
    comments.value = []
  } finally {
    loading.value = false
  }
}

function ensureLogin() {
  if (store.isLogin) return true
  router.push({ path: '/login', query: { redirect: route.fullPath } })
  return false
}

async function like() {
  if (!ensureLogin()) return
  try {
    const res = await likePost(route.params.id)
    const d = res.data || {}
    liked.value = !!d.liked
    if (typeof d.likeCount === 'number') likeCount.value = d.likeCount
    if (post.value) post.value.likeCount = likeCount.value
  } catch (e) {
    /* 失败原因由请求拦截器提示 */
  }
}

async function sendComment() {
  if (!ensureLogin()) return
  const text = commentText.value.trim()
  if (!text) {
    ElMessage.warning('评论内容不能为空')
    return
  }
  sending.value = true
  try {
    await commentPost({ postId: route.params.id, content: text })
    commentText.value = ''
    ElMessage.success('评论已发布')
    await load()
  } catch (e) {
    /* 失败原因由请求拦截器提示 */
  } finally {
    sending.value = false
  }
}

watch(
  () => route.params.id,
  () => {
    if (route.params.id) load()
  }
)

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
  left: 52%;
  top: -160px;
  width: 400px;
  height: 400px;
  border-radius: 50%;
  background: #e3ecdd;
  filter: blur(100px);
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
  gap: 30px;
  margin-top: 20px;
}

.kicker {
  font-size: 11.5px;
  letter-spacing: 3.2px;
  color: var(--orange);
}

.hero-main h1 {
  font-size: 36px;
  letter-spacing: 2px;
  margin-top: 8px;
}

.hero-desc {
  margin-top: 8px;
  font-size: 13.5px;
  color: var(--ink-3);
}

.page-body {
  padding: 32px 0 80px;
}

.layout {
  display: grid;
  grid-template-columns: 1fr 300px;
  gap: 26px;
  align-items: start;
}

.main {
  min-width: 0;
}

.post {
  padding: 26px 30px 20px;
}

.author {
  display: flex;
  align-items: center;
  gap: 12px;
}

.avatar {
  width: 46px;
  height: 46px;
  border-radius: 50%;
  object-fit: cover;
  flex: 0 0 46px;
  background: var(--cream-2);
}

.who {
  flex: 1;
}

.nick {
  font-size: 14.5px;
  font-weight: 700;
  color: var(--ink);
}

.time {
  font-size: 12px;
  color: var(--ink-4);
  margin-top: 2px;
}

.no {
  font-size: 11px;
  letter-spacing: 1.5px;
  color: var(--ink-4);
}

.content {
  margin-top: 20px;
  font-size: 15.5px;
  line-height: 2.05;
  color: var(--ink);
  white-space: pre-line;
  word-break: break-word;
}

.imgs {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
  margin-top: 20px;
}

.imgs.single {
  grid-template-columns: 1fr;
}

.img {
  width: 100%;
  aspect-ratio: 4 / 3;
  border-radius: 14px;
  overflow: hidden;
  background: var(--cream-2);
  cursor: zoom-in;
}

.post-foot {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-top: 22px;
  padding-top: 16px;
  border-top: 1px solid var(--line);
  font-size: 13px;
  color: var(--ink-3);
}

.like {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  border: 0;
  background: transparent;
  font-size: 13px;
  color: var(--ink-3);
  padding: 0;
}

.like .heart {
  font-size: 19px;
  line-height: 1;
}

.like:hover,
.like.on {
  color: var(--orange-d);
}

.cmt {
  color: var(--ink-3);
}

.tip {
  margin-left: auto;
  font-size: 12px;
  color: var(--ink-4);
}

.comments {
  margin-top: 26px;
  padding: 30px 30px 26px;
}

.block-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
}

.block-head .eyebrow {
  font-size: 11px;
  letter-spacing: 3px;
  color: var(--orange);
  margin-bottom: 5px;
}

.block-head h2 {
  font-size: 24px;
}

.count {
  font-size: 12.5px;
  color: var(--ink-3);
}

.comment-list {
  margin-top: 18px;
}

.comment {
  display: flex;
  gap: 12px;
  padding: 16px 0;
  border-bottom: 1px dashed var(--line);
}

.c-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  object-fit: cover;
  flex: 0 0 36px;
  background: var(--cream-2);
}

.c-main {
  flex: 1;
  min-width: 0;
}

.c-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 10px;
}

.c-nick {
  font-size: 13px;
  font-weight: 700;
  color: var(--ink);
}

.c-time {
  font-size: 11.5px;
  color: var(--ink-4);
}

.c-content {
  font-size: 13.5px;
  line-height: 1.85;
  color: var(--ink-2);
  margin-top: 4px;
  word-break: break-word;
}

.comment-empty {
  padding: 34px 0 26px;
  font-size: 13px;
}

.composer {
  display: flex;
  gap: 12px;
  margin-top: 22px;
  padding-top: 20px;
  border-top: 1px solid var(--line);
  flex-wrap: wrap;
}

.composer .c-avatar {
  margin-top: 4px;
}

.composer .textarea {
  flex: 1;
  min-width: 0;
  width: auto;
}

.composer-foot {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 16px;
  padding-left: 48px;
}

.word-count {
  font-size: 11.5px;
  color: var(--ink-4);
}

.side {
  position: sticky;
  top: 130px;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.author-card {
  padding: 28px 24px 24px;
  text-align: center;
}

.side-avatar {
  width: 68px;
  height: 68px;
  border-radius: 50%;
  object-fit: cover;
  margin: 0 auto;
  background: var(--cream-2);
}

.side-nick {
  font-family: var(--serif);
  font-size: 18px;
  color: var(--ink);
  margin-top: 12px;
}

.side-desc {
  font-size: 12.5px;
  color: var(--ink-3);
  line-height: 1.8;
  margin-top: 8px;
}

.side-btn {
  margin-top: 16px;
  width: 100%;
}

.tip-card {
  padding: 22px 22px 20px;
}

.tip-title {
  font-size: 13px;
  font-weight: 700;
  color: var(--ink);
  margin-bottom: 10px;
}

.tip-card li {
  font-size: 12px;
  color: var(--ink-3);
  line-height: 1.8;
  padding-left: 12px;
  position: relative;
}

.tip-card li::before {
  content: '';
  position: absolute;
  left: 0;
  top: 10px;
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: var(--ink-4);
}

.empty-title {
  font-size: 16px;
  color: var(--ink);
  font-weight: 700;
  margin-bottom: 16px;
}

@media (max-width: 1000px) {
  .layout {
    grid-template-columns: 1fr;
  }

  .side {
    position: static;
    flex-direction: row;
    flex-wrap: wrap;
  }

  .author-card,
  .tip-card {
    flex: 1;
    min-width: 260px;
  }
}
</style>
