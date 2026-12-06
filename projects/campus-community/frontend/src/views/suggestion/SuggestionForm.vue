<template>
  <div class="page-container" v-loading="submitting">
    <div
      v-motion
      :initial="{ opacity: 0, y: -20 }"
      :enter="{ opacity: 1, y: 0, transition: { duration: 500 } }"
      class="mb-6"
    >
      <el-button :icon="ArrowLeft" class="mb-4" @click="router.back()">返回列表</el-button>
      <h1 class="text-2xl font-bold gradient-text">提交建议</h1>
      <p class="text-gray-500 dark:text-gray-400 mt-1">您的每一条建议都将被认真对待</p>
    </div>

    <div class="glass-card p-6 sm:p-8 max-w-2xl">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large">
        <el-form-item label="建议标题" prop="title">
          <el-input v-model="form.title" placeholder="简要概括您的建议" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item label="建议分类" prop="category">
          <el-select v-model="form.category" placeholder="选择分类" class="w-full">
            <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级" prop="priority">
          <el-radio-group v-model="form.priority">
            <el-radio value="LOW">低</el-radio>
            <el-radio value="NORMAL">普通</el-radio>
            <el-radio value="HIGH">高</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="详细描述" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="8"
            placeholder="请详细描述您的建议，包括问题背景、具体方案和预期效果..."
          />
        </el-form-item>
        <el-form-item>
          <div class="flex gap-3">
            <el-button type="primary" :loading="submitting" @click="handleSubmit">提交建议</el-button>
            <el-button @click="router.back()">取消</el-button>
          </div>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowLeft } from '@element-plus/icons-vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { createSuggestion } from '@/api/suggestion'

const router = useRouter()
const formRef = ref<FormInstance>()
const submitting = ref(false)

const categories = ['校园设施', '教学管理', '生活服务', '安全保障', '文化活动', '其他']

const form = reactive({
  title: '',
  category: '',
  priority: 'NORMAL',
  content: '',
})

const rules: FormRules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  category: [{ required: true, message: '请选择分类', trigger: 'change' }],
  content: [{ required: true, message: '请输入详细描述', trigger: 'blur' }],
}

async function handleSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await createSuggestion(form)
    ElMessage.success('建议提交成功')
    router.push('/suggestions')
  } finally {
    submitting.value = false
  }
}
</script>
