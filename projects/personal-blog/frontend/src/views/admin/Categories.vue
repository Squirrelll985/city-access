<template>
  <div class="admin-page">
    <div class="page-head">
      <div>
        <h1>分类管理</h1>
        <p>维护文章分类。若分类下仍有文章，后端会拒绝删除并返回提示。</p>
      </div>
      <div class="page-head__actions">
        <el-button :loading="loading" @click="fetchList">
          <el-icon><Refresh /></el-icon>刷新
        </el-button>
        <el-button type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon>新增分类
        </el-button>
      </div>
    </div>

    <div class="filter-bar">
      <el-input v-model="keyword" placeholder="搜索分类名称" clearable>
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      <el-button @click="keyword = ''">重置</el-button>
      <div class="filter-bar__spacer"></div>
      <span class="muted category-summary">
        {{ keyword ? `匹配 ${filteredList.length} 个` : `共 ${list.length} 个分类` }}
      </span>
    </div>

    <div class="table-panel">
      <el-table :data="filteredList" v-loading="loading" row-key="categoryId" empty-text="暂无分类">
        <el-table-column label="分类名称" min-width="220">
          <template #default="{ row }">
            <div class="category-cell">
              <span class="category-cell__icon"><el-icon><Folder /></el-icon></span>
              <span class="category-cell__text">
                <strong>{{ row.name }}</strong>
                <small>ID · {{ row.categoryId }}</small>
              </span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="分类描述" min-width="300">
          <template #default="{ row }">
            <span class="category-desc">{{ row.description || '—' }}</span>
          </template>
        </el-table-column>

        <el-table-column label="文章数" width="110" align="center">
          <template #default="{ row }">
            <span class="count-badge">{{ row.articleCount ?? 0 }}</span>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" @click="removeCategory(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-panel__footer">
        <span class="summary">共 {{ filteredList.length }} 个分类</span>
        <span class="summary">删除前请确认分类下已无文章</span>
      </div>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑分类' : '新增分类'"
      width="440px"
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
        <el-form-item label="分类名称" prop="name">
          <el-input
            v-model="form.name"
            maxlength="20"
            show-word-limit
            placeholder="例如：后端开发"
          />
        </el-form-item>
        <el-form-item label="分类描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            maxlength="100"
            show-word-limit
            resize="none"
            placeholder="选填，简要说明该分类的内容"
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
  createCategory,
  deleteCategory,
  getCategories,
  updateCategory
} from '@/api/category'

const loading = ref(false)
const saving = ref(false)
const list = ref([])
const keyword = ref('')

const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref(null)

const form = reactive({
  name: '',
  description: ''
})

const rules = {
  name: [
    { required: true, message: '请输入分类名称', trigger: 'blur' },
    { min: 1, max: 20, message: '分类名称长度为 1 - 20 个字符', trigger: 'blur' }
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
    const data = await getCategories()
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
  form.description = ''
  formRef.value?.clearValidate?.()
}

function openCreate() {
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.categoryId
  form.name = row.name || ''
  form.description = row.description || ''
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
  const payload = {
    name: form.name.trim(),
    description: form.description.trim()
  }
  saving.value = true
  try {
    if (editingId.value) {
      await updateCategory(editingId.value, payload)
      ElMessage.success('分类已更新')
    } else {
      await createCategory(payload)
      ElMessage.success('分类已创建')
    }
    dialogVisible.value = false
    fetchList()
  } catch (error) {
    // 后端错误提示由拦截器统一展示
  } finally {
    saving.value = false
  }
}

async function removeCategory(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除分类「${row.name}」吗？若该分类下仍有文章，删除会被后端拒绝。`,
      '删除分类',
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
    await deleteCategory(row.categoryId)
    ElMessage.success('分类已删除')
    fetchList()
  } catch (error) {
    // 有文章关联时后端返回错误，由拦截器展示
  }
}

onMounted(fetchList)
</script>

<style scoped>
.category-summary {
  font-size: 12.5px;
}

.filter-bar .el-input {
  width: 240px;
}

.category-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.category-cell__icon {
  display: grid;
  flex: none;
  width: 32px;
  height: 32px;
  place-items: center;
  border-radius: 8px;
  font-size: 15px;
  color: var(--brand);
  background: var(--brand-50);
}

.category-cell__text {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
}

.category-cell__text strong {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text);
}

.category-cell__text small {
  font-size: 10.5px;
  color: var(--text-3);
}

.category-desc {
  font-size: 12.5px;
  color: var(--text-2);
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

  .category-summary {
    display: none;
  }
}
</style>
