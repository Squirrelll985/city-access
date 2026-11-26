<template>
  <div class="tags-page">
    <div class="container">
      <section class="tags-hero">
        <div>
          <span class="tags-hero__eyebrow">TAGS</span>
          <h1>标签云</h1>
          <p>
            共 <strong>{{ tags.length }}</strong> 个标签，按文章数量排序。
            点击任意标签，即可查看该标签下的全部文章。
          </p>
        </div>
        <div class="tags-hero__stat">
          <strong>{{ totalArticles }}</strong>
          <span>篇文章被标记</span>
        </div>
      </section>

      <div v-if="loading" class="tags-loading panel">
        <div v-for="index in 12" :key="index" class="tags-loading__item"></div>
      </div>

      <template v-else-if="tags.length">
        <section class="cloud-panel">
          <div class="cloud">
            <button
              v-for="(tag, index) in sortedTags"
              :key="tag.tagId"
              type="button"
              class="cloud__tag"
              :class="`cloud__tag--${index % 4}`"
              :style="{ fontSize: `${tagFontSize(tag)}px` }"
              @click="openTag(tag)"
            >
              <span class="cloud__hash">#</span>{{ tag.name }}
              <em>{{ tag.articleCount ?? 0 }}</em>
            </button>
          </div>
          <p class="cloud-panel__hint">
            标签字号与文章数量相关，字号越大表示该标签下的文章越多。
          </p>
        </section>

        <section class="all-tags">
          <div class="all-tags__head">
            <h2 class="section-title">全部标签</h2>
            <span class="muted">点击标签查看相关文章</span>
          </div>
          <div class="tag-grid">
            <button
              v-for="tag in sortedTags"
              :key="tag.tagId"
              type="button"
              class="tag-card"
              @click="openTag(tag)"
            >
              <span class="tag-card__icon">#</span>
              <span class="tag-card__main">
                <strong>{{ tag.name }}</strong>
                <small>{{ tag.articleCount ?? 0 }} 篇文章</small>
              </span>
              <el-icon class="tag-card__arrow"><ArrowRight /></el-icon>
            </button>
          </div>
        </section>
      </template>

      <el-empty v-else description="还没有创建任何标签">
        <el-button type="primary" @click="router.push('/')">返回首页</el-button>
      </el-empty>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getTags } from '@/api/tag'

const router = useRouter()
const loading = ref(true)
const tags = ref([])

const sortedTags = computed(() =>
  [...tags.value].sort(
    (a, b) => Number(b.articleCount || 0) - Number(a.articleCount || 0)
  )
)

const totalArticles = computed(() =>
  sortedTags.value.reduce((sum, tag) => sum + Number(tag.articleCount || 0), 0)
)

const maxCount = computed(() =>
  Math.max(1, ...sortedTags.value.map((tag) => Number(tag.articleCount || 0)))
)

const minCount = computed(() => {
  const counts = sortedTags.value.map((tag) => Number(tag.articleCount || 0))
  return counts.length ? Math.min(...counts) : 0
})

function tagFontSize(tag) {
  const count = Number(tag.articleCount || 0)
  if (maxCount.value === minCount.value) return 18
  const ratio = (count - minCount.value) / (maxCount.value - minCount.value)
  return Math.round(14 + ratio * 12)
}

function openTag(tag) {
  router.push({ path: '/', query: { tagId: tag.tagId } })
}

onMounted(async () => {
  try {
    const data = await getTags()
    tags.value = Array.isArray(data) ? data : data?.records || []
  } catch (error) {
    tags.value = []
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.tags-page {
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

.tags-hero {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: 22px;
  margin-bottom: 22px;
  padding: 34px 36px;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  background:
    radial-gradient(560px 240px at 100% 0%, #e9f0fb 0%, transparent 62%),
    #fff;
  box-shadow: var(--shadow-xs);
}

.tags-hero__eyebrow {
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 2.6px;
  color: var(--brand-600);
}

.tags-hero h1 {
  margin-top: 8px;
  font-size: 30px;
  font-weight: 700;
  letter-spacing: -0.5px;
}

.tags-hero p {
  margin-top: 10px;
  max-width: 560px;
  font-size: 13.5px;
  line-height: 1.85;
  color: var(--text-3);
}

.tags-hero p strong {
  font-weight: 600;
  color: var(--brand);
}

.tags-hero__stat {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 2px;
}

.tags-hero__stat strong {
  font-size: 34px;
  font-weight: 700;
  line-height: 1.1;
  color: var(--brand);
  font-variant-numeric: tabular-nums;
}

.tags-hero__stat span {
  font-size: 12px;
  color: var(--text-3);
}

/* ---------- 标签云 ---------- */
.cloud-panel {
  padding: 38px 40px 26px;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow-xs);
}

.cloud {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 12px 20px;
  min-height: 140px;
}

.cloud__tag {
  display: inline-flex;
  align-items: baseline;
  gap: 3px;
  padding: 6px 12px;
  border-radius: 8px;
  font-weight: 500;
  line-height: 1.3;
  transition: all 0.18s ease;
}

.cloud__tag--0 {
  color: #2f5597;
}
.cloud__tag--1 {
  color: #3d6ba8;
}
.cloud__tag--2 {
  color: #557191;
}
.cloud__tag--3 {
  color: #6a7f9d;
}

.cloud__tag:hover {
  background: var(--brand-50);
  transform: translateY(-2px);
}

.cloud__hash {
  font-size: 0.8em;
  opacity: 0.5;
}

.cloud__tag em {
  margin-left: 5px;
  font-style: normal;
  font-size: 10.5px;
  color: var(--text-3);
  vertical-align: super;
}

.cloud-panel__hint {
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px dashed #eef1f6;
  font-size: 12px;
  text-align: center;
  color: var(--text-3);
}

/* ---------- 全部标签 ---------- */
.all-tags {
  margin-top: 28px;
}

.all-tags__head {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 14px;
}

.all-tags__head .muted {
  font-size: 12.5px;
}

.tag-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.tag-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 15px 16px;
  text-align: left;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow-xs);
  transition: all 0.2s ease;
}

.tag-card:hover {
  border-color: #c7d6ea;
  box-shadow: 0 10px 24px rgba(24, 39, 75, 0.07);
  transform: translateY(-2px);
}

.tag-card__icon {
  display: grid;
  flex: none;
  width: 36px;
  height: 36px;
  place-items: center;
  border-radius: 9px;
  font-size: 16px;
  font-weight: 700;
  color: var(--brand);
  background: var(--brand-100);
}

.tag-card__main {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
}

.tag-card__main strong {
  overflow: hidden;
  font-size: 14px;
  font-weight: 600;
  color: var(--text);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.tag-card__main small {
  font-size: 11.5px;
  color: var(--text-3);
}

.tag-card__arrow {
  flex: none;
  font-size: 13px;
  color: #c1cbd9;
  transition: all 0.2s ease;
}

.tag-card:hover .tag-card__arrow {
  color: var(--brand);
  transform: translateX(2px);
}

/* ---------- 加载态 ---------- */
.tags-loading {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 16px;
  padding: 46px;
}

.tags-loading__item {
  width: 80px;
  height: 28px;
  border-radius: 6px;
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

@media (max-width: 900px) {
  .tag-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .tags-hero {
    padding: 24px 22px;
  }

  .tags-hero h1 {
    font-size: 25px;
  }

  .tags-hero__stat {
    align-items: flex-start;
  }

  .cloud-panel {
    padding: 26px 20px 20px;
  }

  .cloud {
    gap: 8px 12px;
  }

  .tag-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
