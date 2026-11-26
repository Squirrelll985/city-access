<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">文档管理</h1>
        <p class="page-desc">文档写入 MySQL 后异步切片并写入本地 Lucene HNSW 索引；向量数据不进入关系数据库。</p>
      </div>
      <div class="head-actions">
        <el-button @click="load">
          <el-icon><Refresh /></el-icon>刷新
        </el-button>
        <el-button type="primary" @click="$router.push('/documents/new')">
          <el-icon><Upload /></el-icon>上传文档
        </el-button>
      </div>
    </div>

    <section class="panel">
      <div class="filter-bar">
        <el-input v-model="filters.keyword" placeholder="按文档标题搜索" clearable style="width: 220px"
          @keyup.enter="search">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-tree-select v-model="filters.categoryId" :data="categoryTree" node-key="id" check-strictly clearable
          :props="{ label: 'name', children: 'children' }" placeholder="全部分类" style="width: 190px" />
        <el-select v-model="filters.status" placeholder="全部状态" clearable style="width: 140px">
          <el-option label="已上架" value="ONLINE" />
          <el-option label="已下架" value="OFFLINE" />
          <el-option label="待同步" value="PENDING" />
          <el-option label="同步失败" value="FAILED" />
        </el-select>
        <el-button type="primary" plain @click="search">
          <el-icon><Filter /></el-icon>筛选
        </el-button>
        <el-button text @click="reset">重置</el-button>
        <div class="filter-summary">共 {{ total }} 篇文档</div>
      </div>

      <div class="table-wrap">
        <el-table :data="records" v-loading="loading" row-key="id" style="width: 100%">
          <el-table-column label="文档" min-width="310">
            <template #default="{ row }">
              <div class="doc-cell">
                <div class="cover" :style="{ backgroundImage: `url(${row.coverUrl || '/covers/default.svg'})` }"></div>
                <div class="doc-copy">
                  <div class="doc-title">{{ row.title }}</div>
                  <div class="doc-summary two-line">{{ row.summary || '暂无摘要' }}</div>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="分类" prop="categoryName" width="120" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="statusType(row.status)" effect="light" size="small">{{ statusText(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="索引" width="100">
            <template #default="{ row }">
              <div class="index-cell">
                <span>{{ row.chunkCount }} 片</span>
                <small :class="syncClass(row)">{{ syncText(row) }}</small>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="浏览" prop="viewCount" width="76" align="center" />
          <el-table-column label="更新时间" width="150">
            <template #default="{ row }"><span class="time">{{ formatTime(row.updatedAt) }}</span></template>
          </el-table-column>
          <el-table-column label="操作" width="235" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="$router.push(`/documents/${row.id}/edit`)">编辑</el-button>
              <el-button link type="primary" @click="toggle(row)">{{ row.status === 'ONLINE' ? '下架' : '上架' }}</el-button>
              <el-button link type="primary" @click="resync(row)">重同步</el-button>
              <el-dropdown trigger="click" @command="(cmd) => more(cmd, row)">
                <el-button link type="info">更多<el-icon><ArrowDown /></el-icon></el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="logs">同步日志</el-dropdown-item>
                    <el-dropdown-item command="delete" divided>删除文档</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </template>
          </el-table-column>
        </el-table>
        <div v-if="!records.length" class="empty-hint">暂无符合条件的文档。</div>
      </div>

      <div class="pager">
        <el-pagination v-model:current-page="page" v-model:page-size="size" :total="total"
          :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background
          @current-change="load" @size-change="onSizeChange" />
      </div>
    </section>

    <el-dialog v-model="logDialog" title="RAG 同步日志" width="760px">
      <div class="log-doc">{{ currentDoc?.title }}</div>
      <el-table :data="logs" size="small">
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'SUCCESS' ? 'success' : row.status === 'RUNNING' ? 'warning' : 'danger'"
              effect="light" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="切片数" prop="chunkCount" width="90" />
        <el-table-column label="耗时" width="100">
          <template #default="{ row }">{{ row.durationMs ? `${row.durationMs} ms` : '-' }}</template>
        </el-table-column>
        <el-table-column label="开始时间" width="165">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="结束时间" width="165">
          <template #default="{ row }">{{ formatTime(row.finishedAt) }}</template>
        </el-table-column>
        <el-table-column label="错误信息" min-width="180">
          <template #default="{ row }"><span class="error-text">{{ row.errorMessage || '-' }}</span></template>
        </el-table-column>
      </el-table>
      <div v-if="!logs.length" class="empty-hint">暂无同步记录。</div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { categoryApi, documentApi } from '../api'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const categoryTree = ref([])
const filters = reactive({ keyword: '', categoryId: null, status: '' })
const logDialog = ref(false)
const logs = ref([])
const currentDoc = ref(null)

async function load() {
  loading.value = true
  try {
    const data = await documentApi.page({
      page: page.value,
      size: size.value,
      keyword: filters.keyword.trim() || undefined,
      categoryId: filters.categoryId || undefined,
      status: filters.status || undefined
    })
    records.value = data.records
    total.value = data.total
  } catch (error) {
    ElMessage.error(error.message || '文档加载失败')
  } finally {
    loading.value = false
  }
}

async function loadCategories() {
  try {
    categoryTree.value = await categoryApi.tree()
  } catch (error) {
    ElMessage.error(error.message || '分类加载失败')
  }
}

function search() {
  page.value = 1
  load()
}

function reset() {
  filters.keyword = ''
  filters.categoryId = null
  filters.status = ''
  page.value = 1
  load()
}

function onSizeChange() {
  page.value = 1
  load()
}

function statusType(status) {
  return { ONLINE: 'success', OFFLINE: 'info', PENDING: 'warning', FAILED: 'danger', DELETED: 'info' }[status] || 'info'
}

function statusText(status) {
  return { ONLINE: '已上架', OFFLINE: '已下架', PENDING: '待同步', FAILED: '同步失败', DELETED: '已删除' }[status] || status
}

function syncText(row) {
  if (row.syncStatus === 'RUNNING') return '同步中'
  if (row.syncStatus === 'FAILED' || row.status === 'FAILED') return '同步失败'
  if (row.chunkCount > 0) return '索引就绪'
  return '未索引'
}

function syncClass(row) {
  if (row.syncStatus === 'FAILED' || row.status === 'FAILED') return 'bad'
  if (row.chunkCount > 0) return 'ok'
  return 'pending'
}

async function toggle(row) {
  try {
    await documentApi.toggle(row.id)
    ElMessage.success(row.status === 'ONLINE' ? '文档已下架' : '文档已上架')
    load()
  } catch (error) {
    ElMessage.error(error.message || '操作失败')
  }
}

async function resync(row) {
  try {
    await documentApi.resync(row.id)
    ElMessage.success('已提交重新同步任务')
    load()
  } catch (error) {
    ElMessage.error(error.message || '操作失败')
  }
}

async function more(command, row) {
  if (command === 'logs') {
    currentDoc.value = row
    logDialog.value = true
    try {
      logs.value = await documentApi.logs(row.id)
    } catch (error) {
      ElMessage.error(error.message || '日志加载失败')
    }
    return
  }
  if (command === 'delete') {
    try {
      await ElMessageBox.confirm(`删除后《${row.title}》将不再被检索到，是否继续？`, '删除文档', {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning'
      })
      await documentApi.remove(row.id)
      ElMessage.success('文档已删除')
      load()
    } catch (error) {
      if (error !== 'cancel' && error !== 'close') {
        ElMessage.error(error.message || '删除失败')
      }
    }
  }
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

onMounted(() => {
  loadCategories()
  load()
})
</script>

<style scoped>
.head-actions {
  display: flex;
  gap: 10px;
}

.filter-summary {
  margin-left: auto;
  color: #85968e;
  font-size: 12px;
}

.doc-cell {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 5px 0;
}

.cover {
  flex: 0 0 74px;
  width: 74px;
  height: 50px;
  background-position: center;
  background-size: cover;
  border: 1px solid #e7efeb;
  border-radius: 7px;
}

.doc-copy {
  min-width: 0;
}

.doc-title {
  overflow: hidden;
  font-size: 13px;
  font-weight: 600;
  line-height: 1.5;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.doc-summary {
  margin-top: 3px;
  color: #8a9a92;
  font-size: 10px;
  line-height: 1.5;
}

.index-cell {
  display: flex;
  flex-direction: column;
  gap: 3px;
  font-size: 11px;
}

.index-cell small {
  font-size: 9px;
}

.index-cell .ok {
  color: #33846b;
}

.index-cell .bad {
  color: #b45656;
}

.index-cell .pending {
  color: #a67a3c;
}

.time {
  color: #6f8179;
  font-family: "Times New Roman", serif;
  font-size: 12px;
}

.log-doc {
  margin-bottom: 12px;
  padding: 10px 12px;
  color: #50655b;
  font-size: 13px;
  background: #f5f9f7;
  border-radius: 7px;
}

.error-text {
  color: #ad5b5b;
  font-size: 10px;
  line-height: 1.5;
}

@media (max-width: 1000px) {
  .filter-summary {
    display: none;
  }
}
</style>
