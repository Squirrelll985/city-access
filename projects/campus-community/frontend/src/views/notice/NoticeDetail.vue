<template>
  <div class="page-container" v-loading="loading">
    <el-button :icon="ArrowLeft" class="mb-4" @click="router.back()">返回列表</el-button>

    <div
      v-if="notice"
      v-motion
      :initial="{ opacity: 0, y: 20 }"
      :enter="{ opacity: 1, y: 0, transition: { duration: 500 } }"
      class="glass-card overflow-hidden"
    >
      <div class="h-48 sm:h-64 bg-gradient-to-br from-indigo-500 to-purple-600 relative">
        <img v-if="notice.coverImage" :src="notice.coverImage" class="w-full h-full object-cover" alt="" />
        <div class="absolute inset-0 bg-gradient-to-t from-black/50 to-transparent" />
        <div class="absolute bottom-0 left-0 right-0 p-6 text-white">
          <el-tag v-if="notice.isTop" type="danger" size="small" class="mb-2">置顶公告</el-tag>
          <h1 class="text-2xl sm:text-3xl font-bold">{{ notice.title }}</h1>
        </div>
      </div>

      <div class="p-6 sm:p-8">
        <div class="flex flex-wrap items-center gap-4 text-sm text-gray-500 dark:text-gray-400 pb-6 border-b border-gray-100 dark:border-gray-700">
          <span class="flex items-center gap-1">
            <el-icon><User /></el-icon>
            发布人：{{ notice.publisherName }}
          </span>
          <span class="flex items-center gap-1">
            <el-icon><Clock /></el-icon>
            {{ formatTime(notice.createTime) }}
          </span>
        </div>

        <div class="prose-content mt-6 text-gray-700 dark:text-gray-300 leading-relaxed whitespace-pre-wrap">
          {{ notice.content }}
        </div>
      </div>
    </div>

    <el-empty v-else-if="!loading" description="公告不存在或已删除" />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, User, Clock } from '@element-plus/icons-vue'
import { getNotice } from '@/api/notice'
import { formatTime } from '@/utils/format'
import type { Notice } from '@/types'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const notice = ref<Notice | null>(null)

async function loadData() {
  loading.value = true
  try {
    const res = await getNotice(Number(route.params.id))
    notice.value = res.data
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.prose-content {
  font-size: 16px;
  line-height: 1.8;
}
</style>
