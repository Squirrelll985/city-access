<template>
  <div class="admin-page">
    <div class="page-head">
      <div>
        <h1>评论审核</h1>
        <p>评论提交后默认为待审核状态，通过后才会在文章详情页展示。</p>
      </div>
      <div class="page-head__actions">
        <el-button :loading="loading" @click="fetchList">
          <el-icon><Refresh /></el-icon>刷新
        </el-button>
      </div>
    </div>

    <div class="filter-bar">
      <el-input
        v-model="filters.keyword"
        placeholder="搜索评论内容或评论人"
        clearable
        @keyup.enter="handleSearch"
        @clear="handleSearch"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>

      <el-select v-model="filters.status" placeholder="审核状态" @change="handleSearch">
        <el-option label="全部状态" value="" />
        <el-option label="待审核" :value="0" />
        <el-option label="已通过" :value="1" />
        <el-option label="已拒绝" :value="2" />
      </el-select>

      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
      <div class="filter-bar__spacer"></div>
      <span class="muted comment-summary">共 {{ total }} 条评论</span>
    </div>

    <div class="table-panel">
      <el-table :data="list" v-loading="loading" row-key="commentId" empty-text="暂无评论">
        <el-table-column label="所属文章" min-width="200">
          <template #default="{ row }">
            <router-link
              v-if="row.articleId"
              :to="`/article/${row.articleId}`"
              target="_blank"
              class="article-link"
              :title="articleTitle(row)"
            >
              {{ articleTitle(row) }}
            </router-link>
            <span v-else class="muted">{{ articleTitle(row) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="评论人" width="130">
          <template #default="{ row }">
            <div class="commenter">
              <span class="commenter__avatar">{{ initial(row) }}</span>
              <span class="commenter__name">{{ nickname(row) }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="评论内容" min-width="260">
          <template #default="{ row }">
            <span class="comment-content" :title="row.content">{{ row.content }}</span>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="92">
          <template #default="{ row }">
            <el-tag :type="commentStatusMeta(row.status).type" effect="light" size="small">
              {{ commentStatusMeta(row.status).text }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="IP 地址" width="130">
          <template #default="{ row }">
            <span class="ip-text">{{ ipAddress(row) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="评论时间" width="150">
          <template #default="{ row }">
            <span class="time-text">{{ formatDateTime(createTime(row)) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <el-button
                v-if="Number(row.status) !== 1"
                link
                type="success"
                @click="audit(row, 1)"
              >
                通过
              </el-button>
              <el-button
                v-if="Number(row.status) !== 2"
                link
                type="warning"
                @click="audit(row, 2)"
              >
                拒绝
              </el-button>
              <el-button link type="danger" @click="removeComment(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-panel__footer">
        <span class="summary">
          第 {{ page }} 页 · 每页 {{ size }} 条 · 共 {{ total }} 条
        </span>
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="sizes, prev, pager, next"
          background
          @size-change="handleSizeChange"
          @current-change="fetchList"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  auditComment,
  deleteComment,
  getAdminComments
} from '@/api/comment'
import { commentStatusMeta, formatDateTime } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)

const filters = reactive({
  keyword: '',
  status: ''
})

function articleTitle(row) {
  return row.articleTitle || row.title || row.article?.title || '—'
}

function nickname(row) {
  return row.nickname || row.username || '匿名用户'
}

function initial(row) {
  return String(nickname(row)).trim().slice(0, 1)
}

function ipAddress(row) {
  return row.ip || row.ipAddress || row.clientIp || '—'
}

function createTime(row) {
  return row.createTime || row.createdAt || row.createAt || ''
}

async function fetchList() {
  loading.value = true
  const params = { page: page.value, size: size.value }
  if (filters.keyword.trim()) params.keyword = filters.keyword.trim()
  if (filters.status !== '' && filters.status !== null) {
    params.status = Number(filters.status)
  }
  try {
    const data = await getAdminComments(params)
    list.value = Array.isArray(data?.records) ? data.records : []
    total.value = Number(data?.total || 0)
  } catch (error) {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.value = 1
  fetchList()
}

function handleReset() {
  filters.keyword = ''
  filters.status = ''
  page.value = 1
  fetchList()
}

function handleSizeChange() {
  page.value = 1
  fetchList()
}

async function audit(row, status) {
  const label = status === 1 ? '通过' : '拒绝'
  if (status === 2) {
    try {
      await ElMessageBox.confirm(
        `确定拒绝「${nickname(row)}」的这条评论吗？拒绝后该评论不会在前台展示。`,
        '拒绝评论',
        {
          confirmButtonText: '拒绝',
          cancelButtonText: '取消',
          type: 'warning'
        }
      )
    } catch (error) {
      return
    }
  }
  try {
    await auditComment(row.commentId, status)
    ElMessage.success(`评论已${label}`)
    fetchList()
  } catch (error) {
    // 错误提示由拦截器统一处理
  }
}

async function removeComment(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除「${nickname(row)}」的这条评论吗？删除后不可恢复。`,
      '删除评论',
      {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning',
        confirmButtonClass: 'el-button--danger'
      }
    )
  } catch (error) {
    return
  }
  try {
    await deleteComment(row.commentId)
    ElMessage.success('评论已删除')
    if (list.value.length === 1 && page.value > 1) {
      page.value -= 1
    }
    fetchList()
  } catch (error) {
    // 错误提示由拦截器统一处理
  }
}

onMounted(fetchList)
</script>

<style scoped>
.comment-summary {
  font-size: 12.5px;
}

.article-link {
  display: block;
  overflow: hidden;
  max-width: 100%;
  font-size: 13px;
  color: var(--text-2);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.article-link:hover {
  color: var(--brand);
}

.commenter {
  display: flex;
  align-items: center;
  gap: 7px;
}

.commenter__avatar {
  display: grid;
  flex: none;
  width: 24px;
  height: 24px;
  place-items: center;
  border-radius: 50%;
  font-size: 10.5px;
  font-weight: 600;
  color: #fff;
  background: linear-gradient(135deg, #7d9cc9, #a9bedb);
}

.commenter__name {
  overflow: hidden;
  font-size: 12.5px;
  color: var(--text-2);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.comment-content {
  display: -webkit-box;
  overflow: hidden;
  font-size: 12.5px;
  line-height: 1.65;
  color: var(--text-2);
  overflow-wrap: anywhere;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.ip-text {
  font-family: var(--font-mono);
  font-size: 11.5px;
  color: var(--text-3);
}

.time-text {
  font-size: 12px;
  color: var(--text-3);
  font-variant-numeric: tabular-nums;
}

@media (max-width: 768px) {
  .filter-bar .el-input,
  .filter-bar .el-select {
    width: 100%;
  }

  .comment-summary {
    display: none;
  }

  .table-panel__footer {
    justify-content: center;
  }
}
</style>
