<template>
  <div class="detail-page">
    <div class="container">
      <div v-if="loading" class="detail-loading">
        <div class="detail-loading__title"></div>
        <div class="detail-loading__meta"></div>
        <div class="detail-loading__cover"></div>
        <div
          v-for="index in 5"
          :key="index"
          class="detail-loading__line"
          :style="{ width: index === 3 ? '72%' : index === 5 ? '58%' : '100%' }"
        ></div>
      </div>

      <el-result
        v-else-if="!article"
        class="detail-missing"
        icon="warning"
        title="文章不存在或已被删除"
        sub-title="你访问的文章可能已下架，或者链接地址有误。"
      >
        <template #extra>
          <el-button type="primary" @click="router.push('/')">返回首页</el-button>
          <el-button @click="router.back()">返回上一页</el-button>
        </template>
      </el-result>

      <div v-else class="detail-grid">
        <div class="article-shell">
          <nav class="crumb">
            <router-link to="/">首页</router-link>
            <span class="crumb__sep">/</span>
            <router-link
              v-if="article.categoryId"
              :to="{ path: '/', query: { categoryId: article.categoryId } }"
            >
              {{ article.categoryName || '未分类' }}
            </router-link>
            <span v-else class="muted">未分类</span>
            <span class="crumb__sep">/</span>
            <span class="crumb__current">正文</span>
          </nav>

          <header class="article-head">
            <h1 class="article-title">{{ article.title }}</h1>
            <div class="article-meta">
              <span class="article-meta__author">
                <span class="article-meta__avatar">{{ authorInitial }}</span>
                {{ article.authorName || '博主' }}
              </span>
              <span><el-icon><Calendar /></el-icon>{{ formatDate(article.publishTime) }}</span>
              <span><el-icon><View /></el-icon>{{ formatNumber(article.viewCount) }} 阅读</span>
              <span><el-icon><ChatDotRound /></el-icon>{{ formatNumber(article.commentCount) }} 评论</span>
              <span><el-icon><Timer /></el-icon>{{ readingMinutes(article.content) }} 分钟阅读</span>
            </div>
            <div v-if="tagNames.length" class="article-tags">
              <span v-for="tag in tagNames" :key="tag" class="article-tag"># {{ tag }}</span>
            </div>
          </header>

          <figure v-if="article.coverImage && !coverError" class="article-cover">
            <img :src="article.coverImage" :alt="article.title" @error="coverError = true" />
          </figure>

          <div class="article-body article-content" v-html="article.content || '<p>暂无正文内容。</p>'"></div>

          <div class="article-end">— 全文完 —</div>

          <div class="article-actions">
            <button
              type="button"
              class="like-button"
              :class="{ 'is-liked': liked }"
              :disabled="likeLoading"
              @click="handleLike"
            >
              <el-icon><StarFilled v-if="liked" /><Star v-else /></el-icon>
              <span>{{ liked ? '已点赞' : '点赞' }}</span>
              <em>{{ formatNumber(article.likeCount) }}</em>
            </button>
            <button type="button" class="ghost-button" @click="copyLink">
              <el-icon><Link /></el-icon>复制链接
            </button>
          </div>

          <nav class="prev-next">
            <router-link
              v-if="article.prev"
              :to="`/article/${article.prev.articleId}`"
              class="prev-next__item"
            >
              <span class="prev-next__label"><el-icon><ArrowLeft /></el-icon>上一篇</span>
              <strong>{{ article.prev.title }}</strong>
            </router-link>
            <span v-else class="prev-next__item is-empty">
              <span class="prev-next__label"><el-icon><ArrowLeft /></el-icon>上一篇</span>
              <strong>已经是第一篇了</strong>
            </span>

            <router-link
              v-if="article.next"
              :to="`/article/${article.next.articleId}`"
              class="prev-next__item is-next"
            >
              <span class="prev-next__label">下一篇<el-icon><ArrowRight /></el-icon></span>
              <strong>{{ article.next.title }}</strong>
            </router-link>
            <span v-else class="prev-next__item is-next is-empty">
              <span class="prev-next__label">下一篇<el-icon><ArrowRight /></el-icon></span>
              <strong>已经是最后一篇了</strong>
            </span>
          </nav>

          <!-- 评论区 -->
          <section ref="commentSectionRef" class="comments">
            <div class="comments__head">
              <h2>评论 <span>{{ article.commentCount ?? commentTotal }}</span></h2>
              <p>友善交流，评论将在审核通过后展示。</p>
            </div>

            <div v-if="!userStore.isLoggedIn" class="login-tip">
              <div class="login-tip__icon"><el-icon><ChatDotRound /></el-icon></div>
              <div>
                <strong>登录后即可参与讨论</strong>
                <p>登录账号后可以发表评论或回复其他读者。</p>
              </div>
              <el-button type="primary" @click="goLogin">去登录</el-button>
            </div>

            <div v-else class="comment-form">
              <div class="comment-form__avatar">{{ userStore.avatarText }}</div>
              <div class="comment-form__main">
                <div v-if="replyTarget" class="comment-form__reply">
                  正在回复 <strong>@{{ replyTarget.nickname || '匿名用户' }}</strong>
                  <button type="button" @click="replyTarget = null">取消</button>
                </div>
                <el-input
                  ref="commentBoxRef"
                  v-model="commentForm.content"
                  type="textarea"
                  :rows="4"
                  :maxlength="500"
                  show-word-limit
                  resize="none"
                  placeholder="写下你的想法…"
                />
                <div class="comment-form__footer">
                  <span>当前以 <strong>{{ userStore.displayName }}</strong> 身份评论</span>
                  <el-button
                    type="primary"
                    :loading="submitting"
                    @click="submitComment"
                  >
                    发表评论
                  </el-button>
                </div>
              </div>
            </div>

            <div v-if="commentsLoading" class="comments__loading">
              <div v-for="index in 2" :key="index" class="comment-skeleton">
                <span class="comment-skeleton__avatar"></span>
                <div class="comment-skeleton__body">
                  <div class="comment-skeleton__line" style="width: 28%"></div>
                  <div class="comment-skeleton__line"></div>
                  <div class="comment-skeleton__line" style="width: 68%"></div>
                </div>
              </div>
            </div>

            <div v-else-if="comments.length" class="comments__list">
              <CommentItem
                v-for="comment in comments"
                :key="comment.commentId"
                :comment="comment"
                @reply="handleReply"
              />
            </div>

            <el-empty
              v-else
              :image-size="72"
              description="还没有评论，来聊聊你的看法吧"
            />
          </section>
        </div>

        <aside class="detail-aside">
          <div class="aside-card author-card">
            <div class="author-card__avatar">博</div>
            <h3>{{ article.authorName || '博主' }}</h3>
            <p>记录技术实践与生活随想，在写作中持续整理自己的知识体系。</p>
            <router-link to="/about" class="author-card__link">
              关于本站<el-icon><ArrowRight /></el-icon>
            </router-link>
          </div>

          <div class="aside-card">
            <h4>文章信息</h4>
            <ul class="info-list">
              <li>
                <span>发布时间</span>
                <strong>{{ formatDate(article.publishTime) }}</strong>
              </li>
              <li>
                <span>阅读量</span>
                <strong>{{ formatNumber(article.viewCount) }}</strong>
              </li>
              <li>
                <span>正文篇幅</span>
                <strong>{{ wordCount }} 字</strong>
              </li>
              <li>
                <span>预计阅读</span>
                <strong>{{ readingMinutes(article.content) }} 分钟</strong>
              </li>
            </ul>
          </div>

          <div v-if="tagNames.length" class="aside-card">
            <h4>文章标签</h4>
            <div class="aside-tags">
              <span v-for="tag in tagNames" :key="tag" class="aside-tag"># {{ tag }}</span>
            </div>
          </div>

          <button type="button" class="back-top" @click="scrollToTop">
            <el-icon><ArrowUp /></el-icon>回到顶部
          </button>
        </aside>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import CommentItem from '@/components/CommentItem.vue'
import { getArticleDetail, likeArticle } from '@/api/article'
import { createComment, getArticleComments } from '@/api/comment'
import { useUserStore } from '@/stores/user'
import {
  formatDate,
  formatNumber,
  readingMinutes,
  stripHtml
} from '@/utils/format'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const article = ref(null)
const loading = ref(true)
const coverError = ref(false)
const liked = ref(false)
const likeLoading = ref(false)
const comments = ref([])
const commentsLoading = ref(false)
const submitting = ref(false)
const replyTarget = ref(null)
const commentForm = reactive({ content: '' })
const commentBoxRef = ref(null)
const commentSectionRef = ref(null)

const articleId = computed(() => Number(route.params.id))
const likeKey = computed(() => `blog_liked_${articleId.value}`)

const authorInitial = computed(() =>
  String(article.value?.authorName || '博').trim().slice(0, 1)
)

const tagNames = computed(() => {
  const tags = Array.isArray(article.value?.tags) ? article.value.tags : []
  return tags
    .map((tag) => (typeof tag === 'string' ? tag : tag?.name || tag?.tagName))
    .filter(Boolean)
})

const wordCount = computed(() => stripHtml(article.value?.content).length)

const commentTotal = computed(() => countComments(comments.value))

function countComments(list) {
  if (!Array.isArray(list)) return 0
  return list.reduce((sum, item) => {
    const children = Array.isArray(item.children) ? item.children : []
    return sum + 1 + countComments(children)
  }, 0)
}

async function loadArticle() {
  loading.value = true
  article.value = null
  coverError.value = false
  replyTarget.value = null
  commentForm.content = ''
  try {
    const data = await getArticleDetail(articleId.value)
    if (!data) throw new Error('empty')
    article.value = data
    liked.value = localStorage.getItem(likeKey.value) === '1'
    loadComments()
  } catch (error) {
    article.value = null
  } finally {
    loading.value = false
  }
}

async function loadComments() {
  commentsLoading.value = true
  try {
    const data = await getArticleComments(articleId.value)
    comments.value = Array.isArray(data) ? data : data?.records || []
  } catch (error) {
    comments.value = []
  } finally {
    commentsLoading.value = false
  }
}

watch(
  () => route.params.id,
  () => {
    loadArticle()
    window.scrollTo({ top: 0, behavior: 'smooth' })
  },
  { immediate: true }
)

async function handleLike() {
  if (liked.value) {
    ElMessage.info('你已经为这篇文章点过赞啦')
    return
  }
  if (likeLoading.value) return
  likeLoading.value = true
  try {
    const result = await likeArticle(articleId.value)
    const count =
      typeof result === 'number'
        ? result
        : Number(result?.likeCount ?? result?.likes ?? result?.count)
    if (Number.isFinite(count) && count >= 0) {
      article.value.likeCount = count
    } else {
      article.value.likeCount = Number(article.value.likeCount || 0) + 1
    }
    liked.value = true
    localStorage.setItem(likeKey.value, '1')
    ElMessage.success('感谢你的点赞')
  } catch (error) {
    // 请求失败已由拦截器提示
  } finally {
    likeLoading.value = false
  }
}

function goLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

function handleReply(comment) {
  if (!userStore.isLoggedIn) {
    goLogin()
    return
  }
  replyTarget.value = comment
  nextTick(() => {
    commentBoxRef.value?.focus?.()
  })
}

async function submitComment() {
  if (!userStore.isLoggedIn) {
    goLogin()
    return
  }
  const content = commentForm.content.trim()
  if (!content) {
    ElMessage.warning('请输入评论内容')
    return
  }
  if (content.length > 500) {
    ElMessage.warning('评论内容不能超过 500 个字符')
    return
  }
  submitting.value = true
  try {
    await createComment({
      articleId: articleId.value,
      content,
      parentId: replyTarget.value ? replyTarget.value.commentId : null
    })
    ElMessage.success('评论已提交，审核通过后展示')
    commentForm.content = ''
    replyTarget.value = null
  } catch (error) {
    // 错误提示已由拦截器统一处理
  } finally {
    submitting.value = false
  }
}

async function copyLink() {
  const url = window.location.href
  try {
    if (navigator.clipboard?.writeText) {
      await navigator.clipboard.writeText(url)
    } else {
      const input = document.createElement('textarea')
      input.value = url
      input.style.position = 'fixed'
      input.style.opacity = '0'
      document.body.appendChild(input)
      input.select()
      document.execCommand('copy')
      document.body.removeChild(input)
    }
    ElMessage.success('文章链接已复制')
  } catch (error) {
    ElMessage.warning('复制失败，请手动复制地址栏链接')
  }
}

function scrollToTop() {
  window.scrollTo({ top: 0, behavior: 'smooth' })
}
</script>

<style scoped>
.detail-page {
  min-height: 60vh;
}

.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 282px;
  align-items: start;
  gap: 26px;
}

.article-shell {
  min-width: 0;
  padding: 34px 40px 38px;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow-xs);
}

/* ---------- 面包屑 ---------- */
.crumb {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 7px;
  margin-bottom: 18px;
  font-size: 12.5px;
  color: var(--text-3);
}

.crumb a:hover {
  color: var(--brand);
}

.crumb__sep {
  color: #c7cfdb;
}

.crumb__current {
  color: var(--text-2);
}

/* ---------- 标题与元信息 ---------- */
.article-title {
  font-size: 31px;
  font-weight: 700;
  line-height: 1.4;
  letter-spacing: -0.5px;
  color: #16233b;
}

.article-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 18px;
  margin-top: 16px;
  font-size: 12.5px;
  color: var(--text-3);
}

.article-meta > span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.article-meta .el-icon {
  font-size: 13px;
}

.article-meta__author {
  gap: 7px !important;
  font-weight: 500;
  color: var(--text-2);
}

.article-meta__avatar {
  display: grid;
  width: 24px;
  height: 24px;
  place-items: center;
  border-radius: 50%;
  font-size: 11px;
  font-weight: 600;
  color: #fff;
  background: linear-gradient(135deg, #7d9cc9, #a9bedb);
}

.article-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 14px;
}

.article-tag {
  padding: 3px 10px;
  border: 1px solid #e7edf6;
  border-radius: 5px;
  font-size: 12px;
  color: var(--brand-600);
  background: var(--brand-50);
}

.article-cover {
  margin: 24px 0 6px;
  overflow: hidden;
  border-radius: 10px;
  background: #eef2f8;
}

.article-cover img {
  width: 100%;
  max-height: 430px;
  object-fit: cover;
}

.article-body {
  margin-top: 24px;
}

.article-end {
  margin-top: 34px;
  font-size: 12px;
  letter-spacing: 2px;
  text-align: center;
  color: #b4bdcc;
}

/* ---------- 点赞 / 分享 ---------- */
.article-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 12px;
  margin-top: 20px;
  padding-bottom: 28px;
  border-bottom: 1px solid #f0f3f8;
}

.like-button {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  height: 40px;
  padding: 0 20px;
  border: 1px solid #d9e3f1;
  border-radius: 999px;
  font-size: 13.5px;
  font-weight: 500;
  color: var(--brand);
  background: #f8fbff;
  transition: all 0.2s ease;
}

.like-button em {
  font-style: normal;
  font-size: 12px;
  color: var(--text-3);
}

.like-button:hover:not(:disabled) {
  border-color: #b9cbe5;
  background: var(--brand-50);
  box-shadow: 0 6px 16px rgba(47, 85, 151, 0.1);
}

.like-button.is-liked {
  color: #fff;
  border-color: var(--brand);
  background: var(--brand);
}

.like-button.is-liked em {
  color: rgba(255, 255, 255, 0.78);
}

.ghost-button {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 40px;
  padding: 0 17px;
  border: 1px solid var(--border);
  border-radius: 999px;
  font-size: 13px;
  color: var(--text-2);
  background: #fff;
  transition: all 0.2s ease;
}

.ghost-button:hover {
  color: var(--brand);
  border-color: #c4d3e8;
  background: var(--brand-50);
}

/* ---------- 上一篇 / 下一篇 ---------- */
.prev-next {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
  margin-top: 26px;
}

.prev-next__item {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-height: 74px;
  padding: 13px 16px;
  border: 1px solid var(--border);
  border-radius: 9px;
  transition: all 0.2s ease;
}

.prev-next__item:hover:not(.is-empty) {
  border-color: #c6d6ea;
  background: #f8fbff;
}

.prev-next__item.is-next {
  text-align: right;
}

.prev-next__item.is-empty {
  color: var(--text-3);
  background: #fafbfd;
}

.prev-next__label {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  font-size: 11.5px;
  color: var(--text-3);
}

.prev-next__item.is-next .prev-next__label {
  justify-content: flex-end;
}

.prev-next__item strong {
  display: -webkit-box;
  overflow: hidden;
  font-size: 13px;
  font-weight: 500;
  line-height: 1.6;
  color: var(--text-2);
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.prev-next__item:hover:not(.is-empty) strong {
  color: var(--brand);
}

/* ---------- 评论 ---------- */
.comments {
  margin-top: 34px;
  padding-top: 26px;
  border-top: 1px solid #f0f3f8;
}

.comments__head {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  justify-content: space-between;
  gap: 6px 14px;
  margin-bottom: 18px;
}

.comments__head h2 {
  font-size: 19px;
  font-weight: 700;
}

.comments__head h2 span {
  margin-left: 2px;
  font-size: 13px;
  font-weight: 400;
  color: var(--text-3);
}

.comments__head p {
  font-size: 12px;
  color: var(--text-3);
}

.login-tip {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 14px;
  padding: 18px 20px;
  border: 1px dashed #d8e2f0;
  border-radius: 10px;
  background: #fafcff;
}

.login-tip__icon {
  display: grid;
  flex: none;
  width: 40px;
  height: 40px;
  place-items: center;
  border-radius: 10px;
  font-size: 18px;
  color: var(--brand);
  background: var(--brand-100);
}

.login-tip > div:nth-child(2) {
  flex: 1;
  min-width: 180px;
}

.login-tip strong {
  font-size: 14px;
  font-weight: 600;
  color: var(--text);
}

.login-tip p {
  margin-top: 3px;
  font-size: 12.5px;
  color: var(--text-3);
}

.comment-form {
  display: flex;
  gap: 12px;
  padding: 18px;
  border: 1px solid var(--border);
  border-radius: 10px;
  background: #fbfcfe;
}

.comment-form__avatar {
  display: grid;
  flex: none;
  width: 36px;
  height: 36px;
  place-items: center;
  border-radius: 50%;
  font-size: 14px;
  font-weight: 600;
  color: #fff;
  background: linear-gradient(135deg, #2f5597, #537fc4);
}

.comment-form__main {
  flex: 1;
  min-width: 0;
}

.comment-form__reply {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 8px;
  padding: 6px 10px;
  border-radius: 6px;
  font-size: 12px;
  color: var(--text-2);
  background: #eef4fd;
}

.comment-form__reply strong {
  color: var(--brand);
}

.comment-form__reply button {
  margin-left: auto;
  font-size: 12px;
  color: var(--text-3);
}

.comment-form__reply button:hover {
  color: var(--danger);
}

.comment-form__footer {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 10px;
  font-size: 12px;
  color: var(--text-3);
}

.comment-form__footer strong {
  font-weight: 500;
  color: var(--text-2);
}

.comments__list {
  margin-top: 8px;
}

.comment-skeleton {
  display: flex;
  gap: 12px;
  padding: 16px 0;
}

.comment-skeleton__avatar {
  flex: none;
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: #eef2f7;
  animation: pulse 1.4s infinite;
}

.comment-skeleton__body {
  flex: 1;
}

.comment-skeleton__line {
  height: 11px;
  margin-bottom: 10px;
  border-radius: 5px;
  background: #eef2f7;
  animation: pulse 1.4s infinite;
}

@keyframes pulse {
  0%,
  100% {
    opacity: 0.65;
  }
  50% {
    opacity: 1;
  }
}

/* ---------- 侧栏 ---------- */
.detail-aside {
  position: sticky;
  top: calc(var(--header-height) + 22px);
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.aside-card {
  padding: 20px;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  background: #fff;
  box-shadow: var(--shadow-xs);
}

.author-card {
  text-align: center;
  background:
    radial-gradient(320px 160px at 50% -30%, #e9f0fb 0%, transparent 70%),
    #fff;
}

.author-card__avatar {
  display: grid;
  width: 54px;
  height: 54px;
  margin: 2px auto 0;
  place-items: center;
  border-radius: 50%;
  font-size: 22px;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(135deg, #2f5597, #537fc4);
  box-shadow: 0 8px 18px rgba(47, 85, 151, 0.25);
}

.author-card h3 {
  margin-top: 11px;
  font-size: 15.5px;
  font-weight: 700;
}

.author-card p {
  margin-top: 6px;
  font-size: 12px;
  line-height: 1.8;
  color: var(--text-3);
}

.author-card__link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin-top: 11px;
  font-size: 12px;
  font-weight: 500;
  color: var(--brand);
}

.aside-card h4 {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
  font-size: 13.5px;
  font-weight: 700;
}

.aside-card h4::before {
  content: '';
  width: 3px;
  height: 13px;
  border-radius: 3px;
  background: var(--brand);
}

.info-list li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 6px 0;
  font-size: 12.5px;
}

.info-list li + li {
  border-top: 1px dashed #f1f4f9;
}

.info-list span {
  color: var(--text-3);
}

.info-list strong {
  font-weight: 500;
  color: var(--text-2);
}

.aside-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
}

.aside-tag {
  padding: 3px 9px;
  border-radius: 5px;
  font-size: 11.5px;
  color: var(--brand-600);
  background: var(--brand-50);
}

.back-top {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  height: 38px;
  border: 1px solid var(--border);
  border-radius: 8px;
  font-size: 12.5px;
  color: var(--text-3);
  background: #fff;
  transition: all 0.2s ease;
}

.back-top:hover {
  color: var(--brand);
  border-color: #c7d5e8;
  background: var(--brand-50);
}

/* ---------- 加载态 / 缺失态 ---------- */
.detail-loading {
  padding: 34px 40px;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: var(--radius);
}

.detail-loading__title {
  width: 68%;
  height: 32px;
  border-radius: 8px;
  background: #eef2f7;
  animation: pulse 1.4s infinite;
}

.detail-loading__meta {
  width: 42%;
  height: 12px;
  margin-top: 16px;
  border-radius: 6px;
  background: #eef2f7;
  animation: pulse 1.4s infinite;
}

.detail-loading__cover {
  height: 260px;
  margin: 26px 0;
  border-radius: 10px;
  background: #eef2f7;
  animation: pulse 1.4s infinite;
}

.detail-loading__line {
  height: 13px;
  margin-bottom: 14px;
  border-radius: 6px;
  background: #eef2f7;
  animation: pulse 1.4s infinite;
}

.detail-missing {
  padding: 40px 20px;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: var(--radius);
}

/* ---------- 响应式 ---------- */
@media (max-width: 1024px) {
  .detail-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .detail-aside {
    display: none;
  }
}

@media (max-width: 768px) {
  .article-shell {
    padding: 24px 20px 28px;
  }

  .article-title {
    font-size: 24px;
  }

  .detail-loading {
    padding: 24px 20px;
  }
}

@media (max-width: 600px) {
  .article-shell {
    padding: 20px 16px 24px;
  }

  .article-title {
    font-size: 22px;
  }

  .article-cover {
    margin-top: 18px;
  }

  .prev-next {
    grid-template-columns: 1fr;
  }

  .prev-next__item.is-next {
    text-align: left;
  }

  .prev-next__item.is-next .prev-next__label {
    justify-content: flex-start;
  }

  .comment-form {
    padding: 14px;
  }

  .login-tip {
    padding: 14px;
  }

  .login-tip .el-button {
    width: 100%;
  }
}
</style>
