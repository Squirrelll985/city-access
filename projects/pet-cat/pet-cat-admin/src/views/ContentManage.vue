<template>
  <div class="content-manage">
    <div class="page-head">
      <h2>内容维护</h2>
      <p>管理首页轮播、平台公告与用户留言反馈</p>
    </div>

    <el-tabs v-model="activeTab" class="main-tabs">
      <!-- 轮播图 -->
      <el-tab-pane label="轮播图" name="banners">
        <div class="panel">
          <div class="panel-head">
            <h3>首页轮播</h3>
            <div class="head-actions">
              <span class="hint">共 {{ banners.length }} 张，建议尺寸 1600 × 640</span>
              <el-button type="primary" :icon="Plus" @click="openCreateBanner">新增轮播</el-button>
            </div>
          </div>

          <div v-loading="bannerLoading" class="banner-panel">
            <div v-if="banners.length" class="banner-grid">
              <div v-for="item in banners" :key="item.id" class="banner-card">
                <div class="banner-thumb">
                  <img v-if="item.image" :src="item.image" alt="" />
                  <span v-else class="banner-empty">暂无图片</span>
                  <span class="banner-badge" :class="{ off: item.status !== 1 }">
                    {{ item.status === 1 ? '显示中' : '已隐藏' }}
                  </span>
                </div>
                <div class="banner-body">
                  <div class="banner-title">{{ item.title || '未命名轮播' }}</div>
                  <div class="banner-sub">{{ item.subtitle || '暂无副标题' }}</div>
                  <div class="banner-meta">
                    <span>排序 {{ item.sort ?? 0 }}</span>
                    <div class="banner-switch">
                      <el-switch
                        :model-value="item.status === 1"
                        @change="(val) => toggleBanner(item, val)"
                      />
                      <span>{{ item.status === 1 ? '显示' : '隐藏' }}</span>
                    </div>
                  </div>
                  <div class="banner-actions">
                    <el-button link type="primary" @click="openEditBanner(item)">编辑</el-button>
                    <el-button link type="danger" @click="removeBanner(item)">删除</el-button>
                  </div>
                </div>
              </div>
            </div>
            <div v-else-if="!bannerLoading" class="empty-block">
              <el-icon><Picture /></el-icon>
              <p>还没有轮播图，先上传一张首页大图吧</p>
            </div>
          </div>
        </div>
      </el-tab-pane>

      <!-- 公告 -->
      <el-tab-pane label="平台公告" name="notices">
        <div class="panel">
          <div class="toolbar">
            <span class="section-label">公告列表</span>
            <div class="grow"></div>
            <el-button type="primary" :icon="Plus" @click="openCreateNotice">发布公告</el-button>
          </div>

          <el-table v-loading="noticeLoading" :data="notices" style="width: 100%">
            <el-table-column label="公告标题" min-width="220">
              <template #default="{ row }">
                <div class="cell-title">{{ row.title }}</div>
              </template>
            </el-table-column>
            <el-table-column label="公告内容" min-width="320">
              <template #default="{ row }">
                <div class="notice-content">{{ row.content || '—' }}</div>
              </template>
            </el-table-column>
            <el-table-column label="发布时间" width="170">
              <template #default="{ row }">
                <span class="time-text">{{ row.createTime || '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="132" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openEditNotice(row)">编辑</el-button>
                <el-button link type="danger" @click="removeNotice(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>

      <!-- 留言反馈 -->
      <el-tab-pane label="留言反馈" name="feedbacks">
        <div class="panel">
          <div class="toolbar">
            <span class="section-label">用户留言</span>
            <div class="grow"></div>
            <span class="toolbar-hint">待回复 {{ pendingCount }} 条</span>
          </div>

          <div v-loading="feedbackLoading" class="feedback-panel">
            <div v-for="item in feedbacks" :key="item.id" class="fb-card">
              <div class="fb-head">
                <span class="fb-user">用户 #{{ item.userId }}</span>
                <span class="dot-tag" :class="item.status === 1 ? 'ok' : 'warn'">
                  <i></i>{{ item.status === 1 ? '已回复' : '待回复' }}
                </span>
                <span class="fb-time">{{ item.createTime || '—' }}</span>
              </div>

              <p class="fb-content">{{ item.content }}</p>

              <div class="fb-contact">
                <span>联系方式</span>
                <em>{{ item.contact || '用户未留联系方式' }}</em>
              </div>

              <div v-if="item.status === 1" class="fb-reply">
                <span class="fb-reply-label">平台回复</span>
                <p>{{ item.reply }}</p>
              </div>

              <div v-else class="fb-reply-form">
                <el-input
                  v-model="drafts[item.id]"
                  type="textarea"
                  :rows="2"
                  maxlength="200"
                  show-word-limit
                  placeholder="填写回复内容，回复后可展示给用户"
                />
                <el-button type="primary" :loading="replyingId === item.id" @click="submitReply(item)">
                  提交回复
                </el-button>
              </div>
            </div>

            <div v-if="!feedbacks.length && !feedbackLoading" class="empty-block">
              <el-icon><ChatLineSquare /></el-icon>
              <p>暂时没有用户留言</p>
            </div>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 轮播编辑 -->
    <el-dialog
      v-model="bannerDialog"
      :title="bannerForm.id ? '编辑轮播图' : '新增轮播图'"
      width="560px"
      :close-on-click-modal="false"
      @closed="resetBannerForm"
    >
      <el-form ref="bannerFormRef" :model="bannerForm" :rules="bannerRules" label-width="86px">
        <el-form-item label="轮播图片" prop="image">
          <div class="upload-field">
            <div class="banner-preview">
              <img v-if="bannerForm.image" :src="bannerForm.image" alt="" />
              <span v-else class="banner-empty">暂无图片</span>
            </div>
            <div class="upload-actions">
              <el-upload
                :show-file-list="false"
                :disabled="bannerUploading"
                accept="image/*"
                :http-request="uploadBanner"
              >
                <el-button plain :loading="bannerUploading">上传图片</el-button>
              </el-upload>
              <el-button v-if="bannerForm.image" link type="danger" @click="bannerForm.image = ''">移除</el-button>
              <p class="field-tip">建议尺寸 1600 × 640，支持 JPG / PNG</p>
            </div>
          </div>
        </el-form-item>

        <el-form-item label="主标题">
          <el-input v-model="bannerForm.title" placeholder="例如：让领养代替购买" maxlength="30" />
        </el-form-item>

        <el-form-item label="副标题">
          <el-input v-model="bannerForm.subtitle" placeholder="补充一句说明文字" maxlength="50" />
        </el-form-item>

        <div class="form-row">
          <el-form-item label="跳转链接">
            <el-input v-model="bannerForm.link" placeholder="例如：#/cats" maxlength="120" />
          </el-form-item>
          <el-form-item label="排序" label-width="56px">
            <el-input-number v-model="bannerForm.sort" :min="0" :max="999" controls-position="right" style="width: 100%" />
          </el-form-item>
        </div>

        <el-form-item label="显示状态">
          <el-radio-group v-model="bannerForm.status">
            <el-radio :value="1">首页显示</el-radio>
            <el-radio :value="0">暂不显示</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="bannerDialog = false">取消</el-button>
        <el-button type="primary" :loading="bannerSaving" @click="submitBanner">保存轮播</el-button>
      </template>
    </el-dialog>

    <!-- 公告编辑 -->
    <el-dialog
      v-model="noticeDialog"
      :title="noticeForm.id ? '编辑公告' : '发布公告'"
      width="560px"
      :close-on-click-modal="false"
      @closed="resetNoticeForm"
    >
      <el-form ref="noticeFormRef" :model="noticeForm" :rules="noticeRules" label-width="76px">
        <el-form-item label="公告标题" prop="title">
          <el-input v-model="noticeForm.title" placeholder="例如：五一假期寄养服务安排" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item label="公告内容" prop="content">
          <el-input
            v-model="noticeForm.content"
            type="textarea"
            :rows="7"
            maxlength="1000"
            show-word-limit
            placeholder="填写公告正文，用户可在「平台公告」中查看"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="noticeDialog = false">取消</el-button>
        <el-button type="primary" :loading="noticeSaving" @click="submitNotice">保存公告</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ChatLineSquare, Picture, Plus } from '@element-plus/icons-vue'
import {
  deleteBanner,
  deleteNotice,
  getBanners,
  getFeedbacks,
  getNotices,
  replyFeedback,
  saveBanner,
  saveNotice,
  uploadImage
} from '../api'

defineOptions({ name: 'ContentManage' })

const activeTab = ref('banners')

/* ---------------- 轮播 ---------------- */
const banners = ref([])
const bannerLoading = ref(false)
const bannerDialog = ref(false)
const bannerSaving = ref(false)
const bannerUploading = ref(false)
const bannerFormRef = ref(null)

const emptyBanner = () => ({ id: null, title: '', subtitle: '', image: '', link: '', sort: 0, status: 1 })
const bannerForm = reactive(emptyBanner())

const bannerRules = {
  image: [{ required: true, message: '请上传轮播图片', trigger: 'change' }],
  title: [{ required: true, message: '请填写轮播主标题', trigger: 'blur' }]
}

async function loadBanners() {
  bannerLoading.value = true
  try {
    const res = await getBanners()
    banners.value = res.data || []
  } catch (e) {
    banners.value = []
  } finally {
    bannerLoading.value = false
  }
}

function resetBannerForm() {
  Object.assign(bannerForm, emptyBanner())
  bannerFormRef.value?.clearValidate()
}

function openCreateBanner() {
  Object.assign(bannerForm, emptyBanner())
  bannerDialog.value = true
}

function openEditBanner(row) {
  Object.assign(bannerForm, emptyBanner(), {
    id: row.id,
    title: row.title || '',
    subtitle: row.subtitle || '',
    image: row.image || '',
    link: row.link || '',
    sort: row.sort ?? 0,
    status: row.status ?? 1
  })
  bannerDialog.value = true
}

async function uploadBanner(options) {
  const data = new FormData()
  data.append('file', options.file)
  bannerUploading.value = true
  try {
    const res = await uploadImage(data)
    bannerForm.image = res.data?.url || ''
    ElMessage.success('图片已上传')
    return bannerForm.image
  } finally {
    bannerUploading.value = false
  }
}

async function submitBanner() {
  if (!bannerFormRef.value) return
  try {
    await bannerFormRef.value.validate()
  } catch (e) {
    return
  }
  bannerSaving.value = true
  try {
    await saveBanner({ ...bannerForm })
    ElMessage.success(bannerForm.id ? '轮播已更新' : '轮播已添加')
    bannerDialog.value = false
    loadBanners()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  } finally {
    bannerSaving.value = false
  }
}

async function toggleBanner(row, checked) {
  try {
    await saveBanner({ ...row, status: checked ? 1 : 0 })
    row.status = checked ? 1 : 0
    ElMessage.success(checked ? '已设为首页显示' : '已隐藏该轮播')
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  }
}

async function removeBanner(row) {
  try {
    await ElMessageBox.confirm('确定删除这张轮播图吗？删除后不可恢复。', '删除轮播', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteBanner(row.id)
    ElMessage.success('已删除')
    loadBanners()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  }
}

/* ---------------- 公告 ---------------- */
const notices = ref([])
const noticeLoading = ref(false)
const noticeDialog = ref(false)
const noticeSaving = ref(false)
const noticeFormRef = ref(null)
const noticeForm = reactive({ id: null, title: '', content: '' })

const noticeRules = {
  title: [{ required: true, message: '请填写公告标题', trigger: 'blur' }],
  content: [{ required: true, message: '请填写公告内容', trigger: 'blur' }]
}

async function loadNotices() {
  noticeLoading.value = true
  try {
    const res = await getNotices()
    notices.value = res.data || []
  } catch (e) {
    notices.value = []
  } finally {
    noticeLoading.value = false
  }
}

function resetNoticeForm() {
  noticeForm.id = null
  noticeForm.title = ''
  noticeForm.content = ''
  noticeFormRef.value?.clearValidate()
}

function openCreateNotice() {
  resetNoticeForm()
  noticeDialog.value = true
}

function openEditNotice(row) {
  noticeForm.id = row.id
  noticeForm.title = row.title || ''
  noticeForm.content = row.content || ''
  noticeDialog.value = true
}

async function submitNotice() {
  if (!noticeFormRef.value) return
  try {
    await noticeFormRef.value.validate()
  } catch (e) {
    return
  }
  noticeSaving.value = true
  try {
    await saveNotice({ ...noticeForm })
    ElMessage.success(noticeForm.id ? '公告已更新' : '公告已发布')
    noticeDialog.value = false
    loadNotices()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  } finally {
    noticeSaving.value = false
  }
}

async function removeNotice(row) {
  try {
    await ElMessageBox.confirm(`确定删除公告「${row.title}」吗？`, '删除公告', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteNotice(row.id)
    ElMessage.success('已删除')
    loadNotices()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  }
}

/* ---------------- 留言反馈 ---------------- */
const feedbacks = ref([])
const feedbackLoading = ref(false)
const replyingId = ref(null)
const drafts = reactive({})

const pendingCount = computed(() => feedbacks.value.filter((item) => item.status !== 1).length)

async function loadFeedbacks() {
  feedbackLoading.value = true
  try {
    const res = await getFeedbacks()
    feedbacks.value = res.data || []
  } catch (e) {
    feedbacks.value = []
  } finally {
    feedbackLoading.value = false
  }
}

async function submitReply(item) {
  const reply = String(drafts[item.id] || '').trim()
  if (!reply) {
    ElMessage.warning('请填写回复内容')
    return
  }
  replyingId.value = item.id
  try {
    await replyFeedback(item.id, { reply })
    ElMessage.success('回复已提交')
    drafts[item.id] = ''
    loadFeedbacks()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  } finally {
    replyingId.value = null
  }
}

onMounted(() => {
  loadBanners()
  loadNotices()
  loadFeedbacks()
})
</script>

<style scoped>
.main-tabs :deep(.el-tabs__header) {
  margin-bottom: 16px;
}

.main-tabs :deep(.el-tabs__nav-wrap::after) {
  background-color: var(--line);
}

.head-actions {
  display: flex;
  align-items: center;
  gap: 16px;
}

.section-label {
  color: var(--ink);
  font-size: 13.5px;
  font-weight: 700;
}

.toolbar-hint {
  color: var(--ink-4);
  font-size: 12px;
}

/* ---------------- 轮播 ---------------- */
.banner-panel {
  padding: 18px 20px 20px;
  min-height: 180px;
}

.banner-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.banner-card {
  overflow: hidden;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: #fff;
  transition: box-shadow 0.2s, transform 0.2s;
}

.banner-card:hover {
  box-shadow: 0 8px 20px rgba(60, 46, 32, 0.08);
  transform: translateY(-2px);
}

.banner-thumb {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  aspect-ratio: 16 / 9;
  background: #f4efe7;
}

.banner-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.banner-empty {
  color: var(--ink-4);
  font-size: 11.5px;
}

.banner-badge {
  position: absolute;
  top: 9px;
  left: 9px;
  padding: 2px 8px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.92);
  color: var(--sage);
  font-size: 10.5px;
  font-weight: 600;
}

.banner-badge.off {
  color: var(--ink-3);
}

.banner-body {
  padding: 12px 14px 10px;
}

.banner-title {
  overflow: hidden;
  color: var(--ink);
  font-size: 13.5px;
  font-weight: 700;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.banner-sub {
  overflow: hidden;
  margin-top: 4px;
  color: var(--ink-3);
  font-size: 11.5px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.banner-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 11px;
  padding-top: 10px;
  border-top: 1px dashed var(--line);
  color: var(--ink-4);
  font-size: 11.5px;
}

.banner-switch {
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--ink-3);
}

.banner-actions {
  display: flex;
  justify-content: flex-end;
  gap: 2px;
  margin-top: 4px;
}

/* ---------------- 公告 ---------------- */
.notice-content {
  display: -webkit-box;
  overflow: hidden;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  color: var(--ink-2);
  font-size: 12.5px;
  line-height: 1.7;
}

.time-text {
  color: var(--ink-3);
  font-size: 12.5px;
}

/* ---------------- 留言 ---------------- */
.feedback-panel {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
  padding: 18px 20px 20px;
  min-height: 160px;
}

.fb-card {
  padding: 16px 17px;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: #fff;
}

.fb-head {
  display: flex;
  align-items: center;
  gap: 10px;
}

.fb-user {
  color: var(--ink);
  font-size: 13px;
  font-weight: 600;
}

.fb-time {
  margin-left: auto;
  color: var(--ink-4);
  font-size: 11px;
}

.fb-content {
  margin: 11px 0 0;
  color: var(--ink-2);
  font-size: 13px;
  line-height: 1.8;
  white-space: pre-wrap;
  word-break: break-word;
}

.fb-contact {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 10px;
  color: var(--ink-4);
  font-size: 11.5px;
}

.fb-contact em {
  color: var(--ink-2);
  font-style: normal;
  font-family: "Times New Roman", Georgia, serif;
  font-size: 12.5px;
}

.fb-reply {
  margin-top: 12px;
  padding: 11px 13px;
  border-radius: 9px;
  background: #f7f9f5;
}

.fb-reply-label {
  color: var(--sage);
  font-size: 11.5px;
  font-weight: 600;
}

.fb-reply p {
  margin: 5px 0 0;
  color: var(--ink-2);
  font-size: 12.5px;
  line-height: 1.7;
}

.fb-reply-form {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 10px;
  margin-top: 12px;
}

.fb-reply-form :deep(.el-textarea) {
  width: 100%;
}

/* ---------------- 通用空态 ---------------- */
.empty-block {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 48px 0;
  color: var(--ink-4);
}

.empty-block .el-icon {
  font-size: 30px;
  color: #d6cbba;
}

.empty-block p {
  margin: 0;
  font-size: 12.5px;
}

/* ---------------- 表单 ---------------- */
.upload-field {
  display: flex;
  align-items: flex-start;
  gap: 16px;
}

.banner-preview {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 168px;
  height: 96px;
  overflow: hidden;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #faf7f2;
}

.banner-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.upload-actions {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 8px;
  padding-top: 2px;
}

.upload-actions :deep(.el-button + .el-button) {
  margin-left: 0;
}

.field-tip {
  margin: 0;
  color: var(--ink-4);
  font-size: 11.5px;
  line-height: 1.6;
}

.form-row {
  display: grid;
  grid-template-columns: 1.7fr 1fr;
  column-gap: 14px;
}

@media (max-width: 1280px) {
  .banner-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .feedback-panel {
    grid-template-columns: 1fr;
  }
}
</style>
