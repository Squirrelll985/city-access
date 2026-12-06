<template>
  <div class="page-container">
    <div
      v-motion
      :initial="{ opacity: 0, y: -20 }"
      :enter="{ opacity: 1, y: 0, transition: { duration: 500 } }"
      class="flex flex-col lg:flex-row lg:items-center justify-between gap-4 mb-6"
    >
      <div>
        <h1 class="text-2xl font-bold gradient-text">校园论坛</h1>
        <p class="text-gray-500 dark:text-gray-400 mt-1">分享观点，交流思想</p>
      </div>
      <div class="flex flex-wrap items-center gap-3">
        <el-input
          v-model="keyword"
          placeholder="搜索帖子..."
          :prefix-icon="Search"
          clearable
          class="!w-48"
          @clear="loadData"
          @keyup.enter="loadData"
        />
        <el-button type="primary" :icon="EditPen" @click="router.push('/forum/create')">发布帖子</el-button>
      </div>
    </div>

    <div class="flex flex-wrap gap-2 mb-6">
      <el-check-tag :checked="!categoryId" class="!rounded-full" @change="selectCategory(undefined)">全部</el-check-tag>
      <el-check-tag
        v-for="cat in categories"
        :key="cat.id"
        :checked="categoryId === cat.id"
        class="!rounded-full"
        @change="selectCategory(cat.id)"
      >
        {{ cat.categoryName }}
      </el-check-tag>
    </div>

    <div v-loading="loading">
      <div v-if="posts.length" class="space-y-4">
        <div
          v-for="(post, i) in posts"
          :key="post.id"
          v-motion
          :initial="{ opacity: 0, y: 15 }"
          :enter="{ opacity: 1, y: 0, transition: { delay: i * 50, duration: 350 } }"
          class="post-card glass-card p-5 cursor-pointer hover:shadow-md transition-all group"
          @click="router.push(`/forum/${post.id}`)"
        >
          <div class="flex gap-4">
            <el-avatar :size="48" :src="post.authorAvatar" class="flex-shrink-0" />
            <div class="flex-1 min-w-0">
              <div class="flex items-start justify-between gap-2">
                <div>
                  <div class="flex items-center gap-2 flex-wrap">
                    <el-tag v-if="post.isTop" type="danger" size="small" effect="dark">置顶</el-tag>
                    <el-tag size="small" effect="plain">{{ post.categoryName }}</el-tag>
                    <h3 class="font-semibold text-lg group-hover:text-indigo-500 transition-colors">{{ post.title }}</h3>
                  </div>
                  <p class="text-sm text-gray-500 dark:text-gray-400 mt-1 line-clamp-2">{{ post.summary || post.content?.substring(0, 120) }}</p>
                </div>
                <img v-if="post.coverImage" :src="post.coverImage" class="w-24 h-16 rounded-lg object-cover flex-shrink-0 hidden sm:block" alt="" />
              </div>
              <div class="flex items-center gap-4 mt-3 text-xs text-gray-400">
                <span>{{ post.authorName }}</span>
                <span>{{ formatTime(post.createTime) }}</span>
                <span class="flex items-center gap-1"><el-icon><View /></el-icon>{{ formatNumber(post.viewCount) }}</span>
                <span class="flex items-center gap-1"><el-icon><ChatDotRound /></el-icon>{{ post.commentCount }}</span>
                <span class="flex items-center gap-1"><el-icon><Star /></el-icon>{{ post.likeCount }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
      <el-empty v-else-if="!loading" description="暂无帖子，来发布第一篇吧" class="glass-card py-16" />
    </div>

    <div v-if="total > pageSize" class="flex justify-center mt-6">
      <el-pagination
        v-model:current-page="page"
        :page-size="pageSize"
        :total="total"
        layout="prev, pager, next"
        background
        @current-change="loadData"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Search, EditPen, View, ChatDotRound, Star } from '@element-plus/icons-vue'
import { getPosts, getCategories } from '@/api/post'
import { formatTime, formatNumber } from '@/utils/format'
import type { Post, ForumCategory } from '@/types'

const router = useRouter()
const loading = ref(false)
const posts = ref<Post[]>([])
const categories = ref<ForumCategory[]>([])
const keyword = ref('')
const categoryId = ref<number | undefined>()
const page = ref(1)
const pageSize = 10
const total = ref(0)

function selectCategory(id: number | undefined) {
  categoryId.value = id
  page.value = 1
  loadData()
}

async function loadCategories() {
  const res = await getCategories()
  categories.value = res.data
}

async function loadData() {
  loading.value = true
  try {
    const res = await getPosts({
      current: page.value,
      size: pageSize,
      keyword: keyword.value || undefined,
      categoryId: categoryId.value,
    })
    posts.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  await loadCategories()
  await loadData()
})
</script>

<style scoped>
.line-clamp-2 {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
</style>
