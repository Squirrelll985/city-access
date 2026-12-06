<template>
  <div class="page-container">
    <div
      v-motion
      :initial="{ opacity: 0, y: -20 }"
      :enter="{ opacity: 1, y: 0, transition: { duration: 500 } }"
      class="flex flex-col sm:flex-row sm:items-center justify-between gap-4 mb-6"
    >
      <div>
        <h1 class="text-2xl font-bold gradient-text">建议反馈</h1>
        <p class="text-gray-500 dark:text-gray-400 mt-1">
          {{ authStore.isAdmin ? '查看所有用户提交的建议' : '提交建议，共建美好校园' }}
        </p>
      </div>
      <el-button v-if="!authStore.isAdmin" type="primary" :icon="Plus" @click="router.push('/suggestions/create')">
        提交建议
      </el-button>
    </div>

    <div v-loading="loading">
      <div v-if="suggestions.length" class="grid grid-cols-1 md:grid-cols-2 gap-4">
        <div
          v-for="(item, i) in suggestions"
          :key="item.id"
          v-motion
          :initial="{ opacity: 0, y: 20 }"
          :enter="{ opacity: 1, y: 0, transition: { delay: i * 60, duration: 400 } }"
          class="glass-card p-5 cursor-pointer hover:shadow-lg transition-all group"
          @click="router.push(`/suggestions/${item.id}`)"
        >
          <div class="flex items-start justify-between gap-2 mb-3">
            <h3 class="font-semibold group-hover:text-indigo-500 transition-colors line-clamp-1">{{ item.title }}</h3>
            <el-tag :type="(statusMap[item.status]?.type as any) || 'info'" size="small">
              {{ statusMap[item.status]?.label || item.status }}
            </el-tag>
          </div>
          <p class="text-sm text-gray-500 dark:text-gray-400 line-clamp-2 mb-4">{{ item.content }}</p>
          <div class="flex items-center justify-between text-xs text-gray-400">
            <div class="flex items-center gap-2">
              <el-tag v-if="item.priority" :type="(priorityMap[item.priority]?.type as any) || 'info'" size="small" effect="plain">
                {{ priorityMap[item.priority]?.label || item.priority }}
              </el-tag>
              <span>{{ item.category }}</span>
            </div>
            <span>{{ formatTime(item.createTime) }}</span>
          </div>
        </div>
      </div>
      <el-empty v-else-if="!loading" description="暂无建议" class="glass-card py-16" />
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
import { Plus } from '@element-plus/icons-vue'
import { getSuggestions, getMySuggestions } from '@/api/suggestion'
import { useAuthStore } from '@/stores/auth'
import { formatTime, statusMap, priorityMap } from '@/utils/format'
import type { Suggestion } from '@/types'

const router = useRouter()
const authStore = useAuthStore()
const loading = ref(false)
const suggestions = ref<Suggestion[]>([])
const page = ref(1)
const pageSize = 10
const total = ref(0)

async function loadData() {
  loading.value = true
  try {
    const params = { current: page.value, size: pageSize }
    const res = authStore.isAdmin
      ? await getSuggestions(params)
      : await getMySuggestions(params)
    suggestions.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.line-clamp-1 {
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.line-clamp-2 {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
</style>
