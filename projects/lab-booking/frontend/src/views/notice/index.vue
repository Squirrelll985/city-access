<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <div class="page-title">我的消息</div>
        <div class="page-desc">审批结果、预约提醒与系统通知都会在这里展示</div>
      </div>
      <div class="header-extra">
        <span class="unread-chip">
          未读 <b>{{ unreadCount }}</b> 条
        </span>
        <el-button :disabled="unreadCount === 0 || readAllLoading" :loading="readAllLoading" @click="handleReadAll">
          <el-icon><Check /></el-icon>全部已读
        </el-button>
      </div>
    </div>

    <PageCard :padding="false">
      <div class="notice-toolbar">
        <div class="toolbar-title">
          <span class="dot"></span>消息列表
          <span class="toolbar-count">共 {{ total }} 条</span>
        </div>
        <el-button text :loading="loading" @click="loadData">
          <el-icon><Refresh /></el-icon>刷新
        </el-button>
      </div>

      <div v-loading="loading" class="notice-list">
        <template v-if="notices.length">
          <article
            v-for="notice in notices"
            :key="notice.id"
            class="notice-item"
            :class="{ 'is-unread': isUnread(notice) }"
            @click="openNotice(notice)"
          >
            <div class="notice-icon" :class="`type-${(notice.type || 'SYSTEM').toLowerCase()}`">
              <el-icon><component :is="noticeIcon(notice.type)" /></el-icon>
            </div>

            <div class="notice-main">
              <div class="notice-head">
                <div class="notice-title">
                  <span v-if="isUnread(notice)" class="unread-dot"></span>
                  <span class="title-text">{{ notice.title || '系统消息' }}</span>
                  <el-tag
                    :type="getDict(NOTICE_TYPE_MAP, notice.type).type"
                    effect="plain"
                    size="small"
                  >
                    {{ getDict(NOTICE_TYPE_MAP, notice.type).label }}
                  </el-tag>
                </div>
                <span class="notice-time">{{ formatDateTime(notice.createTime) }}</span>
              </div>
              <p class="notice-content">{{ notice.content || '暂无内容' }}</p>
            </div>

            <div class="notice-actions" @click.stop>
              <el-button
                v-if="isUnread(notice)"
                type="primary"
                link
                size="small"
                @click="markRead(notice)"
              >
                标记已读
              </el-button>
              <el-button type="primary" link size="small" @click="openNotice(notice)">查看</el-button>
            </div>
          </article>
        </template>
        <EmptyState v-else-if="!loading" description="暂无消息，审批结果会第一时间通知你" />
      </div>

      <div class="pagination-inner">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          :layout="isMobile ? 'prev, pager, next' : 'total, sizes, prev, pager, next, jumper'"
          background
          @current-change="loadData"
          @size-change="handleSizeChange"
        />
      </div>
    </PageCard>

    <!-- 消息详情 -->
    <el-dialog v-model="detailVisible" title="消息详情" width="560px">
      <div v-if="activeNotice" class="notice-detail">
        <div class="detail-title-row">
          <h3>{{ activeNotice.title || '系统消息' }}</h3>
          <el-tag :type="getDict(NOTICE_TYPE_MAP, activeNotice.type).type" effect="light">
            {{ getDict(NOTICE_TYPE_MAP, activeNotice.type).label }}
          </el-tag>
        </div>
        <div class="detail-time">
          <el-icon><Clock /></el-icon>
          {{ formatDateTimeFull(activeNotice.createTime) }}
        </div>
        <div class="detail-content">{{ activeNotice.content || '暂无内容' }}</div>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageCard from '@/components/PageCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import {
  getNotices,
  getUnreadCount,
  readNotice,
  readAllNotices
} from '@/api/notice'
import { NOTICE_TYPE_MAP, getDict } from '@/utils/dict'
import { formatDateTime, formatDateTimeFull } from '@/utils/format'
import { isMobile as isMobileRef } from '@/utils/device'

const isMobile = computed(() => isMobileRef.value)

const notices = ref([])
const total = ref(0)
const loading = ref(false)
const unreadCount = ref(0)
const readAllLoading = ref(false)
const page = ref(1)
const size = ref(10)

const detailVisible = ref(false)
const activeNotice = ref(null)

function isUnread(notice) {
  return notice.isRead === 0 || notice.isRead === false || notice.read === 0
}

function noticeIcon(type) {
  return getDict(NOTICE_TYPE_MAP, type).icon || 'Bell'
}

async function loadData() {
  loading.value = true
  try {
    const data = await getNotices({ page: page.value, size: size.value })
    notices.value = data?.records || []
    total.value = data?.total || 0
    try {
      const count = await getUnreadCount()
      unreadCount.value = typeof count === 'number' ? count : count?.count ?? 0
    } catch (e) {
      unreadCount.value = notices.value.filter((item) => isUnread(item)).length
    }
  } catch (e) {
    notices.value = []
    total.value = 0
    unreadCount.value = 0
  } finally {
    loading.value = false
  }
}

function handleSizeChange() {
  page.value = 1
  loadData()
}

async function markRead(notice) {
  if (!isUnread(notice)) return
  try {
    await readNotice(notice.id)
    notice.isRead = 1
    unreadCount.value = Math.max(0, unreadCount.value - 1)
    window.dispatchEvent(new CustomEvent('notices:changed'))
    ElMessage.success('已标记为已读')
  } catch (e) {
    // 统一错误提示
  }
}

async function openNotice(notice) {
  activeNotice.value = notice
  detailVisible.value = true
  if (isUnread(notice)) {
    markRead(notice)
  }
}

async function handleReadAll() {
  try {
    await ElMessageBox.confirm('确定将全部消息标记为已读吗？', '全部已读', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'info'
    })
  } catch (e) {
    return
  }
  readAllLoading.value = true
  try {
    await readAllNotices()
    notices.value = notices.value.map((item) => ({ ...item, isRead: 1 }))
    unreadCount.value = 0
    window.dispatchEvent(new CustomEvent('notices:changed'))
    ElMessage.success('已全部标记为已读')
  } catch (e) {
    // 统一错误提示
  } finally {
    readAllLoading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.header-extra {
  display: flex;
  align-items: center;
  gap: 10px;
}

.unread-chip {
  font-size: 12px;
  color: var(--text-sub);
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 20px;
  padding: 7px 14px;
}

.unread-chip b {
  color: #f56c6c;
  font-size: 14px;
}

.notice-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 20px;
  border-bottom: 1px solid var(--border-light);
}

.toolbar-title {
  display: flex;
  align-items: center;
  font-size: 14px;
  font-weight: 600;
  color: #24334b;
}

.toolbar-count {
  margin-left: 8px;
  font-size: 12px;
  font-weight: 400;
  color: var(--text-muted);
}

.notice-list {
  min-height: 220px;
  padding: 6px 20px;
}

.notice-item {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 16px 8px;
  border-bottom: 1px solid var(--border-light);
  cursor: pointer;
  transition: background 0.18s ease;
  border-radius: 6px;
}

.notice-item:hover {
  background: #f8fbff;
}

.notice-item:last-child {
  border-bottom: none;
}

.notice-icon {
  width: 40px;
  height: 40px;
  border-radius: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 19px;
  flex-shrink: 0;
  background: #eef4ff;
  color: #5b86e5;
}

.notice-icon.type-audit {
  background: #fff6e6;
  color: #e6a23c;
}

.notice-icon.type-remind {
  background: #e8f9f3;
  color: #21a675;
}

.notice-main {
  flex: 1;
  min-width: 0;
}

.notice-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.notice-title {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  flex-wrap: wrap;
}

.title-text {
  font-size: 14px;
  color: #5a6b82;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 460px;
}

.notice-item.is-unread .title-text {
  color: #1b2a42;
  font-weight: 700;
}

.unread-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #f56c6c;
  flex-shrink: 0;
  box-shadow: 0 0 0 3px rgba(245, 108, 108, 0.14);
}

.notice-time {
  font-size: 12px;
  color: var(--text-muted);
  flex-shrink: 0;
}

.notice-content {
  margin-top: 7px;
  font-size: 12px;
  line-height: 1.7;
  color: var(--text-sub);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.notice-item.is-unread .notice-content {
  color: #44546a;
}

.notice-actions {
  display: flex;
  align-items: center;
  gap: 2px;
  flex-shrink: 0;
  padding-top: 2px;
}

.pagination-inner {
  display: flex;
  justify-content: flex-end;
  padding: 14px 20px 20px;
  border-top: 1px solid var(--border-light);
}

.notice-detail .detail-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.detail-title-row h3 {
  font-size: 17px;
  font-weight: 700;
  color: #17253d;
}

.detail-time {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 10px;
  font-size: 12px;
  color: var(--text-muted);
}

.detail-content {
  margin-top: 18px;
  padding: 16px;
  background: #f8fafd;
  border: 1px solid var(--border-light);
  border-radius: 8px;
  font-size: 13px;
  line-height: 2;
  color: #3c4d64;
  white-space: pre-wrap;
  word-break: break-word;
  max-height: 360px;
  overflow-y: auto;
}

@media (max-width: 768px) {
  .notice-toolbar {
    padding: 6px 12px 0;
  }
  .notice-list {
    padding: 6px 12px;
  }
  .notice-item {
    flex-wrap: wrap;
    gap: 10px;
  }
  .notice-actions {
    width: 100%;
    justify-content: flex-end;
  }
  .title-text {
    max-width: 190px;
  }
  .notice-time {
    display: none;
  }
  .pagination-inner {
    justify-content: center;
    padding: 12px;
  }
}
</style>
