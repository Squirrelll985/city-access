<template>
  <div class="community-manage">
    <div class="page-head">
      <h2>社区管理</h2>
      <p>审核用户发布的动态与评论，维护社区内容秩序</p>
    </div>

    <div class="panel">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索动态正文关键词"
          clearable
          style="width: 220px"
          :prefix-icon="Search"
          @keyup.enter="search"
          @clear="search"
        />
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 136px">
          <el-option label="正常显示" :value="1" />
          <el-option label="已屏蔽" :value="2" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
        <div class="grow"></div>
        <span class="toolbar-hint">共 {{ total }} 条动态</span>
      </div>

      <el-table v-loading="loading" :data="list" style="width: 100%">
        <el-table-column label="作者" width="164">
          <template #default="{ row }">
            <div class="author">
              <img v-if="row.avatar" :src="row.avatar" class="avatar" alt="" />
              <div v-else class="avatar avatar-text">{{ (row.nickname || '用').slice(0, 1) }}</div>
              <div class="author-text">
                <div class="cell-title">{{ row.nickname || '平台用户' }}</div>
                <div class="cell-sub">用户 #{{ row.userId }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="动态内容" min-width="280">
          <template #default="{ row }">
            <p class="post-content">{{ row.content || '（无文字内容）' }}</p>
          </template>
        </el-table-column>
        <el-table-column label="图片" width="86">
          <template #default="{ row }">
            <span class="img-count">
              <el-icon><Picture /></el-icon>
              {{ (row.imageList || []).length }} 张
            </span>
          </template>
        </el-table-column>
        <el-table-column label="点赞 / 评论 / 浏览" width="168">
          <template #default="{ row }">
            <div class="metrics">
              <span>{{ row.likeCount || 0 }}</span>
              <i>/</i>
              <span>{{ row.commentCount || 0 }}</span>
              <i>/</i>
              <span>{{ row.viewCount || 0 }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <span class="dot-tag" :class="row.status === 2 ? 'danger' : 'ok'">
              <i></i>{{ row.status === 2 ? '已屏蔽' : '正常' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="发布时间" width="160">
          <template #default="{ row }">
            <span class="time-text">{{ row.createTime || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="192" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="toggleStatus(row)">
              {{ row.status === 2 ? '恢复' : '屏蔽' }}
            </el-button>
            <el-button link type="primary" @click="openComments(row)">评论</el-button>
            <el-button link type="danger" @click="removePost(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.page"
          background
          layout="total, prev, pager, next"
          :page-size="query.size"
          :total="total"
          @current-change="load"
        />
      </div>
    </div>

    <!-- 评论列表 -->
    <el-dialog v-model="commentVisible" title="动态评论" width="580px" top="8vh">
      <div v-if="commentPost" class="comment-post">
        <div class="comment-post-head">
          <img v-if="commentPost.avatar" :src="commentPost.avatar" class="avatar" alt="" />
          <div v-else class="avatar avatar-text">{{ (commentPost.nickname || '用').slice(0, 1) }}</div>
          <div>
            <div class="cell-title">{{ commentPost.nickname || '平台用户' }}</div>
            <div class="cell-sub">{{ commentPost.createTime || '—' }}</div>
          </div>
        </div>
        <p class="comment-post-text">{{ commentPost.content }}</p>
      </div>

      <div v-loading="commentLoading" class="comment-list">
        <div class="comment-title">
          <span>全部评论</span>
          <em>{{ comments.length }} 条</em>
        </div>

        <div v-for="item in comments" :key="item.id" class="comment-item">
          <img v-if="item.avatar" :src="item.avatar" class="avatar avatar-sm" alt="" />
          <div v-else class="avatar avatar-sm avatar-text">{{ (item.nickname || '用').slice(0, 1) }}</div>
          <div class="comment-main">
            <div class="comment-head">
              <span class="comment-name">{{ item.nickname || '平台用户' }}</span>
              <span class="comment-time">{{ item.createTime || '—' }}</span>
            </div>
            <p class="comment-text">{{ item.content }}</p>
          </div>
          <el-button link type="danger" @click="removeComment(item)">删除</el-button>
        </div>

        <div v-if="!comments.length && !commentLoading" class="comment-empty">
          该动态还没有评论
        </div>
      </div>

      <template #footer>
        <el-button @click="commentVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Picture, Search } from '@element-plus/icons-vue'
import { deleteComment, deletePost, getPostComments, getPosts, setPostStatus } from '../api'

defineOptions({ name: 'CommunityManage' })

const list = ref([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ page: 1, size: 8, keyword: '', status: null })

async function load() {
  loading.value = true
  try {
    const res = await getPosts({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined,
      status: query.status === null ? undefined : query.status
    })
    list.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (e) {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

function resetQuery() {
  query.keyword = ''
  query.status = null
  query.page = 1
  load()
}

async function toggleStatus(row) {
  const next = row.status === 2 ? 1 : 2
  try {
    await setPostStatus(row.id, next)
    ElMessage.success(next === 2 ? '已屏蔽该动态' : '已恢复显示')
    load()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  }
}

async function removePost(row) {
  try {
    await ElMessageBox.confirm('删除后该动态及其评论将一并移除，且不可恢复。', '删除动态', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deletePost(row.id)
    ElMessage.success('已删除')
    if (list.value.length === 1 && query.page > 1) {
      query.page -= 1
    }
    load()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  }
}

/* ---------------- 评论 ---------------- */
const commentVisible = ref(false)
const commentLoading = ref(false)
const commentPost = ref(null)
const comments = ref([])

async function openComments(row) {
  commentPost.value = row
  comments.value = []
  commentVisible.value = true
  await loadComments(row.id)
}

async function loadComments(postId) {
  commentLoading.value = true
  try {
    const res = await getPostComments(postId)
    comments.value = res.data || []
  } catch (e) {
    comments.value = []
  } finally {
    commentLoading.value = false
  }
}

async function removeComment(item) {
  try {
    await ElMessageBox.confirm('确定删除这条评论吗？', '删除评论', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteComment(item.id)
    ElMessage.success('评论已删除')
    if (commentPost.value) {
      await loadComments(commentPost.value.id)
    }
    load()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  }
}

onMounted(load)
</script>

<style scoped>
.toolbar-hint {
  color: var(--ink-4);
  font-size: 12px;
}

.author {
  display: flex;
  align-items: center;
  gap: 10px;
}

.avatar {
  width: 36px;
  height: 36px;
  flex: 0 0 36px;
  border-radius: 50%;
  object-fit: cover;
  background: var(--orange-l);
  font-size: 12px;
}

.avatar-text {
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--orange-d);
  font-weight: 700;
}

.avatar-sm {
  width: 30px;
  height: 30px;
  flex: 0 0 30px;
  font-size: 11px;
}

.author-text {
  min-width: 0;
}

.post-content {
  display: -webkit-box;
  margin: 0;
  overflow: hidden;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  color: var(--ink-2);
  font-size: 13px;
  line-height: 1.7;
  word-break: break-word;
}

.img-count {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: var(--ink-3);
  font-family: "Times New Roman", Georgia, serif;
  font-size: 13.5px;
}

.img-count .el-icon {
  font-size: 13px;
  color: var(--ink-4);
}

.metrics {
  display: flex;
  align-items: center;
  gap: 5px;
  color: var(--ink-2);
  font-family: "Times New Roman", Georgia, serif;
  font-size: 13.5px;
}

.metrics i {
  color: var(--ink-4);
  font-style: normal;
  font-size: 11px;
}

.time-text {
  color: var(--ink-3);
  font-size: 12.5px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  padding: 14px 20px;
  border-top: 1px solid var(--line);
}

/* ---------------- 评论弹窗 ---------------- */
.comment-post {
  padding: 13px 15px;
  border-radius: 10px;
  background: #fbf8f2;
}

.comment-post-head {
  display: flex;
  align-items: center;
  gap: 10px;
}

.comment-post-text {
  display: -webkit-box;
  margin: 10px 0 0;
  overflow: hidden;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  color: var(--ink-2);
  font-size: 12.5px;
  line-height: 1.7;
}

.comment-list {
  margin-top: 20px;
  min-height: 120px;
}

.comment-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--line);
}

.comment-title span {
  color: var(--ink);
  font-size: 13px;
  font-weight: 700;
}

.comment-title em {
  color: var(--ink-4);
  font-style: normal;
  font-size: 11.5px;
}

.comment-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 13px 0;
  border-bottom: 1px dashed var(--line);
}

.comment-item:last-child {
  border-bottom: none;
}

.comment-main {
  flex: 1;
  min-width: 0;
}

.comment-head {
  display: flex;
  align-items: center;
  gap: 10px;
}

.comment-name {
  color: var(--ink);
  font-size: 12.5px;
  font-weight: 600;
}

.comment-time {
  color: var(--ink-4);
  font-size: 11px;
}

.comment-text {
  margin: 5px 0 0;
  color: var(--ink-2);
  font-size: 12.5px;
  line-height: 1.7;
  word-break: break-word;
}

.comment-empty {
  padding: 40px 0;
  color: var(--ink-4);
  font-size: 12.5px;
  text-align: center;
}
</style>
