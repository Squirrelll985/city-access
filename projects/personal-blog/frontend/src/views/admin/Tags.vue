<template>
  <div class="admin-page">
    <div class="page-head">
      <div>
        <h1>标签管理</h1>
        <p>维护文章标签。标签下仍有关联文章时，后端会拒绝删除并返回提示。</p>
      </div>
      <div class="page-head__actions">
        <el-button :loading="loading" @click="fetchList">
          <el-icon><Refresh /></el-icon>刷新
        </el-button>
        <el-button type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon>新增标签
        </el-button>
      </div>
    </div>

    <div class="filter-bar">
      <el-input v-model="keyword" placeholder="搜索标签名称" clearable>
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      <el-button @click="keyword = ''">重置</el-button>
      <div class="filter-bar__spacer"></div>
      <span class="muted tag-summary">
        {{ keyword ? `匹配 ${filteredList.length} 个` : `共 ${list.length} 个标签` }}
      </span>
    </div>

    <div class="table-panel">
      <el-table :data="filteredList" v-loading="loading" row-key="tagId" empty-text="暂无标签">
        <el-table-column label="标签名称" min-width="260">
          <template #default="{ row }">
            <div class="tag-cell">
              <span class="tag-cell__hash">#</span>
              <span class="tag-cell__text">
                <strong>{{ row.name }}</strong>
                <small>ID · {{ row.tagId }}</small>
              </span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="关联文章数" width="130" align="center">
          <template #default="{ row }">
            <span class="count-badge">{{ row.articleCount ?? 0 }}</span>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" @click="removeTag(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-panel__footer">
        <span class="summary">共 {{ filteredList.length }} 个标签</span>
        <span class="summary">标签可用于前台筛选与标签云展示</span>
      </div>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑标签' : '新增标签'"
      width="420px"
      :close-on-click-modal="false"
      @closed="handleClosed"
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        @submit.prevent="submit"
      >
        <el-form-item label="标签名称" prop="name">
          <el-input
            v-model="form.name"
            maxlength="20"
            show-word-limit
            placeholder="例如：Vue 3"
            @keyup.enter="submit"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createTag,
  deleteTag,
  getTags,
  updateTag
} from '@/api/tag'

const loading = ref(false)
const saving = ref(false)
const list = ref([])
const keyword = ref('')

const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref(null)

const form = reactive({
  name: ''
})

const rules = {
  name: [
    { required: true, message: '请输入标签名称', trigger: 'blur' },
    { min: 1, max: 20, message: '标签名称长度为 1 - 20 个字符', trigger: 'blur' }
  ]
}

const filteredList = computed(() => {
  const value = keyword.value.trim()
  if (!value) return list.value
  return list.value.filter((item) => String(item.name || '').includes(value))
})

async function fetchList() {
  loading.value = true
  try {
    const data = await getTags()
    list.value = Array.isArray(data) ? data : data?.records || []
  } catch (error) {
    list.value = []
  } finally {
    loading.value = false
  }
}

function resetForm() {
  editingId.value = null
  form.name = ''
  formRef.value?.clearValidate?.()
}

function openCreate() {
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.tagId
  form.name = row.name || ''
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate?.())
}

function handleClosed() {
  resetForm()
}

async function submit() {
  if (saving.value) return
  try {
    await formRef.value.validate()
  } catch (error) {
    return
  }
  const payload = { name: form.name.trim() }
  saving.value = true
  try {
    if (editingId.value) {
      await updateTag(editingId.value, payload)
      ElMessage.success('标签已更新')
    } else {
      await createTag(payload)
      ElMessage.success('标签已创建')
    }
    dialogVisible.value = false
    fetchList()
  } catch (error) {
    // 后端错误提示由拦截器统一展示
  } finally {
    saving.value = false
  }
}

async function removeTag(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除标签「${row.name}」吗？若仍有文章使用该标签，删除会被后端拒绝。`,
      '删除标签',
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
    await deleteTag(row.tagId)
    ElMessage.success('标签已删除')
    fetchList()
  } catch (error) {
    // 有文章关联时后端返回错误，由拦截器展示
  }
}

onMounted(fetchList)
</script>

<style scoped>
.tag-summary {
  font-size: 12.5px;
}

.filter-bar .el-input {
  width: 240px;
}

.tag-cell {
  display: flex;
  align-items: center;
  gap: 9px;
}

.tag-cell__hash {
  display: grid;
  flex: none;
  width: 30px;
  height: 30px;
  place-items: center;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 700;
  color: var(--brand);
  background: var(--brand-50);
}

.tag-cell__text {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
}

.tag-cell__text strong {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text);
}

.tag-cell__text small {
  font-size: 10.5px;
  color: var(--text-3);
}

.count-badge {
  display: inline-block;
  min-width: 30px;
  padding: 2px 9px;
  border-radius: 999px;
  font-size: 11.5px;
  color: var(--brand-600);
  background: var(--brand-50);
  font-variant-numeric: tabular-nums;
}

@media (max-width: 768px) {
  .filter-bar .el-input {
    width: 100%;
  }

  .tag-summary {
    display: none;
  }
}
</style>
