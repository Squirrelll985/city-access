<template>
  <div class="page-container">
    <div
      v-motion
      :initial="{ opacity: 0, y: -20 }"
      :enter="{ opacity: 1, y: 0, transition: { duration: 500 } }"
      class="mb-6"
    >
      <h1 class="text-2xl font-bold gradient-text">建议审核</h1>
      <p class="text-gray-500 dark:text-gray-400 mt-1">审核和处理用户提交的建议反馈</p>
    </div>

    <div class="glass-card p-4 mb-4 flex flex-wrap gap-3">
      <el-select v-model="statusFilter" placeholder="状态筛选" clearable class="!w-36" @change="loadData">
        <el-option v-for="(val, key) in statusMap" :key="key" :label="val.label" :value="key" />
      </el-select>
      <el-select v-model="priorityFilter" placeholder="优先级" clearable class="!w-36" @change="loadData">
        <el-option v-for="(val, key) in priorityMap" :key="key" :label="val.label" :value="key" />
      </el-select>
    </div>

    <div v-loading="loading">
      <div v-if="suggestions.length" class="space-y-4">
        <div
          v-for="(item, i) in suggestions"
          :key="item.id"
          v-motion
          :initial="{ opacity: 0, y: 15 }"
          :enter="{ opacity: 1, y: 0, transition: { delay: i * 50, duration: 350 } }"
          class="glass-card p-5"
        >
          <div class="flex items-start justify-between gap-4">
            <div class="flex-1 min-w-0">
              <div class="flex items-center gap-2 flex-wrap mb-2">
                <h3 class="font-semibold text-lg">{{ item.title }}</h3>
                <el-tag :type="(statusMap[item.status]?.type as any) || 'info'" size="small">
                  {{ statusMap[item.status]?.label || item.status }}
                </el-tag>
                <el-tag :type="(priorityMap[item.priority]?.type as any) || 'info'" size="small" effect="plain">
                  {{ priorityMap[item.priority]?.label }}
                </el-tag>
              </div>
              <p class="text-sm text-gray-500 line-clamp-2 mb-3">{{ item.content }}</p>
              <div class="text-xs text-gray-400 flex flex-wrap gap-3">
                <span>{{ item.userName }}</span>
                <span>{{ item.category }}</span>
                <span>{{ formatTime(item.createTime) }}</span>
              </div>
            </div>
            <div class="flex flex-col gap-2 flex-shrink-0">
              <el-button type="primary" size="small" @click="openAudit(item)">审核</el-button>
              <el-button size="small" @click="router.push(`/suggestions/${item.id}`)">详情</el-button>
            </div>
          </div>
        </div>
      </div>
      <el-empty v-else-if="!loading" description="暂无待审核建议" class="glass-card py-16" />
    </div>

    <div v-if="total > pageSize" class="flex justify-center mt-6">
      <el-pagination v-model:current-page="page" :page-size="pageSize" :total="total" layout="prev, pager, next" background @current-change="loadData" />
    </div>

    <el-dialog v-model="auditVisible" title="审核建议" width="520px" destroy-on-close>
      <div v-if="currentItem" class="mb-4 p-4 rounded-xl bg-gray-50 dark:bg-gray-800/50">
        <p class="font-medium">{{ currentItem.title }}</p>
        <p class="text-sm text-gray-500 mt-2">{{ currentItem.content }}</p>
      </div>
      <el-form ref="formRef" :model="auditForm" :rules="auditRules" label-position="top">
        <el-form-item label="审核结果" prop="auditResult">
          <el-radio-group v-model="auditForm.auditResult">
            <el-radio value="APPROVED">采纳</el-radio>
            <el-radio value="REJECTED">驳回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审核备注" prop="auditRemark">
          <el-input v-model="auditForm.auditRemark" type="textarea" :rows="4" placeholder="请填写审核意见..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="auditVisible = false">取消</el-button>
        <el-button type="primary" :loading="auditing" @click="handleAudit">提交审核</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { getSuggestions, auditSuggestion } from '@/api/suggestion'
import { formatTime, statusMap, priorityMap } from '@/utils/format'
import type { Suggestion } from '@/types'

const router = useRouter()
const loading = ref(false)
const auditing = ref(false)
const suggestions = ref<Suggestion[]>([])
const statusFilter = ref('')
const priorityFilter = ref('')
const page = ref(1)
const pageSize = 10
const total = ref(0)
const auditVisible = ref(false)
const currentItem = ref<Suggestion | null>(null)
const formRef = ref<FormInstance>()

const auditForm = reactive({
  auditResult: 'APPROVED',
  auditRemark: '',
})

const auditRules: FormRules = {
  auditResult: [{ required: true, message: '请选择审核结果', trigger: 'change' }],
  auditRemark: [{ required: true, message: '请填写审核备注', trigger: 'blur' }],
}

async function loadData() {
  loading.value = true
  try {
    const res = await getSuggestions({
      current: page.value,
      size: pageSize,
      status: statusFilter.value || undefined,
      priority: priorityFilter.value || undefined,
    })
    suggestions.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

function openAudit(item: Suggestion) {
  currentItem.value = item
  auditForm.auditResult = 'APPROVED'
  auditForm.auditRemark = ''
  auditVisible.value = true
}

async function handleAudit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid || !currentItem.value) return
  auditing.value = true
  try {
    await auditSuggestion(currentItem.value.id, auditForm)
    ElMessage.success('审核完成')
    auditVisible.value = false
    loadData()
  } finally {
    auditing.value = false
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
