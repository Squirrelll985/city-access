<template>
  <article class="post-card">
    <router-link
      :to="`/article/${article.articleId}`"
      class="post-card__cover"
      :class="{ 'is-placeholder': !hasCover }"
      :aria-label="article.title"
    >
      <img
        v-if="hasCover"
        :src="article.coverImage"
        :alt="article.title"
        loading="lazy"
        @error="coverError = true"
      />
      <span v-else class="post-card__cover-fallback">
        <span>{{ coverInitial }}</span>
      </span>
      <span v-if="isTop" class="post-card__top">
        <el-icon><Top /></el-icon>置顶
      </span>
    </router-link>

    <div class="post-card__body">
      <div class="post-card__kicker">
        <router-link
          v-if="article.categoryId"
          class="post-card__category"
          :to="{ path: '/', query: { categoryId: article.categoryId } }"
        >
          {{ article.categoryName || '未分类' }}
        </router-link>
        <span v-else class="post-card__category">未分类</span>
        <span v-if="article.publishTime" class="post-card__date">
          {{ formatDate(article.publishTime) }}
        </span>
      </div>

      <h2 class="post-card__title">
        <router-link :to="`/article/${article.articleId}`">{{ article.title }}</router-link>
      </h2>

      <p class="post-card__summary">{{ summary }}</p>

      <div class="post-card__footer">
        <div class="post-card__meta">
          <span v-if="article.authorName">
            <el-icon><User /></el-icon>{{ article.authorName }}
          </span>
          <span>
            <el-icon><View /></el-icon>{{ formatNumber(article.viewCount) }}
          </span>
          <span>
            <el-icon><Star /></el-icon>{{ formatNumber(article.likeCount) }}
          </span>
          <span>
            <el-icon><ChatDotRound /></el-icon>{{ formatNumber(article.commentCount) }}
          </span>
        </div>
        <div v-if="tagNames.length" class="post-card__tags">
          <span v-for="tag in tagNames" :key="tag" class="post-card__tag">#{{ tag }}</span>
        </div>
      </div>
    </div>
  </article>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import {
  formatDate,
  formatNumber,
  stripHtml,
  truncate
} from '@/utils/format'

const props = defineProps({
  article: {
    type: Object,
    required: true
  }
})

const coverError = ref(false)

watch(
  () => props.article.coverImage,
  () => {
    coverError.value = false
  }
)

const isTop = computed(() => Number(props.article.isTop) === 1)

const hasCover = computed(() => Boolean(props.article.coverImage) && !coverError.value)

const coverInitial = computed(() => {
  const name = props.article.categoryName || props.article.title || '博'
  return String(name).trim().slice(0, 1)
})

const summary = computed(() => {
  const text = props.article.summary || stripHtml(props.article.content)
  return truncate(text, 130) || '暂无摘要'
})

const tagNames = computed(() => {
  const tags = Array.isArray(props.article.tags) ? props.article.tags : []
  return tags
    .map((tag) => (typeof tag === 'string' ? tag : tag?.name || tag?.tagName))
    .filter(Boolean)
    .slice(0, 3)
})
</script>

<style scoped>
.post-card {
  display: flex;
  overflow: hidden;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow-xs);
  transition: transform 0.22s ease, box-shadow 0.22s ease, border-color 0.22s ease;
}

.post-card:hover {
  border-color: #d3deee;
  box-shadow: 0 12px 30px rgba(24, 39, 75, 0.08);
  transform: translateY(-2px);
}

.post-card__cover {
  position: relative;
  flex: none;
  width: 240px;
  min-height: 176px;
  overflow: hidden;
  background: #eef2f8;
}

.post-card__cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.post-card:hover .post-card__cover img {
  transform: scale(1.04);
}

.post-card__cover.is-placeholder {
  background:
    radial-gradient(120% 120% at 0% 0%, rgba(255, 255, 255, 0.45), transparent 55%),
    linear-gradient(140deg, #dfe9f6 0%, #eaf1fa 52%, #d8e5f4 100%);
}

.post-card__cover-fallback {
  display: grid;
  height: 100%;
  min-height: 176px;
  place-items: center;
}

.post-card__cover-fallback span {
  display: grid;
  width: 64px;
  height: 64px;
  place-items: center;
  border-radius: 16px;
  font-size: 27px;
  font-weight: 700;
  color: rgba(47, 85, 151, 0.55);
  background: rgba(255, 255, 255, 0.62);
  box-shadow: 0 8px 20px rgba(47, 85, 151, 0.08);
}

.post-card__top {
  position: absolute;
  top: 10px;
  left: 10px;
  display: inline-flex;
  align-items: center;
  gap: 3px;
  height: 24px;
  padding: 0 9px;
  border-radius: 5px;
  font-size: 11.5px;
  font-weight: 600;
  color: #fff;
  background: rgba(47, 85, 151, 0.92);
  backdrop-filter: blur(3px);
}

.post-card__top .el-icon {
  font-size: 11px;
}

.post-card__body {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
  padding: 20px 24px 18px;
}

.post-card__kicker {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 12px;
  color: var(--text-3);
}

.post-card__category {
  display: inline-flex;
  align-items: center;
  height: 23px;
  padding: 0 9px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
  color: var(--brand);
  background: var(--brand-100);
  transition: all 0.18s ease;
}

a.post-card__category:hover {
  color: #fff;
  background: var(--brand);
}

.post-card__date {
  font-size: 12px;
  color: var(--text-3);
}

.post-card__title {
  margin-top: 11px;
  font-size: 19.5px;
  font-weight: 700;
  line-height: 1.45;
  letter-spacing: -0.2px;
}

.post-card__title a {
  display: -webkit-box;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  transition: color 0.18s ease;
}

.post-card__title a:hover {
  color: var(--brand);
}

.post-card__summary {
  display: -webkit-box;
  overflow: hidden;
  margin-top: 8px;
  font-size: 13.5px;
  line-height: 1.75;
  color: #657287;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.post-card__footer {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px 16px;
  margin-top: auto;
  padding-top: 14px;
}

.post-card__meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 14px;
  font-size: 12px;
  color: var(--text-3);
}

.post-card__meta span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.post-card__meta .el-icon {
  font-size: 13px;
}

.post-card__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.post-card__tag {
  font-size: 11.5px;
  color: #8a94a6;
  white-space: nowrap;
}

.post-card__tag:hover {
  color: var(--brand);
}

@media (max-width: 860px) {
  .post-card__cover {
    width: 200px;
  }

  .post-card__body {
    padding: 17px 18px 15px;
  }

  .post-card__title {
    font-size: 18px;
  }
}

@media (max-width: 640px) {
  .post-card {
    flex-direction: column;
  }

  .post-card__cover {
    width: 100%;
    min-height: 168px;
    max-height: 190px;
  }

  .post-card__cover-fallback {
    min-height: 168px;
  }

  .post-card__body {
    padding: 16px 17px 15px;
  }

  .post-card__title {
    margin-top: 9px;
    font-size: 17.5px;
  }

  .post-card__tags {
    display: none;
  }
}
</style>
