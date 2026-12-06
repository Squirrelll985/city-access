<template>
  <div class="page-container" v-loading="pageLoading">
    <div
      v-motion
      :initial="{ opacity: 0, y: -20 }"
      :enter="{ opacity: 1, y: 0, transition: { duration: 500 } }"
      class="mb-6"
    >
      <h1 class="text-2xl font-bold gradient-text">{{ isEdit ? '编辑帖子' : '发布帖子' }}</h1>
      <p class="text-gray-500 dark:text-gray-400 mt-1">分享你的想法与见解</p>
    </div>

    <div class="glass-card p-6 sm:p-8 max-w-3xl">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入帖子标题" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item label="分类" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="选择分类" class="w-full">
            <el-option v-for="cat in categories" :key="cat.id" :label="cat.categoryName" :value="cat.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="摘要" prop="summary">
          <el-input v-model="form.summary" type="textarea" :rows="2" placeholder="简短描述帖子内容（选填）" maxlength="200" show-word-limit />
        </el-form-item>
        <el-form-item label="正文" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="12" placeholder="请输入帖子正文内容..." />
        </el-form-item>
        <el-form-item label="封面图 URL" prop="coverImage">
          <el-input v-model="form.coverImage" placeholder="图片链接（选填）" />
        </el-form-item>
        <el-form-item label="标签" prop="tags">
          <el-input v-model="form.tags" placeholder="多个标签用逗号分隔，如：学习,生活" />
        </el-form-item>
        <el-form-item>
          <div class="flex gap-3">
            <el-button type="primary" :loading="submitting" @click="handleSubmit">
              {{ isEdit ? '保存修改' : '发布帖子' }}
            </el-button>
            <el-button @click="router.back()">取消</el-button>
          </div>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { getCategories, getPost, createPost, updatePost } from '@/api/post'
import type { ForumCategory } from '@/types'

const route = useRoute()
const router = useRouter()
const formRef = ref<FormInstance>()
const pageLoading = ref(false)
const submitting = ref(false)
const categories = ref<ForumCategory[]>([])

const isEdit = computed(() => !!route.params.id)

const form = reactive({
  title: '',
  categoryId: undefined as number | undefined,
  summary: '',
  content: '',
  coverImage: '',
  tags: '',
})

const rules: FormRules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  content: [{ required: true, message: '请输入正文', trigger: 'blur' }],
}

async function loadCategories() {
  const res = await getCategories()
  categories.value = res.data
}

async function loadPost() {
  if (!isEdit.value) return
  const res = await getPost(Number(route.params.id))
  const p = res.data
  form.title = p.title
  form.categoryId = p.categoryId
  form.summary = p.summary
  form.content = p.content
  form.coverImage = p.coverImage
  form.tags = p.tags
}

async function handleSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const data = { ...form }
    if (isEdit.value) {
      await updatePost(Number(route.params.id), data)
      ElMessage.success('修改成功')
      router.push(`/forum/${route.params.id}`)
    } else {
      await createPost(data)
      ElMessage.success('发布成功')
      router.push('/forum')
    }
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  pageLoading.value = true
  try {
    await loadCategories()
    await loadPost()
  } finally {
    pageLoading.value = false
  }
})
</script>
