<template>
  <div class="page-container">
    <div
      v-motion
      :initial="{ opacity: 0, y: -20 }"
      :enter="{ opacity: 1, y: 0, transition: { duration: 500 } }"
      class="flex items-center justify-between mb-6"
    >
      <div>
        <h1 class="text-2xl font-bold gradient-text">我的帖子</h1>
        <p class="text-gray-500 dark:text-gray-400 mt-1">管理你发布和收藏的内容</p>
      </div>
      <el-button type="primary" :icon="EditPen" @click="router.push('/forum/create')">发布新帖</el-button>
    </div>

    <el-tabs v-model="activeTab" class="glass-card px-4 pt-2" @tab-change="onTabChange">
      <el-tab-pane label="我的发布" name="posts" />
      <el-tab-pane label="我的收藏" name="favorites" />
    </el-tabs>

    <div v-loading="loading" class="mt-4">
      <div v-if="posts.length" class="space-y-3">
        <div
          v-for="(post, i) in posts"
          :key="post.id"
          v-motion
          :initial="{ opacity: 0, x: -10 }"
          :enter="{ opacity: 1, x: 0, transition: { delay: i * 50, duration: 350 } }"
          class="glass-card p-4 flex items-center gap-4 cursor-pointer hover:shadow-md transition-all group"
          @click="router.push(`/forum/${post.id}`)"
        >
          <div class="flex-1 min-w-0">
            <h3 class="font-medium group-hover:text-indigo-500 transition-colors truncate">{{ post.title }}</h3>
            <div class="flex items-center gap-3 mt-1 text-xs text-gray-400">
              <el-tag size="small" effect="plain">{{ post.categoryName }}</el-tag>
              <span>{{ formatTime(post.createTime) }}</span>
              <span>{{ post.likeCount }} 赞 · {{ post.commentCount }} 评论</span>
            </div>
          </div>
          <div v-if="activeTab === 'posts'" class="flex gap-2" @click.stop>
            <el-button size="small" :icon="Edit" @click="router.push(`/forum/edit/${post.id}`)">编辑</el-button>
            <el-button size="small" type="danger" :icon="Delete" @click="handleDelete(post.id)">删除</el-button>
          </div>
        </div>
      </div>
      <el-empty v-else-if="!loading" :description="activeTab === 'posts' ? '你还没有发布帖子' : '你还没有收藏帖子'" class="glass-card py-16" />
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
import { EditPen, Edit, Delete } from '@element-plus/icons-vue'
import { ElMessageBox, ElMessage } from 'element-plus'
import { getMyPosts, getFavorites, deletePost } from '@/api/post'
import { formatTime } from '@/utils/format'
import type { Post } from '@/types'

const router = useRouter()
const loading = ref(false)
const activeTab = ref('posts')
const posts = ref<Post[]>([])
const page = ref(1)
const pageSize = 10
const total = ref(0)

function onTabChange() {
  page.value = 1
  loadData()
}

async function loadData() {
  loading.value = true
  try {
    const params = { current: page.value, size: pageSize }
    const res = activeTab.value === 'posts'
      ? await getMyPosts(params)
      : await getFavorites(params)
    posts.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

async function handleDelete(id: number) {
  await ElMessageBox.confirm('确定删除该帖子？', '提示', { type: 'warning' })
  await deletePost(id)
  ElMessage.success('删除成功')
  loadData()
}

onMounted(loadData)
</script>
