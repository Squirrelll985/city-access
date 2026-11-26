<template>
  <div class="home">
    <div class="container">
      <!-- 置顶文章横幅 -->
      <section v-if="featured" class="feature">
        <div class="feature__body">
          <span class="feature__badge"><el-icon><Top /></el-icon>置顶文章</span>
          <h1 class="feature__title">
            <router-link :to="`/article/${featured.articleId}`">{{ featured.title }}</router-link>
          </h1>
          <p class="feature__summary">{{ featureSummary }}</p>
          <div class="feature__meta">
            <span v-if="featured.categoryName">
              <el-icon><Folder /></el-icon>{{ featured.categoryName }}
            </span>
            <span>
              <el-icon><Calendar /></el-icon>{{ formatDate(featured.publishTime) }}
            </span>
            <span>
              <el-icon><View /></el-icon>{{ formatNumber(featured.viewCount) }} 阅读
            </span>
          </div>
          <router-link class="feature__more" :to="`/article/${featured.articleId}`">
            阅读全文<el-icon><ArrowRight /></el-icon>
          </router-link>
        </div>
        <router-link
          class="feature__cover"
          :class="{ 'is-placeholder': !featured.coverImage || featureCoverError }"
          :to="`/article/${featured.articleId}`"
          tabindex="-1"
        >
          <img
            v-if="featured.coverImage && !featureCoverError"
            :src="featured.coverImage"
            :alt="featured.title"
            @error="featureCoverError = true"
          />
          <span v-else class="feature__cover-text">FEATURED</span>
        </router-link>
      </section>

      <!-- 无置顶文章时的站点介绍 -->
      <section v-else class="intro">
        <div class="intro__main">
          <span class="intro__eyebrow">PERSONAL BLOG</span>
          <h1 class="intro__title">记录技术、思考与生活</h1>
          <p class="intro__desc">
            把零散的实践经验、阅读笔记与日常片段整理成文字，
            在持续写作中沉淀自己的知识体系。欢迎随意翻阅，也欢迎留言交流。
          </p>
          <div class="intro__actions">
            <router-link to="/archive" class="btn-primary">浏览文章归档</router-link>
            <router-link to="/about" class="btn-ghost">了解本站</router-link>
          </div>
        </div>
        <div class="intro__stats">
          <div class="intro__stat">
            <strong>{{ formatNumber(total) }}</strong>
            <span>篇文章</span>
          </div>
          <div class="intro__stat">
            <strong>{{ categories.length }}</strong>
            <span>个分类</span>
          </div>
          <div class="intro__stat">
            <strong>{{ tags.length }}</strong>
            <span>个标签</span>
          </div>
        </div>
      </section>

      <div class="home__grid">
        <section class="posts">
          <div class="posts__head">
            <h2 class="section-title">{{ listTitle }}</h2>
            <span class="posts__count">共 {{ total }} 篇</span>
          </div>

          <!-- 筛选 -->
          <div class="filters">
            <div class="filters__row">
              <span class="filters__label">分类</span>
              <div class="filters__chips">
                <button
                  type="button"
                  class="chip"
                  :class="{ 'is-active': !activeCategory }"
                  @click="selectCategory(null)"
                >
                  全部
                </button>
                <button
                  v-for="category in categories"
                  :key="category.categoryId"
                  type="button"
                  class="chip"
                  :class="{ 'is-active': activeCategory === Number(category.categoryId) }"
                  @click="selectCategory(category.categoryId)"
                >
                  {{ category.name }}
                  <em>{{ category.articleCount ?? 0 }}</em>
                </button>
              </div>
            </div>

            <div v-if="tags.length" class="filters__row">
              <span class="filters__label">标签</span>
              <div class="filters__chips">
                <button
                  v-for="tag in visibleTags"
                  :key="tag.tagId"
                  type="button"
                  class="chip"
                  :class="{ 'is-active': activeTag === Number(tag.tagId) }"
                  @click="selectTag(tag.tagId)"
                >
                  {{ tag.name }}
                </button>
                <button
                  v-if="tags.length > 12"
                  type="button"
                  class="chip chip--plain"
                  @click="tagExpanded = !tagExpanded"
                >
                  {{ tagExpanded ? '收起' : `更多 ${tags.length - 12} 个` }}
                </button>
              </div>
            </div>

            <div class="filters__search">
              <el-input
                v-model="searchInput"
                placeholder="输入关键词搜索文章标题或内容"
                clearable
                @keyup.enter="submitKeyword"
                @clear="submitKeyword"
              >
                <template #prefix>
                  <el-icon><Search /></el-icon>
                </template>
              </el-input>
              <el-button type="primary" @click="submitKeyword">搜索</el-button>
              <button
                v-if="hasFilters"
                type="button"
                class="filters__reset"
                @click="resetFilters"
              >
                清除筛选
              </button>
            </div>
          </div>

          <!-- 列表 -->
          <div v-if="loading" class="skeletons">
            <div v-for="index in 3" :key="index" class="skeleton-card">
              <div class="skeleton-card__cover"></div>
              <div class="skeleton-card__body">
                <div class="skeleton-line skeleton-line--sm"></div>
                <div class="skeleton-line skeleton-line--lg"></div>
                <div class="skeleton-line"></div>
                <div class="skeleton-line skeleton-line--md"></div>
              </div>
            </div>
          </div>

          <div v-else-if="displayArticles.length" class="posts__list">
            <ArticleCard
              v-for="article in displayArticles"
              :key="article.articleId"
              :article="article"
            />
            <p v-if="featuredOnPage" class="posts__hint">
              置顶文章已在上方展示
            </p>
          </div>

          <el-empty v-else description="暂无符合条件的文章">
            <el-button v-if="hasFilters" type="primary" plain @click="resetFilters">
              清除筛选条件
            </el-button>
          </el-empty>

          <div v-if="total > size" class="posts__pagination">
            <el-pagination
              background
              layout="prev, pager, next"
              :current-page="page"
              :page-size="size"
              :total="total"
              :pager-count="5"
              hide-on-single-page
              @current-change="changePage"
            />
          </div>
        </section>

        <aside class="sidebar">
          <div class="side-card side-profile">
            <span class="side-profile__avatar">博</span>
            <h3>个人博客</h3>
            <p>记录技术实践与生活随想，保持输入，也保持输出。</p>
            <div class="side-profile__stats">
              <div><strong>{{ formatNumber(total) }}</strong><span>文章</span></div>
              <div><strong>{{ categories.length }}</strong><span>分类</span></div>
              <div><strong>{{ tags.length }}</strong><span>标签</span></div>
            </div>
            <router-link to="/about" class="side-profile__link">
              关于本站<el-icon><ArrowRight /></el-icon>
            </router-link>
          </div>

          <div class="side-card">
            <div class="side-card__head">
              <h3>文章分类</h3>
              <router-link to="/archive">归档</router-link>
            </div>
            <ul class="side-categories">
              <li v-for="category in categories" :key="category.categoryId">
                <button type="button" @click="selectCategory(category.categoryId)">
                  <span class="side-categories__name">
                    <el-icon><Folder /></el-icon>{{ category.name }}
                  </span>
                  <span class="side-categories__count">{{ category.articleCount ?? 0 }}</span>
                </button>
              </li>
              <li v-if="!categories.length" class="side-empty">暂无分类</li>
            </ul>
          </div>

          <div class="side-card">
            <div class="side-card__head">
              <h3>热门标签</h3>
              <router-link to="/tags">全部</router-link>
            </div>
            <div class="side-tags">
              <button
                v-for="tag in hotTags"
                :key="tag.tagId"
                type="button"
                class="side-tag"
                @click="selectTag(tag.tagId)"
              >
                # {{ tag.name }}
              </button>
              <span v-if="!hotTags.length" class="side-empty">暂无标签</span>
            </div>
          </div>
        </aside>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ArticleCard from '@/components/ArticleCard.vue'
import { getArticles } from '@/api/article'
import { getCategories } from '@/api/category'
import { getTags } from '@/api/tag'
import { formatDate, formatNumber, stripHtml, truncate } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const size = 10
const loading = ref(false)
const articles = ref([])
const total = ref(0)
const page = ref(1)
const categories = ref([])
const tags = ref([])
const activeCategory = ref(null)
const activeTag = ref(null)
const keyword = ref('')
const searchInput = ref('')
const tagExpanded = ref(false)
const featureCoverError = ref(false)

const hasFilters = computed(
  () => Boolean(activeCategory.value || activeTag.value || keyword.value)
)

const featured = computed(() => {
  if (hasFilters.value || page.value !== 1) return null
  return articles.value.find((item) => Number(item.isTop) === 1) || null
})

watch(featured, () => {
  featureCoverError.value = false
})

const featuredOnPage = computed(() => Boolean(featured.value))

const displayArticles = computed(() => {
  if (!featured.value) return articles.value
  return articles.value.filter(
    (item) => Number(item.articleId) !== Number(featured.value.articleId)
  )
})

const featureSummary = computed(() => {
  if (!featured.value) return ''
  const text = featured.value.summary || stripHtml(featured.value.content)
  return truncate(text, 150) || '暂无摘要'
})

const visibleTags = computed(() => {
  if (tagExpanded.value) return tags.value
  return tags.value.slice(0, 12)
})

const hotTags = computed(() =>
  [...tags.value]
    .sort((a, b) => Number(b.articleCount || 0) - Number(a.articleCount || 0))
    .slice(0, 10)
)

const activeCategoryName = computed(() => {
  const item = categories.value.find((c) => Number(c.categoryId) === activeCategory.value)
  return item?.name || ''
})

const activeTagName = computed(() => {
  const item = tags.value.find((t) => Number(t.tagId) === activeTag.value)
  return item?.name || ''
})

const listTitle = computed(() => {
  if (keyword.value) return `搜索 “${keyword.value}”`
  if (activeTagName.value) return `标签 · ${activeTagName.value}`
  if (activeCategoryName.value) return `分类 · ${activeCategoryName.value}`
  return '最新文章'
})

async function loadMeta() {
  try {
    const [categoryList, tagList] = await Promise.all([getCategories(), getTags()])
    categories.value = Array.isArray(categoryList) ? categoryList : categoryList?.records || []
    tags.value = Array.isArray(tagList) ? tagList : tagList?.records || []
  } catch (error) {
    categories.value = []
    tags.value = []
  }
}

async function loadArticles() {
  loading.value = true
  const params = { page: page.value, size }
  if (activeCategory.value) params.categoryId = activeCategory.value
  if (activeTag.value) params.tagId = activeTag.value
  if (keyword.value) params.keyword = keyword.value
  try {
    const data = await getArticles(params)
    articles.value = Array.isArray(data?.records) ? data.records : []
    total.value = Number(data?.total || 0)
  } catch (error) {
    articles.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function syncQuery(query) {
  page.value = Math.max(1, Number(query.page) || 1)
  activeCategory.value = query.categoryId ? Number(query.categoryId) : null
  activeTag.value = query.tagId ? Number(query.tagId) : null
  keyword.value = typeof query.keyword === 'string' ? query.keyword.trim() : ''
  searchInput.value = keyword.value
}

watch(
  () => route.query,
  (query) => {
    syncQuery(query)
    loadArticles()
  },
  { immediate: true, deep: true }
)

onMounted(loadMeta)

function selectCategory(id) {
  const query = { ...route.query }
  delete query.page
  if (id && activeCategory.value === Number(id)) {
    delete query.categoryId
  } else if (id) {
    query.categoryId = id
  } else {
    delete query.categoryId
  }
  router.push({ path: '/', query })
}

function selectTag(id) {
  const query = { ...route.query }
  delete query.page
  if (activeTag.value === Number(id)) {
    delete query.tagId
  } else {
    query.tagId = id
  }
  router.push({ path: '/', query })
}

function submitKeyword() {
  const query = { ...route.query }
  delete query.page
  const value = searchInput.value.trim()
  if (value) {
    query.keyword = value
  } else {
    delete query.keyword
  }
  router.push({ path: '/', query })
}

function resetFilters() {
  searchInput.value = ''
  router.push({ path: '/' })
}

function changePage(nextPage) {
  const query = { ...route.query }
  if (nextPage > 1) {
    query.page = nextPage
  } else {
    delete query.page
  }
  router.push({ path: '/', query })
  window.scrollTo({ top: 0, behavior: 'smooth' })
}
</script>

<style scoped>
.home {
  animation: fade-in 0.35s ease;
}

@keyframes fade-in {
  from {
    opacity: 0;
    transform: translateY(6px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}

/* ---------- 置顶横幅 ---------- */
.feature {
  position: relative;
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(0, 1fr);
  overflow: hidden;
  min-height: 260px;
  margin-bottom: 26px;
  border-radius: 14px;
  background: linear-gradient(135deg, #24406f 0%, #2f5597 55%, #3d67a8 100%);
  box-shadow: 0 18px 44px rgba(27, 52, 98, 0.22);
}

.feature::after {
  content: '';
  position: absolute;
  top: -90px;
  right: 32%;
  width: 260px;
  height: 260px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 50%;
  pointer-events: none;
}

.feature__body {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  padding: 34px 36px;
}

.feature__badge {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 24px;
  padding: 0 10px;
  border: 1px solid rgba(255, 255, 255, 0.24);
  border-radius: 999px;
  font-size: 11.5px;
  font-weight: 500;
  letter-spacing: 0.5px;
  color: #eaf1fc;
  background: rgba(255, 255, 255, 0.1);
}

.feature__title {
  margin-top: 15px;
  font-size: 27px;
  font-weight: 700;
  line-height: 1.4;
  letter-spacing: -0.3px;
  color: #fff;
}

.feature__title a {
  display: -webkit-box;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.feature__title a:hover {
  color: #dbe7fa;
}

.feature__summary {
  display: -webkit-box;
  overflow: hidden;
  margin-top: 10px;
  max-width: 560px;
  font-size: 13.5px;
  line-height: 1.8;
  color: rgba(255, 255, 255, 0.74);
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.feature__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin-top: 16px;
  font-size: 12.5px;
  color: rgba(255, 255, 255, 0.62);
}

.feature__meta span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.feature__more {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  margin-top: auto;
  padding-top: 18px;
  font-size: 13.5px;
  font-weight: 600;
  color: #fff;
}

.feature__more .el-icon {
  transition: transform 0.2s ease;
}

.feature__more:hover .el-icon {
  transform: translateX(3px);
}

.feature__cover {
  position: relative;
  overflow: hidden;
  min-height: 240px;
}

.feature__cover::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(90deg, rgba(36, 64, 111, 0.55) 0%, transparent 55%);
}

.feature__cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.feature__cover.is-placeholder {
  display: grid;
  place-items: center;
  background:
    radial-gradient(90% 90% at 80% 10%, rgba(255, 255, 255, 0.16), transparent 60%),
    repeating-linear-gradient(
      135deg,
      rgba(255, 255, 255, 0.05) 0px,
      rgba(255, 255, 255, 0.05) 1px,
      transparent 1px,
      transparent 14px
    );
}

.feature__cover-text {
  position: relative;
  z-index: 1;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 6px;
  color: rgba(255, 255, 255, 0.35);
  writing-mode: vertical-rl;
}

/* ---------- 站点介绍 ---------- */
.intro {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 32px;
  margin-bottom: 26px;
  padding: 38px 40px;
  border: 1px solid var(--border);
  border-radius: 14px;
  background:
    radial-gradient(700px 300px at 100% 0%, #e9f0fa 0%, transparent 60%),
    #fff;
  box-shadow: var(--shadow-xs);
}

.intro__main {
  max-width: 640px;
}

.intro__eyebrow {
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 2.4px;
  color: var(--brand-600);
}

.intro__title {
  margin-top: 10px;
  font-size: 30px;
  font-weight: 700;
  letter-spacing: -0.5px;
  color: #16233b;
}

.intro__desc {
  margin-top: 12px;
  font-size: 14px;
  line-height: 1.9;
  color: var(--text-2);
}

.intro__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 20px;
}

.intro__stats {
  display: flex;
  gap: 36px;
  padding-left: 8px;
}

.intro__stat {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.intro__stat strong {
  font-size: 27px;
  font-weight: 700;
  line-height: 1.2;
  color: var(--brand);
  font-variant-numeric: tabular-nums;
}

.intro__stat span {
  font-size: 12px;
  color: var(--text-3);
}

/* ---------- 主区域布局 ---------- */
.home__grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 308px;
  align-items: start;
  gap: 26px;
}

.posts {
  min-width: 0;
}

.posts__head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.posts__count {
  font-size: 12.5px;
  color: var(--text-3);
}

/* ---------- 筛选 ---------- */
.filters {
  margin-bottom: 16px;
  padding: 16px 18px 14px;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  background: #fff;
  box-shadow: var(--shadow-xs);
}

.filters__row {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 7px 0;
}

.filters__row + .filters__row {
  border-top: 1px dashed #edf0f6;
}

.filters__label {
  flex: none;
  width: 30px;
  padding-top: 5px;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--text-3);
}

.filters__chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.chip--plain {
  border-style: dashed;
  color: var(--text-3);
}

.filters__search {
  display: flex;
  align-items: center;
  gap: 9px;
  margin-top: 12px;
  padding-top: 13px;
  border-top: 1px solid #f0f2f7;
}

.filters__search .el-input {
  flex: 1;
  max-width: 360px;
}

.filters__search .el-button {
  flex: none;
}

.filters__reset {
  font-size: 12.5px;
  color: var(--text-3);
  white-space: nowrap;
}

.filters__reset:hover {
  color: var(--brand);
}

/* ---------- 文章列表 ---------- */
.posts__list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.posts__hint {
  margin-top: 2px;
  font-size: 12px;
  text-align: center;
  color: var(--text-3);
}

.posts__pagination {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}

/* ---------- 骨架屏 ---------- */
.skeletons {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.skeleton-card {
  display: flex;
  overflow: hidden;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  background: #fff;
}

.skeleton-card__cover {
  flex: none;
  width: 240px;
  min-height: 176px;
  background: #eef2f7;
  animation: shimmer 1.4s infinite linear;
}

.skeleton-card__body {
  flex: 1;
  padding: 22px 24px;
}

.skeleton-line {
  height: 12px;
  margin-bottom: 13px;
  border-radius: 6px;
  background: #eef2f7;
  animation: shimmer 1.4s infinite linear;
}

.skeleton-line--sm {
  width: 22%;
  height: 10px;
}

.skeleton-line--lg {
  width: 68%;
  height: 20px;
}

.skeleton-line--md {
  width: 45%;
}

@keyframes shimmer {
  0% {
    opacity: 0.65;
  }
  50% {
    opacity: 1;
  }
  100% {
    opacity: 0.65;
  }
}

/* ---------- 侧栏 ---------- */
.sidebar {
  position: sticky;
  top: calc(var(--header-height) + 22px);
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.side-card {
  padding: 20px;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  background: #fff;
  box-shadow: var(--shadow-xs);
}

.side-profile {
  text-align: center;
  background:
    radial-gradient(380px 180px at 50% -30%, #e8f0fb 0%, transparent 70%),
    #fff;
}

.side-profile__avatar {
  display: grid;
  width: 58px;
  height: 58px;
  margin: 4px auto 0;
  place-items: center;
  border-radius: 50%;
  font-size: 23px;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(135deg, #2f5597, #537fc4);
  box-shadow: 0 8px 20px rgba(47, 85, 151, 0.28);
}

.side-profile h3 {
  margin-top: 12px;
  font-size: 16px;
  font-weight: 700;
}

.side-profile p {
  margin-top: 7px;
  font-size: 12.5px;
  line-height: 1.8;
  color: var(--text-3);
}

.side-profile__stats {
  display: flex;
  justify-content: space-around;
  margin-top: 16px;
  padding: 13px 0;
  border-top: 1px solid #f0f3f8;
  border-bottom: 1px solid #f0f3f8;
}

.side-profile__stats div {
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.side-profile__stats strong {
  font-size: 17px;
  font-weight: 700;
  color: var(--text);
  font-variant-numeric: tabular-nums;
}

.side-profile__stats span {
  font-size: 11.5px;
  color: var(--text-3);
}

.side-profile__link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin-top: 14px;
  font-size: 12.5px;
  font-weight: 500;
  color: var(--brand);
}

.side-profile__link:hover {
  gap: 7px;
}

.side-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.side-card__head h3 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14.5px;
  font-weight: 700;
}

.side-card__head h3::before {
  content: '';
  width: 3px;
  height: 14px;
  border-radius: 3px;
  background: var(--brand);
}

.side-card__head a {
  font-size: 12px;
  color: var(--text-3);
}

.side-card__head a:hover {
  color: var(--brand);
}

.side-categories li + li {
  border-top: 1px dashed #f0f2f7;
}

.side-categories button {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  padding: 8px 0;
  font-size: 13px;
  color: var(--text-2);
  transition: color 0.18s ease;
}

.side-categories button:hover {
  color: var(--brand);
}

.side-categories__name {
  display: inline-flex;
  align-items: center;
  gap: 7px;
}

.side-categories__name .el-icon {
  font-size: 13px;
  color: #9db0ca;
}

.side-categories__count {
  min-width: 24px;
  padding: 0 7px;
  border-radius: 999px;
  font-size: 11px;
  line-height: 18px;
  text-align: center;
  color: var(--text-3);
  background: #f4f6fa;
}

.side-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.side-tag {
  padding: 4px 10px;
  border: 1px solid #edf0f6;
  border-radius: 6px;
  font-size: 12px;
  color: var(--text-2);
  background: #fafbfd;
  transition: all 0.18s ease;
}

.side-tag:hover {
  color: var(--brand);
  border-color: #cbd9ec;
  background: var(--brand-50);
}

.side-empty {
  font-size: 12.5px;
  color: var(--text-3);
}

/* ---------- 响应式 ---------- */
@media (max-width: 1024px) {
  .home__grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .sidebar {
    display: none;
  }
}

@media (max-width: 860px) {
  .feature {
    grid-template-columns: minmax(0, 1fr);
  }

  .feature__cover {
    display: none;
  }

  .feature__body {
    padding: 26px 24px;
  }

  .feature__title {
    font-size: 22px;
  }

  .intro {
    padding: 28px 24px;
  }

  .intro__title {
    font-size: 25px;
  }

  .intro__stats {
    width: 100%;
    justify-content: space-between;
    gap: 16px;
    padding: 18px 0 0;
    border-top: 1px solid #f0f3f8;
  }

  .skeleton-card__cover {
    width: 180px;
  }
}

@media (max-width: 640px) {
  .feature__title {
    font-size: 20px;
  }

  .intro__title {
    font-size: 22px;
  }

  .filters {
    padding: 14px;
  }

  .filters__row {
    flex-direction: column;
    gap: 7px;
  }

  .filters__label {
    width: auto;
    padding-top: 0;
  }

  .filters__search {
    flex-wrap: wrap;
  }

  .filters__search .el-input {
    flex: 1 1 100%;
    max-width: none;
  }

  .skeleton-card {
    flex-direction: column;
  }

  .skeleton-card__cover {
    width: 100%;
    min-height: 150px;
  }
}
</style>
