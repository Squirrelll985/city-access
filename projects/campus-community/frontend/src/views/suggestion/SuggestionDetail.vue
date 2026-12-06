<template>
  <div class="page-container" v-loading="loading">
    <el-button :icon="ArrowLeft" class="mb-4" @click="router.back()">返回列表</el-button>

    <template v-if="suggestion">
      <div
        v-motion
        :initial="{ opacity: 0, y: 20 }"
        :enter="{ opacity: 1, y: 0, transition: { duration: 500 } }"
        class="glass-card p-6 sm:p-8 mb-6"
      >
        <div class="flex items-start justify-between gap-4 mb-4">
          <h1 class="text-2xl font-bold">{{ suggestion.title }}</h1>
          <el-tag :type="(statusMap[suggestion.status]?.type as any) || 'info'" size="large">
            {{ statusMap[suggestion.status]?.label || suggestion.status }}
          </el-tag>
        </div>

        <div class="flex flex-wrap gap-3 mb-6 text-sm text-gray-500">
          <el-tag effect="plain">{{ suggestion.category }}</el-tag>
          <el-tag :type="(priorityMap[suggestion.priority]?.type as any) || 'info'" effect="plain">
            优先级：{{ priorityMap[suggestion.priority]?.label || suggestion.priority }}
          </el-tag>
          <span>提交人：{{ suggestion.userName }}</span>
          <span>提交时间：{{ formatTime(suggestion.createTime) }}</span>
        </div>

        <div class="bg-gray-50 dark:bg-gray-800/50 rounded-xl p-5 text-gray-700 dark:text-gray-300 leading-relaxed whitespace-pre-wrap">
          {{ suggestion.content }}
        </div>

        <div v-if="suggestion.auditResult" class="mt-6 p-4 rounded-xl border border-indigo-100 dark:border-indigo-800 bg-indigo-50/50 dark:bg-indigo-900/20">
          <p class="font-medium text-indigo-600 dark:text-indigo-300 mb-2">审核结果</p>
          <p class="text-sm">{{ suggestion.auditResult }}</p>
          <p v-if="suggestion.auditRemark" class="text-sm text-gray-500 mt-2">备注：{{ suggestion.auditRemark }}</p>
          <p class="text-xs text-gray-400 mt-2">
            审核人：{{ suggestion.auditorName }} · {{ formatTime(suggestion.auditTime) }}
          </p>
        </div>
      </div>

      <div
        v-motion
        :initial="{ opacity: 0, y: 20 }"
        :enter="{ opacity: 1, y: 0, transition: { delay: 200, duration: 500 } }"
        class="glass-card p-6"
      >
        <h3 class="font-semibold text-lg mb-4 flex items-center gap-2">
          <el-icon class="text-indigo-500"><Clock /></el-icon>
          处理进度
        </h3>
        <el-timeline v-if="suggestion.processes?.length">
          <el-timeline-item
            v-for="(proc, i) in suggestion.processes"
            :key="proc.id"
            :timestamp="formatTime(proc.createTime)"
            placement="top"
            :type="i === 0 ? 'primary' : undefined"
          >
            <p class="font-medium">{{ proc.action }}</p>
            <p class="text-sm text-gray-500 mt-1">{{ proc.description }}</p>
            <p class="text-xs text-gray-400 mt-1">操作人：{{ proc.operatorName }}</p>
          </el-timeline-item>
        </el-timeline>
        <el-empty v-else description="暂无处理记录" :image-size="80" />
      </div>
    </template>

    <el-empty v-else-if="!loading" description="建议不存在" />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Clock } from '@element-plus/icons-vue'
import { getSuggestion } from '@/api/suggestion'
import { formatTime, statusMap, priorityMap } from '@/utils/format'
import type { Suggestion } from '@/types'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const suggestion = ref<Suggestion | null>(null)

async function loadData() {
  loading.value = true
  try {
    const res = await getSuggestion(Number(route.params.id))
    suggestion.value = res.data
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>
