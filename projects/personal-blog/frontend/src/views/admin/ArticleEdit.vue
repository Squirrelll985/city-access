<template>
  <div class="admin-page editor-page">
    <div class="page-head">
      <div>
        <h1>{{ isEdit ? '编辑文章' : '写文章' }}</h1>
        <p>
          {{ isEdit
            ? '修改文章信息与正文，保存后立即生效。'
            : '填写文章信息，可先保存为草稿，确认无误后再发布。' }}
        </p>
      </div>
      <div class="page-head__actions">
        <el-button @click="goBack">
          <el-icon><ArrowLeft /></el-icon>返回列表
        </el-button>
        <el-button
          type="primary"
          :loading="saving"
          :disabled="!canSave"
          @click="submit"
        >
          <el-icon><Check /></el-icon>保存文章
        </el-button>
      </div>
    </div>

    <el-alert
      v-if="loadWarning"
      class="load-warning"
      type="warning"
      :closable="false"
      show-icon
    >
      <template #title>正文未能加载</template>
      <p class="load-warning__text">{{ loadWarning }}</p>
      <el-checkbox v-if="!contentLoaded" v-model="allowOverwrite" class="load-warning__check">
        我已知晓：继续保存将覆盖原有正文
      </el-checkbox>
    </el-alert>

    <el-form
      ref="formRef"
      v-loading="loading"
      :model="form"
      :rules="rules"
      label-position="top"
      class="article-form"
    >
      <div class="editor-layout">
        <div class="editor-main">
          <section class="form-card">
            <div class="form-card__head">
              <h2>基本信息</h2>
              <p>标题与摘要会展示在文章列表与搜索结果中。</p>
            </div>

            <el-form-item label="文章标题" prop="title">
              <el-input
                v-model="form.title"
                size="large"
                maxlength="100"
                show-word-limit
                placeholder="请输入文章标题"
              />
            </el-form-item>

            <el-form-item label="文章摘要" prop="summary">
              <el-input
                v-model="form.summary"
                type="textarea"
                :rows="3"
                maxlength="200"
                show-word-limit
                resize="none"
                placeholder="用一两句话概括文章内容，将展示在文章卡片中"
              />
            </el-form-item>

            <div class="form-row form-row--2">
              <el-form-item label="所属分类" prop="categoryId">
                <el-select
                  v-model="form.categoryId"
                  placeholder="请选择分类"
                  clearable
                  style="width: 100%"
                >
                  <el-option
                    v-for="category in categories"
                    :key="category.categoryId"
                    :label="category.name"
                    :value="category.categoryId"
                  />
                </el-select>
              </el-form-item>

              <el-form-item label="文章标签" prop="tagIds">
                <el-select
                  v-model="form.tagIds"
                  multiple
                  collapse-tags
                  collapse-tags-tooltip
                  clearable
                  placeholder="请选择标签"
                  style="width: 100%"
                >
                  <el-option
                    v-for="tag in tags"
                    :key="tag.tagId"
                    :label="tag.name"
                    :value="tag.tagId"
                  />
                </el-select>
                <p v-if="!tags.length" class="form-hint">
                  暂无可用标签，可先到<router-link to="/admin/tags" class="link">标签管理</router-link>中创建。
                </p>
              </el-form-item>
            </div>
          </section>

          <section class="form-card">
            <div class="form-card__head">
              <h2>正文内容</h2>
              <p>支持标题、列表、引用、图片、代码块等格式，内容以 HTML 保存。</p>
            </div>
            <el-form-item prop="content" class="content-item">
              <RichEditor v-model="form.content" placeholder="开始写正文…" height="460px" />
            </el-form-item>
          </section>
        </div>

        <aside class="editor-side">
          <section class="form-card">
            <div class="form-card__head">
              <h2>发布设置</h2>
              <p>决定文章是否对访客可见。</p>
            </div>

            <el-form-item label="文章状态" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio-button :value="0">草稿</el-radio-button>
                <el-radio-button :value="2">发布</el-radio-button>
              </el-radio-group>
              <p class="form-hint">
                {{ Number(form.status) === 2 ? '保存后文章将立即在前台展示。' : '仅保存到后台，前台不可见。' }}
              </p>
            </el-form-item>

            <el-form-item label="置顶文章">
              <div class="switch-row">
                <el-switch v-model="form.isTop" :active-value="1" :inactive-value="0" />
                <span class="switch-hint">{{ form.isTop ? '将展示在首页顶部' : '按发布时间排序' }}</span>
              </div>
            </el-form-item>

            <div class="side-actions">
              <el-button
                type="primary"
                :loading="saving"
                :disabled="!canSave"
                @click="submit"
              >
                保存文章
              </el-button>
              <el-button @click="goBack">取消</el-button>
            </div>
          </section>

          <section class="form-card">
            <div class="form-card__head">
              <h2>封面图片</h2>
              <p>建议尺寸 1200 × 630，文件小于 2MB。</p>
            </div>

            <el-upload
              class="cover-uploader"
              :show-file-list="false"
              :http-request="handleCoverUpload"
              accept="image/*"
            >
              <div v-if="form.coverImage" class="cover-preview">
                <img :src="form.coverImage" alt="封面预览" />
                <div class="cover-preview__mask">
                  <el-icon><Refresh /></el-icon>重新上传
                </div>
              </div>
              <div v-else class="cover-placeholder" :class="{ 'is-uploading': coverUploading }">
                <el-icon><Plus /></el-icon>
                <strong>{{ coverUploading ? '上传中…' : '上传封面' }}</strong>
                <small>点击选择图片，支持 JPG / PNG / WebP</small>
              </div>
            </el-upload>

            <el-button
              v-if="form.coverImage"
              link
              type="danger"
              class="cover-remove"
              @click="form.coverImage = ''"
            >
              移除封面
            </el-button>
          </section>

          <section class="form-card form-card--tips">
            <h3><el-icon><InfoFilled /></el-icon>写作提示</h3>
            <ul>
              <li>草稿可在文章列表中继续编辑，发布后前台立即可见。</li>
              <li>正文图片通过上传接口保存，无需手动填写图片地址。</li>
              <li>摘要留空时，列表会根据正文自动截取。</li>
            </ul>
          </section>
        </aside>
      </div>
    </el-form>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import RichEditor from '@/components/RichEditor.vue'
import { getArticleDetail } from '@/api/article'
import { createArticle, updateArticle } from '@/api/adminArticle'
import { getCategories } from '@/api/category'
import { getTags } from '@/api/tag'
import { uploadFile } from '@/api/upload'
import { stripHtml } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const formRef = ref(null)
const saving = ref(false)
const loading = ref(false)
const coverUploading = ref(false)
const categories = ref([])
const tags = ref([])
const loadWarning = ref('')
const contentLoaded = ref(true)
const allowOverwrite = ref(false)

const canSave = computed(() => contentLoaded.value || allowOverwrite.value)

const articleId = computed(() => {
  const id = Number(route.params.id)
  return Number.isFinite(id) && id > 0 ? id : null
})

const isEdit = computed(() => Boolean(articleId.value))

const form = reactive({
  title: '',
  summary: '',
  content: '',
  coverImage: '',
  categoryId: null,
  tagIds: [],
  status: 0,
  isTop: 0
})

function validateContent(rule, value, callback) {
  if (!stripHtml(value)) {
    callback(new Error('请输入文章正文'))
  } else {
    callback()
  }
}

const rules = {
  title: [
    { required: true, message: '请输入文章标题', trigger: 'blur' },
    { min: 2, max: 100, message: '标题长度为 2 - 100 个字符', trigger: 'blur' }
  ],
  categoryId: [
    { required: true, message: '请选择文章分类', trigger: 'change' }
  ],
  content: [
    { required: true, validator: validateContent, trigger: 'change' }
  ]
}

function cacheKey() {
  return `admin-article-cache-${articleId.value}`
}

function readCache() {
  try {
    const raw = sessionStorage.getItem(cacheKey())
    return raw ? JSON.parse(raw) : null
  } catch (error) {
    return null
  }
}

function resolveTagIds(data) {
  const raw = Array.isArray(data?.tagIds)
    ? data.tagIds
    : Array.isArray(data?.tags)
      ? data.tags
      : []
  return raw
    .map((item) => {
      if (item && typeof item === 'object') {
        return Number(item.tagId ?? item.id)
      }
      if (typeof item === 'number') return item
      const matched = tags.value.find((tag) => tag.name === item)
      return matched ? Number(matched.tagId) : null
    })
    .filter((value) => value != null && Number.isFinite(value))
}

function fillForm(data) {
  form.title = data?.title || ''
  form.summary = data?.summary || ''
  form.content = data?.content || ''
  form.coverImage = data?.coverImage || ''
  form.categoryId = data?.categoryId ?? null
  form.status = Number(data?.status) === 2 ? 2 : 0
  form.isTop = Number(data?.isTop) === 1 ? 1 : 0
  form.tagIds = resolveTagIds(data)
}

async function loadOptions() {
  const results = await Promise.allSettled([getCategories(), getTags()])
  if (results[0].status === 'fulfilled') {
    const data = results[0].value
    categories.value = Array.isArray(data) ? data : data?.records || []
  }
  if (results[1].status === 'fulfilled') {
    const data = results[1].value
    tags.value = Array.isArray(data) ? data : data?.records || []
  }
}

async function loadArticle() {
  if (!isEdit.value) return
  loading.value = true
  loadWarning.value = ''
  contentLoaded.value = true
  allowOverwrite.value = false
  const cached = readCache()
  try {
    const data = await getArticleDetail(articleId.value, { silent: true })
    fillForm(data)
  } catch (error) {
    if (cached) {
      fillForm(cached)
      contentLoaded.value = false
      loadWarning.value =
        '该文章可能处于草稿或下架状态，公开详情接口无法读取正文，已使用文章列表中的基本信息填充。为避免覆盖原有正文，请确认下方提示后再保存。'
    } else {
      ElMessage.error('文章信息加载失败，请返回列表重试')
      router.replace('/admin/articles')
    }
  } finally {
    loading.value = false
  }
}

async function handleCoverUpload(options) {
  const file = options.file
  if (!file) return
  if (!file.type.startsWith('image/')) {
    ElMessage.warning('请选择图片文件')
    options.onError?.(new Error('invalid file type'))
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.warning('封面图片不能超过 2MB')
    options.onError?.(new Error('file too large'))
    return
  }
  coverUploading.value = true
  try {
    const data = await uploadFile(file)
    if (data?.url) {
      form.coverImage = data.url
      options.onSuccess?.(data)
      ElMessage.success('封面上传成功')
    } else {
      throw new Error('上传接口未返回图片地址')
    }
  } catch (error) {
    options.onError?.(error)
  } finally {
    coverUploading.value = false
  }
}

async function submit() {
  if (saving.value) return
  if (!canSave.value) {
    ElMessage.warning('正文尚未加载，请先勾选确认后再保存')
    return
  }
  try {
    await formRef.value.validate()
  } catch (error) {
    ElMessage.warning('请先完善文章信息')
    return
  }
  if (!form.categoryId) {
    ElMessage.warning('请选择文章分类')
    return
  }
  const payload = {
    title: form.title.trim(),
    summary: form.summary.trim(),
    content: form.content,
    coverImage: form.coverImage || '',
    categoryId: Number(form.categoryId),
    tagIds: form.tagIds.map((id) => Number(id)),
    status: Number(form.status),
    isTop: Number(form.isTop)
  }
  saving.value = true
  try {
    if (isEdit.value) {
      await updateArticle(articleId.value, payload)
      ElMessage.success('文章已保存')
    } else {
      await createArticle(payload)
      ElMessage.success(Number(payload.status) === 2 ? '文章已发布' : '草稿已保存')
    }
    try {
      sessionStorage.removeItem(cacheKey())
    } catch (error) {
      // 忽略缓存清理失败
    }
    router.push('/admin/articles')
  } catch (error) {
    // 错误提示由拦截器统一处理
  } finally {
    saving.value = false
  }
}

function goBack() {
  router.push('/admin/articles')
}

onMounted(async () => {
  await loadOptions()
  await loadArticle()
})
</script>

<style scoped>
.load-warning {
  border-radius: 8px;
}

.load-warning :deep(.el-alert__content) {
  width: 100%;
}

.load-warning__text {
  margin: 3px 0 0;
  font-size: 12px;
  line-height: 1.7;
}

.load-warning__check {
  margin-top: 6px;
}

.editor-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 326px;
  align-items: start;
  gap: 16px;
}

.editor-main,
.editor-side {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
}

.editor-side {
  position: sticky;
  top: 88px;
}

.form-card {
  padding: 20px;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow-xs);
}

.form-card__head {
  margin-bottom: 16px;
}

.form-card__head h2 {
  font-size: 15.5px;
  font-weight: 700;
}

.form-card__head p {
  margin-top: 2px;
  font-size: 11.5px;
  color: var(--text-3);
}

.article-form :deep(.el-form-item) {
  margin-bottom: 18px;
}

.article-form :deep(.el-form-item__label) {
  padding-bottom: 6px;
  font-size: 12.5px;
  font-weight: 500;
  color: var(--text-2);
}

.article-form :deep(.el-form-item:last-child) {
  margin-bottom: 0;
}

.form-row--2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.content-item :deep(.el-form-item__content) {
  display: block;
  line-height: normal;
}

.link {
  color: var(--brand);
}

.link:hover {
  text-decoration: underline;
}

.switch-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.switch-hint {
  font-size: 11.5px;
  color: var(--text-3);
}

.side-actions {
  display: flex;
  gap: 8px;
  margin-top: 4px;
}

.side-actions .el-button {
  flex: 1;
  margin-left: 0 !important;
}

.cover-uploader {
  width: 100%;
}

.cover-uploader :deep(.el-upload) {
  width: 100%;
}

.cover-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  width: 100%;
  height: 148px;
  border: 1px dashed #d5dfec;
  border-radius: 8px;
  color: var(--text-3);
  background: #fbfcfe;
  transition: all 0.2s ease;
}

.cover-placeholder:hover {
  border-color: var(--brand);
  background: var(--brand-50);
}

.cover-placeholder .el-icon {
  font-size: 22px;
  color: #9db0ca;
}

.cover-placeholder strong {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--text-2);
}

.cover-placeholder small {
  font-size: 10.5px;
}

.cover-placeholder.is-uploading {
  opacity: 0.7;
  pointer-events: none;
}

.cover-preview {
  position: relative;
  width: 100%;
  overflow: hidden;
  aspect-ratio: 1200 / 630;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: #eef2f8;
}

.cover-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-preview__mask {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  font-size: 12px;
  color: #fff;
  background: rgba(23, 33, 51, 0.5);
  opacity: 0;
  transition: opacity 0.2s ease;
}

.cover-preview:hover .cover-preview__mask {
  opacity: 1;
}

.cover-remove {
  margin-top: 8px;
}

.form-card--tips {
  background: #fbfcfe;
}

.form-card--tips h3 {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 700;
  color: var(--text-2);
}

.form-card--tips h3 .el-icon {
  color: var(--brand);
}

.form-card--tips ul {
  margin-top: 8px;
  padding-left: 16px;
  list-style: disc;
}

.form-card--tips li {
  font-size: 11.5px;
  line-height: 1.9;
  color: var(--text-3);
}

@media (max-width: 1200px) {
  .editor-layout {
    grid-template-columns: minmax(0, 1fr);
  }

  .editor-side {
    position: static;
    display: grid;
    grid-template-columns: 1fr 1fr;
    align-items: start;
  }

  .form-card--tips {
    grid-column: span 2;
  }
}

@media (max-width: 768px) {
  .form-row--2 {
    grid-template-columns: minmax(0, 1fr);
    gap: 0;
  }

  .editor-side {
    grid-template-columns: minmax(0, 1fr);
  }

  .form-card--tips {
    grid-column: auto;
  }

  .form-card {
    padding: 16px;
  }
}
</style>
