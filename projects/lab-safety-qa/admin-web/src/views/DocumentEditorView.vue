<template>
  <div class="page">
    <div class="page-head">
      <div>
        <div class="back-line">
          <el-button link @click="$router.push('/documents')">
            <el-icon><ArrowLeft /></el-icon>返回文档列表
          </el-button>
        </div>
        <h1 class="page-title">{{ isEdit ? '编辑文档' : '上传文档' }}</h1>
        <p class="page-desc">正文保存为纯文本，提交后由异步任务完成切片、向量化并写入本地索引。</p>
      </div>
      <div class="head-actions">
        <el-button @click="$router.push('/documents')">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">
          <el-icon><Check /></el-icon>{{ isEdit ? '保存修改' : '提交并同步' }}
        </el-button>
      </div>
    </div>

    <div class="editor-layout" v-loading="loading">
      <section class="panel form-panel">
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
          <el-form-item label="所属分类" prop="categoryId">
            <el-tree-select v-model="form.categoryId" :data="categoryTree" node-key="id" check-strictly
              :props="{ label: 'name', children: 'children' }" placeholder="请选择文档分类" style="width: 100%" />
          </el-form-item>
          <el-form-item label="文档标题" prop="title">
            <el-input v-model="form.title" maxlength="120" show-word-limit placeholder="请输入清晰、可检索的文档标题" />
          </el-form-item>
          <el-form-item label="文档摘要">
            <el-input v-model="form.summary" type="textarea" :rows="3" maxlength="300" show-word-limit
              placeholder="用于移动端卡片展示，不填时自动截取正文前120字" />
          </el-form-item>
          <el-form-item label="正文内容">
            <div class="content-toolbar">
              <span>支持直接粘贴文本，或上传 .md / .txt / .docx 文件</span>
              <span class="char-count">{{ form.content?.length || 0 }} 字</span>
            </div>
            <el-input v-model="form.content" type="textarea" :rows="16"
              placeholder="请粘贴规范正文。建议按“一、二、三”分节，便于切片与引用定位。" />
            <div class="field-hint">上传文件后，将优先使用文件解析出的正文，并覆盖上方文本框内容。</div>
          </el-form-item>
        </el-form>
      </section>

      <aside class="side-column">
        <section class="panel upload-panel">
          <div class="panel-head">
            <div>
              <h3 class="panel-title">原文文件</h3>
              <span class="panel-sub">单文件不超过 20MB</span>
            </div>
          </div>
          <div class="upload-body">
            <el-upload ref="uploadRef" drag :auto-upload="false" :limit="1" accept=".md,.txt,.docx"
              :file-list="fileList" :on-change="onFileChange" :on-remove="onFileRemove" :on-exceed="onExceed">
              <el-icon class="upload-icon"><UploadFilled /></el-icon>
              <div class="el-upload__text">拖拽文件到此处，或<em>点击选择</em></div>
              <template #tip>
                <div class="upload-tip">仅支持 Markdown、TXT、Word（.docx），PDF 暂不支持。</div>
              </template>
            </el-upload>
            <div v-if="fileName" class="file-chip">
              <el-icon><Document /></el-icon>
              <span>{{ fileName }}</span>
              <el-button link type="danger" @click="clearFile">移除</el-button>
            </div>
          </div>
        </section>

        <section class="panel preview-panel">
          <div class="panel-head">
            <h3 class="panel-title">封面预览</h3>
            <span class="panel-sub">跟随分类默认封面</span>
          </div>
          <div class="cover-preview" :style="{ backgroundImage: `url(${coverUrl})` }">
            <div class="cover-overlay">
              <span>{{ categoryName || '文档分类' }}</span>
              <strong>{{ form.title || '文档标题' }}</strong>
            </div>
          </div>
          <p class="preview-note">封面由分类统一配置，无需单独上传，移动端卡片将自动使用该封面。</p>
        </section>

        <section v-if="isEdit" class="panel state-panel">
          <div class="state-row">
            <span>当前状态</span>
            <el-tag :type="statusType(original?.status)" effect="light" size="small">{{ statusText(original?.status) }}</el-tag>
          </div>
          <div class="state-row">
            <span>已建索引</span>
            <b>{{ original?.chunkCount || 0 }} 片</b>
          </div>
          <div class="state-note">修改正文并保存后，将自动删除旧切片与旧向量，再重新建立索引。</div>
        </section>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { categoryApi, documentApi } from '../api'

const route = useRoute()
const router = useRouter()
const formRef = ref()
const uploadRef = ref()
const loading = ref(false)
const saving = ref(false)
const categoryTree = ref([])
const fileList = ref([])
const rawFile = ref(null)
const original = ref(null)

const isEdit = computed(() => Boolean(route.params.id))
const form = reactive({
  categoryId: null,
  title: '',
  summary: '',
  content: ''
})

const rules = {
  categoryId: [{ required: true, message: '请选择文档分类', trigger: 'change' }],
  title: [
    { required: true, message: '请输入文档标题', trigger: 'blur' },
    { max: 120, message: '文档标题不能超过120个字', trigger: 'blur' }
  ]
}

const fileName = computed(() => rawFile.value?.name || '')
const currentCategory = computed(() => {
  const walk = (nodes) => {
    for (const node of nodes) {
      if (node.id === form.categoryId) return node
      if (node.children?.length) {
        const found = walk(node.children)
        if (found) return found
      }
    }
    return null
  }
  return walk(categoryTree.value)
})
const categoryName = computed(() => currentCategory.value?.name || '')
const coverUrl = computed(() => currentCategory.value?.coverUrl || '/covers/default.svg')

async function loadCategories() {
  categoryTree.value = await categoryApi.tree()
}

async function loadDetail() {
  if (!isEdit.value) return
  loading.value = true
  try {
    const data = await documentApi.detail(route.params.id)
    original.value = data
    form.categoryId = data.categoryId
    form.title = data.title
    form.summary = data.summary || ''
    form.content = data.content || ''
  } catch (error) {
    ElMessage.error(error.message || '文档加载失败')
    router.replace('/documents')
  } finally {
    loading.value = false
  }
}

function onFileChange(file) {
  rawFile.value = file.raw
  fileList.value = [file]
}

function onFileRemove() {
  rawFile.value = null
  fileList.value = []
}

function onExceed() {
  ElMessage.warning('每次只能上传一个文件，请先移除当前文件')
}

function clearFile() {
  rawFile.value = null
  fileList.value = []
  uploadRef.value?.clearFiles()
}

async function save() {
  try {
    await formRef.value.validate()
  } catch (error) {
    return
  }
  if (!form.content.trim() && !rawFile.value) {
    ElMessage.warning('请粘贴正文或上传文件')
    return
  }
  saving.value = true
  try {
    const data = new FormData()
    data.append('categoryId', form.categoryId)
    data.append('title', form.title.trim())
    data.append('summary', form.summary.trim())
    data.append('content', form.content)
    if (rawFile.value) data.append('file', rawFile.value)

    if (isEdit.value) {
      await documentApi.update(route.params.id, data)
      ElMessage.success('文档已保存，正文变更后将自动重建索引')
    } else {
      await documentApi.create(data)
      ElMessage.success('文档已提交，正在后台建立索引')
    }
    router.replace('/documents')
  } catch (error) {
    ElMessage.error(error.message || '保存失败')
  } finally {
    saving.value = false
  }
}

function statusType(status) {
  return { ONLINE: 'success', OFFLINE: 'info', PENDING: 'warning', FAILED: 'danger' }[status] || 'info'
}

function statusText(status) {
  return { ONLINE: '已上架', OFFLINE: '已下架', PENDING: '待同步', FAILED: '同步失败' }[status] || '未知'
}

onMounted(async () => {
  try {
    await loadCategories()
    await loadDetail()
  } catch (error) {
    ElMessage.error(error.message || '页面初始化失败')
  }
})
</script>

<style scoped>
.back-line {
  margin-bottom: 8px;
}

.head-actions {
  display: flex;
  gap: 10px;
}

.editor-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: 16px;
  align-items: start;
}

.form-panel {
  padding: 24px 26px 8px;
}

.side-column {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.upload-panel,
.preview-panel,
.state-panel {
  padding-bottom: 18px;
}

.upload-body {
  padding: 16px 18px 0;
}

.upload-icon {
  margin-bottom: 8px;
  color: #6e9e8d;
  font-size: 38px;
}

:deep(.el-upload-dragger) {
  padding: 26px 14px;
  background: #f8fbf9;
  border-color: #d6e5de;
}

:deep(.el-upload__text) {
  color: #7b8d84;
  font-size: 12px;
}

:deep(.el-upload__text em) {
  color: #2b7a67;
  font-style: normal;
}

.upload-tip {
  color: #9aa8a1;
  font-size: 10px;
  line-height: 1.6;
  text-align: left;
}

.file-chip {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-top: 12px;
  padding: 9px 10px;
  color: #4c6b5f;
  font-size: 11px;
  background: #eef7f2;
  border-radius: 7px;
}

.file-chip span {
  overflow: hidden;
  flex: 1;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.content-toolbar {
  display: flex;
  justify-content: space-between;
  width: 100%;
  margin-bottom: 7px;
  color: #8a9a92;
  font-size: 10px;
}

.char-count {
  font-family: "Times New Roman", serif;
}

.field-hint {
  margin-top: 6px;
  color: #98a59f;
  font-size: 10px;
  line-height: 1.6;
}

.cover-preview {
  height: 170px;
  margin: 14px 18px 0;
  background-position: center;
  background-size: cover;
  border-radius: 9px;
}

.cover-overlay {
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  height: 100%;
  padding: 16px;
  color: #fff;
  background: linear-gradient(180deg, rgba(9, 35, 30, 0.05), rgba(9, 35, 30, 0.82));
  border-radius: 9px;
}

.cover-overlay span {
  font-size: 9px;
  letter-spacing: 0.8px;
  opacity: 0.78;
}

.cover-overlay strong {
  margin-top: 6px;
  font-size: 16px;
  font-weight: 600;
  line-height: 1.45;
}

.preview-note {
  margin: 12px 18px 0;
  color: #92a198;
  font-size: 10px;
  line-height: 1.65;
}

.state-panel {
  padding: 18px;
}

.state-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
  color: #6f8179;
  font-size: 12px;
}

.state-row b {
  color: #2d443a;
  font-family: "Times New Roman", serif;
  font-size: 15px;
}

.state-note {
  margin-top: 13px;
  padding-top: 12px;
  color: #8b9a93;
  font-size: 10px;
  line-height: 1.65;
  border-top: 1px solid #eef3f0;
}

@media (max-width: 1100px) {
  .editor-layout {
    grid-template-columns: 1fr;
  }

  .side-column {
    grid-row: 1;
  }
}
</style>
