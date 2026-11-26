<template>
  <div class="admin-page">
    <div class="page-head">
      <div>
        <h1>文章管理</h1>
        <p>管理全部文章，支持按标题与状态筛选，以及发布、下架、置顶与删除操作。</p>
      </div>
      <div class="page-head__actions">
        <el-button :loading="loading" @click="fetchList">
          <el-icon><Refresh /></el-icon>刷新
        </el-button>
        <el-button type="primary" @click="goCreate">
          <el-icon><EditPen /></el-icon>写文章
        </el-button>
      </div>
    </div>

    <div class="filter-bar">
      <el-input
        v-model="filters.keyword"
        placeholder="按标题关键字搜索"
        clearable
        @keyup.enter="handleSearch"
        @clear="handleSearch"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>

      <el-select v-model="filters.status" placeholder="文章状态" @change="handleSearch">
        <el-option label="全部状态" value="" />
        <el-option label="草稿" :value="0" />
        <el-option label="待审核" :value="1" />
        <el-option label="已发布" :value="2" />
        <el-option label="已下架" :value="3" />
      </el-select>

      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
      <div class="filter-bar__spacer"></div>
      <span class="muted filter-summary">共 {{ total }} 篇文章</span>
    </div>

    <div class="table-panel">
      <el-table :data="list" v-loading="loading" row-key="articleId" empty-text="暂无文章">
        <el-table-column label="标题" min-width="300">
          <template #default="{ row }">
            <div class="table-title">
              <span class="table-cover">
                <img
                  v-if="row.coverImage"
                  :src="row.coverImage"
                  :alt="row.title"
                  @error="handleCoverError($event)"
                />
                <span v-else class="table-cover__placeholder">
                  {{ coverInitial(row) }}
                </span>
              </span>
              <span class="table-title__text">
                <button type="button" class="title-link" @click="goEdit(row)">
                  {{ row.title }}
                </button>
                <small>{{ row.summary ? summaryText(row.summary) : '暂无摘要' }}</small>
              </span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="分类" width="120">
          <template #default="{ row }">
            <span class="category-text">{{ row.categoryName || '未分类' }}</span>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusMeta(row.status).type" effect="light" size="small">
              {{ statusMeta(row.status).text }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="置顶" width="80" align="center">
          <template #default="{ row }">
            <el-switch
              :model-value="Number(row.isTop) === 1"
              :loading="topLoadingId === row.articleId"
              size="small"
              @change="(value) => toggleTop(row, value)"
            />
          </template>
        </el-table-column>

        <el-table-column label="阅读量" width="92" align="right">
          <template #default="{ row }">
            <span class="view-count">{{ formatNumber(row.viewCount) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="发布时间" width="120">
          <template #default="{ row }">
            <span class="time-text">{{ formatDate(row.publishTime) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="188" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <el-button link type="primary" @click="goEdit(row)">编辑</el-button>
              <el-button
                link
                :type="Number(row.status) === 2 ? 'warning' : 'success'"
                @click="togglePublish(row)"
              >
                {{ Number(row.status) === 2 ? '下架' : '发布' }}
              </el-button>
              <el-button link type="danger" @click="removeArticle(row)">删除</el-button>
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
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  deleteArticle,
  getAdminArticles,
  updateArticleStatus,
  updateArticleTop
} from '@/api/adminArticle'
import {
  formatDate,
  formatNumber,
  statusMeta,
  stripHtml,
  truncate
} from '@/utils/format'

const router = useRouter()

const loading = ref(false)
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const topLoadingId = ref(null)

const filters = reactive({
  keyword: '',
  status: ''
})

function coverInitial(row) {
  const source = row.categoryName || row.title || '博'
  return String(source).trim().slice(0, 1)
}

function summaryText(summary) {
  return truncate(stripHtml(summary), 40)
}

function handleCoverError(event) {
  event.target.style.display = 'none'
}

async function fetchList() {
  loading.value = true
  const params = { page: page.value, size: size.value }
  if (filters.keyword.trim()) params.keyword = filters.keyword.trim()
  if (filters.status !== '' && filters.status !== null) {
    params.status = Number(filters.status)
  }
  try {
    const data = await getAdminArticles(params)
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

function goCreate() {
  router.push({ name: 'AdminArticleEdit' })
}

function goEdit(row) {
  try {
    sessionStorage.setItem(
      `admin-article-cache-${row.articleId}`,
      JSON.stringify(row)
    )
  } catch (error) {
    // 忽略缓存写入失败，编辑页仍会尝试通过接口加载
  }
  router.push({ name: 'AdminArticleEdit', params: { id: row.articleId } })
}

async function toggleTop(row, value) {
  topLoadingId.value = row.articleId
  try {
    await updateArticleTop(row.articleId, value ? 1 : 0)
    row.isTop = value ? 1 : 0
    ElMessage.success(value ? '已置顶该文章' : '已取消置顶')
  } catch (error) {
    // 失败时保持原状态，提示由拦截器处理
  } finally {
    topLoadingId.value = null
  }
}

async function togglePublish(row) {
  const isPublished = Number(row.status) === 2
  const nextStatus = isPublished ? 3 : 2
  try {
    await ElMessageBox.confirm(
      isPublished
        ? `确定下架文章「${row.title}」吗？下架后前台将不再展示。`
        : `确定发布文章「${row.title}」吗？发布后前台立即可见。`,
      isPublished ? '下架文章' : '发布文章',
      {
        confirmButtonText: isPublished ? '下架' : '发布',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
  } catch (error) {
    return
  }
  try {
    await updateArticleStatus(row.articleId, nextStatus)
    row.status = nextStatus
    ElMessage.success(isPublished ? '文章已下架' : '文章已发布')
    fetchList()
  } catch (error) {
    // 提示由拦截器处理
  }
}

async function removeArticle(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除文章「${row.title}」吗？该操作为逻辑删除，删除后内容将不再展示。`,
      '删除文章',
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
    await deleteArticle(row.articleId)
    ElMessage.success('文章已删除')
    if (list.value.length === 1 && page.value > 1) {
      page.value -= 1
    }
    fetchList()
  } catch (error) {
    // 提示由拦截器处理
  }
}

onMounted(fetchList)
</script>

<style scoped>
.filter-summary {
  font-size: 12.5px;
}

.title-link {
  display: block;
  overflow: hidden;
  max-width: 100%;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text);
  text-align: left;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color 0.18s ease;
}

.title-link:hover {
  color: var(--brand);
}

.category-text {
  font-size: 13px;
  color: var(--text-2);
}

.view-count {
  font-size: 13px;
  color: var(--text-2);
  font-variant-numeric: tabular-nums;
}

.time-text {
  font-size: 12.5px;
  color: var(--text-3);
  font-variant-numeric: tabular-nums;
}

.table-panel :deep(.el-table__fixed-right) {
  box-shadow: -6px 0 16px rgba(24, 39, 75, 0.04);
}

@media (max-width: 768px) {
  .filter-bar .el-input,
  .filter-bar .el-select {
    width: 100%;
  }

  .table-panel__footer {
    justify-content: center;
  }

  .filter-summary {
    display: none;
  }
}
</style>
