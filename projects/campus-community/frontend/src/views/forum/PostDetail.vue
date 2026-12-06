<template>
  <div class="page-container" v-loading="loading">
    <el-button :icon="ArrowLeft" class="mb-4" @click="router.back()">返回论坛</el-button>

    <template v-if="post">
      <article
        v-motion
        :initial="{ opacity: 0, y: 20 }"
        :enter="{ opacity: 1, y: 0, transition: { duration: 500 } }"
        class="glass-card p-6 sm:p-8 mb-6"
      >
        <div class="flex items-center gap-3 mb-4">
          <el-avatar :size="48" :src="post.authorAvatar" />
          <div>
            <p class="font-semibold">{{ post.authorName }}</p>
            <p class="text-xs text-gray-400">{{ formatTime(post.createTime) }}</p>
          </div>
          <el-tag class="ml-auto" size="small">{{ post.categoryName }}</el-tag>
        </div>

        <h1 class="text-2xl font-bold mb-4">{{ post.title }}</h1>
        <img v-if="post.coverImage" :src="post.coverImage" class="w-full max-h-96 object-cover rounded-xl mb-6" alt="" />
        <div class="whitespace-pre-wrap text-gray-700 dark:text-gray-300 leading-relaxed mb-6">{{ post.content }}</div>

        <div v-if="post.tags" class="flex flex-wrap gap-2 mb-6">
          <el-tag v-for="tag in post.tags.split(',')" :key="tag" type="info" effect="plain" size="small">#{{ tag }}</el-tag>
        </div>

        <div class="flex items-center gap-6 pt-4 border-t border-gray-100 dark:border-gray-700">
          <el-button :type="post.liked ? 'primary' : 'default'" :icon="Star" round @click="handleLike">
            {{ post.likeCount }} 点赞
          </el-button>
          <el-button :type="post.favorited ? 'warning' : 'default'" :icon="Collection" round @click="handleFavorite">
            {{ post.favoriteCount }} 收藏
          </el-button>
          <span class="text-sm text-gray-400 ml-auto flex items-center gap-1">
            <el-icon><View /></el-icon>{{ formatNumber(post.viewCount) }} 浏览
          </span>
        </div>
      </article>

      <section
        v-motion
        :initial="{ opacity: 0, y: 20 }"
        :enter="{ opacity: 1, y: 0, transition: { delay: 200, duration: 500 } }"
        class="glass-card p-6"
      >
        <h3 class="font-semibold text-lg mb-4">评论 ({{ post.commentCount }})</h3>

        <div class="flex gap-3 mb-6">
          <el-avatar :size="40" :src="authStore.user?.avatar" />
          <div class="flex-1">
            <el-input v-model="commentText" type="textarea" :rows="3" placeholder="写下你的评论..." />
            <el-button type="primary" class="mt-2" :loading="submitting" @click="submitComment()">发表评论</el-button>
          </div>
        </div>

        <div v-if="comments.length" class="space-y-4">
          <div v-for="c in comments" :key="c.id" class="comment-root">
            <div class="flex gap-3">
              <el-avatar :size="36" :src="c.authorAvatar" />
              <div class="flex-1">
                <div class="bg-gray-50 dark:bg-gray-800/50 rounded-xl p-4">
                  <p class="font-medium text-sm">{{ c.authorName }}</p>
                  <p class="mt-1 text-gray-700 dark:text-gray-300">{{ c.content }}</p>
                </div>
                <div class="flex items-center gap-3 mt-2 text-xs text-gray-400">
                  <span>{{ formatTime(c.createTime) }}</span>
                  <el-button link type="primary" size="small" @click="openReply(c.id)">回复</el-button>
                </div>
                <div v-if="c.replies?.length" class="mt-3 ml-4 space-y-3 border-l-2 border-indigo-100 dark:border-indigo-800 pl-4">
                  <div v-for="r in c.replies" :key="r.id" class="flex gap-2">
                    <el-avatar :size="28" :src="r.authorAvatar" />
                    <div class="flex-1">
                      <div class="bg-gray-50 dark:bg-gray-800/50 rounded-lg p-3">
                        <p class="font-medium text-xs">{{ r.authorName }}</p>
                        <p class="mt-1 text-sm">{{ r.content }}</p>
                      </div>
                      <span class="text-xs text-gray-400 mt-1 inline-block">{{ formatTime(r.createTime) }}</span>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
        <el-empty v-else description="暂无评论，来抢沙发吧" :image-size="80" />
      </section>
    </template>

    <el-empty v-else-if="!loading" description="帖子不存在" />

    <el-dialog v-model="replyVisible" title="回复评论" width="500px">
      <el-input v-model="replyText" type="textarea" :rows="3" placeholder="输入回复内容..." />
      <template #footer>
        <el-button @click="replyVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitComment(replyParentId)">回复</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Star, Collection, View } from '@element-plus/icons-vue'
import { getPost, likePost, favoritePost } from '@/api/post'
import { getComments, createComment } from '@/api/comment'
import { useAuthStore } from '@/stores/auth'
import { formatTime, formatNumber } from '@/utils/format'
import type { Post, Comment } from '@/types'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const loading = ref(false)
const submitting = ref(false)
const post = ref<Post | null>(null)
const comments = ref<Comment[]>([])
const commentText = ref('')
const replyVisible = ref(false)
const replyText = ref('')
const replyParentId = ref<number>()

async function loadPost() {
  const res = await getPost(Number(route.params.id))
  post.value = res.data
}

async function loadComments() {
  const res = await getComments(Number(route.params.id))
  comments.value = res.data
}

async function handleLike() {
  if (!post.value) return
  await likePost(post.value.id)
  post.value.liked = !post.value.liked
  post.value.likeCount += post.value.liked ? 1 : -1
}

async function handleFavorite() {
  if (!post.value) return
  await favoritePost(post.value.id)
  post.value.favorited = !post.value.favorited
  post.value.favoriteCount += post.value.favorited ? 1 : -1
}

function openReply(parentId: number) {
  replyParentId.value = parentId
  replyText.value = ''
  replyVisible.value = true
}

async function submitComment(parentId?: number) {
  const content = parentId ? replyText.value : commentText.value
  if (!content.trim()) return
  submitting.value = true
  try {
    await createComment(Number(route.params.id), { content, parentId })
    commentText.value = ''
    replyText.value = ''
    replyVisible.value = false
    if (post.value) post.value.commentCount++
    await loadComments()
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  loading.value = true
  try {
    await Promise.all([loadPost(), loadComments()])
  } finally {
    loading.value = false
  }
})
</script>
