<template>
  <div class="archive-page">
    <div class="container">
      <section class="archive-hero">
        <div>
          <span class="archive-hero__eyebrow">ARCHIVE</span>
          <h1>文章归档</h1>
          <p>
            目前共收录 <strong>{{ total }}</strong> 篇文章，跨越
            <strong>{{ groups.length }}</strong> 个年份。按时间顺序排列，方便回看。
          </p>
        </div>
        <div v-if="years.length" class="archive-hero__years">
          <a v-for="year in years" :key="year" :href="`#year-${year}`" class="year-chip">
            {{ year }}
          </a>
        </div>
      </section>

      <div v-if="loading" class="archive-loading">
        <div v-for="index in 3" :key="index" class="archive-loading__row">
          <span class="archive-loading__year"></span>
          <div class="archive-loading__lines">
            <div v-for="line in 3" :key="line"></div>
          </div>
        </div>
      </div>

      <div v-else-if="groups.length" class="timeline">
        <section
          v-for="group in groups"
          :id="`year-${group.year}`"
          :key="group.year"
          class="year-group"
        >
          <div class="year-head">
            <h2>{{ group.year }}</h2>
            <span>{{ group.count }} 篇</span>
          </div>
          <div class="year-body">
            <div v-for="month in group.months" :key="month.month" class="month-group">
              <div class="month-head">
                <span class="month-head__dot"></span>
                <strong>{{ month.month ? `${month.month} 月` : '日期未知' }}</strong>
                <em>{{ month.articles.length }} 篇</em>
              </div>
              <ul class="archive-list">
                <li v-for="article in month.articles" :key="article.articleId">
                  <time>{{ formatMonthDay(article.publishTime) }}</time>
                  <router-link
                    :to="`/article/${article.articleId}`"
                    class="archive-list__title"
                  >
                    {{ article.title }}
                  </router-link>
                  <span v-if="article.categoryName" class="archive-list__category">
                    {{ article.categoryName }}
                  </span>
                  <span class="archive-list__views">
                    <el-icon><View /></el-icon>{{ formatNumber(article.viewCount) }}
                  </span>
                </li>
              </ul>
            </div>
          </div>
        </section>
      </div>

      <el-empty v-else description="还没有发布任何文章">
        <el-button type="primary" @click="router.push('/')">返回首页</el-button>
      </el-empty>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getArticles } from '@/api/article'
import { formatMonthDay, formatNumber, parseDate } from '@/utils/format'

const router = useRouter()
const loading = ref(true)
const articles = ref([])

const total = computed(() => articles.value.length)

const groups = computed(() => {
  const yearMap = new Map()
  articles.value.forEach((article) => {
    const date = parseDate(article.publishTime)
    const year = date ? date.getFullYear() : '未知'
    const month = date ? date.getMonth() + 1 : 0
    if (!yearMap.has(year)) {
      yearMap.set(year, { year, count: 0, months: new Map() })
    }
    const yearGroup = yearMap.get(year)
    yearGroup.count += 1
    if (!yearGroup.months.has(month)) {
      yearGroup.months.set(month, { month, articles: [] })
    }
    yearGroup.months.get(month).articles.push(article)
  })

  return Array.from(yearMap.values())
    .sort((a, b) => Number(b.year) - Number(a.year))
    .map((group) => ({
      ...group,
      months: Array.from(group.months.values()).sort((a, b) => b.month - a.month)
    }))
})

const years = computed(() => groups.value.map((group) => group.year))

onMounted(async () => {
  try {
    const data = await getArticles({ page: 1, size: 200 })
    const records = Array.isArray(data?.records) ? data.records : []
    articles.value = [...records].sort((a, b) => {
      const dateA = parseDate(a.publishTime)?.getTime() || 0
      const dateB = parseDate(b.publishTime)?.getTime() || 0
      return dateB - dateA
    })
  } catch (error) {
    articles.value = []
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.archive-page {
  animation: fade-in 0.3s ease;
}

@keyframes fade-in {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

.archive-hero {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 26px;
  padding: 34px 36px;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  background:
    radial-gradient(560px 240px at 100% 0%, #e9f0fb 0%, transparent 62%),
    #fff;
  box-shadow: var(--shadow-xs);
}

.archive-hero__eyebrow {
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 2.6px;
  color: var(--brand-600);
}

.archive-hero h1 {
  margin-top: 8px;
  font-size: 30px;
  font-weight: 700;
  letter-spacing: -0.5px;
}

.archive-hero p {
  margin-top: 10px;
  max-width: 560px;
  font-size: 13.5px;
  line-height: 1.85;
  color: var(--text-3);
}

.archive-hero p strong {
  font-weight: 600;
  color: var(--brand);
}

.archive-hero__years {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.year-chip {
  padding: 5px 13px;
  border: 1px solid var(--border);
  border-radius: 999px;
  font-size: 12.5px;
  color: var(--text-2);
  background: #fff;
  transition: all 0.18s ease;
}

.year-chip:hover {
  color: #fff;
  border-color: var(--brand);
  background: var(--brand);
}

/* ---------- 时间轴 ---------- */
.timeline {
  position: relative;
  padding: 6px 0 10px 0;
}

.timeline::before {
  content: '';
  position: absolute;
  top: 18px;
  bottom: 14px;
  left: 84px;
  width: 2px;
  background: linear-gradient(180deg, #dbe5f2 0%, #eef2f8 100%);
}

.year-group {
  position: relative;
  display: grid;
  grid-template-columns: 84px minmax(0, 1fr);
  gap: 26px;
  padding-bottom: 30px;
}

.year-head {
  position: sticky;
  top: calc(var(--header-height) + 20px);
  align-self: start;
  padding-top: 2px;
  text-align: right;
}

.year-head h2 {
  font-size: 24px;
  font-weight: 700;
  line-height: 1.1;
  color: var(--brand);
  font-variant-numeric: tabular-nums;
}

.year-head span {
  display: block;
  margin-top: 4px;
  font-size: 11.5px;
  color: var(--text-3);
}

.year-body {
  position: relative;
  padding-left: 26px;
}

.year-body::before {
  content: '';
  position: absolute;
  top: 7px;
  left: -5px;
  width: 10px;
  height: 10px;
  border: 2px solid #fff;
  border-radius: 50%;
  background: var(--brand);
  box-shadow: 0 0 0 3px #dbe6f5;
}

.month-group {
  padding: 16px 20px 18px;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow-xs);
}

.month-group + .month-group {
  margin-top: 14px;
}

.month-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.month-head__dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #b9c9e2;
}

.month-head strong {
  font-size: 14.5px;
  font-weight: 700;
  color: var(--text);
}

.month-head em {
  font-style: normal;
  font-size: 11.5px;
  color: var(--text-3);
}

.archive-list li {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 9px 0;
  border-top: 1px dashed #f0f3f8;
  font-size: 13.5px;
}

.archive-list li:first-child {
  border-top: 0;
}

.archive-list time {
  flex: none;
  font-size: 12px;
  color: var(--text-3);
  font-variant-numeric: tabular-nums;
}

.archive-list__title {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  font-weight: 500;
  color: #33415a;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color 0.18s ease;
}

.archive-list__title:hover {
  color: var(--brand);
}

.archive-list__category {
  flex: none;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 11px;
  color: var(--brand-600);
  background: var(--brand-50);
}

.archive-list__views {
  display: inline-flex;
  flex: none;
  align-items: center;
  gap: 3px;
  font-size: 11.5px;
  color: var(--text-3);
  font-variant-numeric: tabular-nums;
}

/* ---------- 加载态 ---------- */
.archive-loading {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.archive-loading__row {
  display: flex;
  gap: 30px;
}

.archive-loading__row span,
.archive-loading__lines div {
  border-radius: 6px;
  background: #eef2f7;
  animation: pulse 1.4s infinite;
}

.archive-loading__year {
  width: 54px;
  height: 26px;
}

.archive-loading__lines {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.archive-loading__lines div {
  height: 64px;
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

@media (max-width: 768px) {
  .archive-hero {
    padding: 24px 22px;
  }

  .archive-hero h1 {
    font-size: 25px;
  }

  .timeline::before {
    left: 50px;
  }

  .year-group {
    grid-template-columns: 50px minmax(0, 1fr);
    gap: 16px;
  }

  .year-head h2 {
    font-size: 20px;
  }

  .year-body {
    padding-left: 18px;
  }

  .month-group {
    padding: 14px 14px 16px;
  }

  .archive-list li {
    gap: 9px;
  }

  .archive-list__category {
    display: none;
  }
}

@media (max-width: 480px) {
  .archive-list__views {
    display: none;
  }
}
</style>
