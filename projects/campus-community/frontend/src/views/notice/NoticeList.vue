<template>
  <div class="page-container">
    <div
      v-motion
      :initial="{ opacity: 0, y: -20 }"
      :enter="{ opacity: 1, y: 0, transition: { duration: 500 } }"
      class="flex flex-col sm:flex-row sm:items-center justify-between gap-4 mb-6"
    >
      <div>
        <h1 class="text-2xl font-bold gradient-text">公告中心</h1>
        <p class="text-gray-500 dark:text-gray-400 mt-1">查看校园最新通知与公告</p>
      </div>
      <el-input
        v-model="keyword"
        placeholder="搜索公告标题..."
        :prefix-icon="Search"
        clearable
        class="!w-full sm:!w-72"
        @clear="loadData"
        @keyup.enter="loadData"
      />
    </div>

    <div v-loading="loading">
      <div v-if="notices.length" class="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
        <div
          v-for="(notice, i) in notices"
          :key="notice.id"
          v-motion
          :initial="{ opacity: 0, y: 20 }"
          :enter="{ opacity: 1, y: 0, transition: { delay: i * 60, duration: 400 } }"
          class="notice-card glass-card overflow-hidden cursor-pointer group hover:shadow-lg transition-all duration-300"
          @click="router.push(`/notices/${notice.id}`)"
        >
          <div class="h-36 bg-gradient-to-br from-indigo-400 to-purple-500 relative overflow-hidden">
            <img v-if="notice.coverImage" :src="notice.coverImage" class="w-full h-full object-cover" alt="" />
            <div v-else class="w-full h-full flex items-center justify-center text-white/30 text-6xl">
              <el-icon :size="64"><Bell /></el-icon>
            </div>
            <el-tag v-if="notice.isTop" type="danger" size="small" class="absolute top-3 left-3">置顶</el-tag>
          </div>
          <div class="p-5">
            <h3 class="font-semibold text-lg group-hover:text-indigo-500 transition-colors line-clamp-2">{{ notice.title }}</h3>
            <p class="text-sm text-gray-500 dark:text-gray-400 mt-2 line-clamp-2">{{ notice.summary || '暂无摘要' }}</p>
            <div class="flex items-center justify-between mt-4 text-xs text-gray-400">
              <span class="flex items-center gap-1">
                <el-icon><User /></el-icon>
                {{ notice.publisherName }}
              </span>
              <span>{{ formatTime(notice.createTime) }}</span>
            </div>
          </div>
        </div>
      </div>
      <el-empty v-else-if="!loading" description="暂无公告" class="glass-card py-16" />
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
import { Search, Bell, User } from '@element-plus/icons-vue'
import { getNotices } from '@/api/notice'
import { formatTime } from '@/utils/format'
import type { Notice } from '@/types'

const router = useRouter()
const loading = ref(false)
const notices = ref<Notice[]>([])
const keyword = ref('')
const page = ref(1)
const pageSize = 9
const total = ref(0)

async function loadData() {
  loading.value = true
  try {
    const res = await getNotices({ current: page.value, size: pageSize, keyword: keyword.value || undefined })
    notices.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.line-clamp-2 {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
</style>
