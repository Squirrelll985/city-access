<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <div class="page-title">分类管理</div>
        <div class="page-desc">维护设备分类与排序，分类下存在设备时不可删除</div>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>新增分类
      </el-button>
    </div>

    <div class="category-grid">
      <PageCard :padding="false" class="table-card">
        <el-table v-loading="loading" :data="categories" :fit="true" style="width: 100%">
          <el-table-column prop="sort" label="排序" width="80" align="center">
            <template #default="{ row }">
              <span class="sort-badge">{{ row.sort ?? '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="分类名称" min-width="160">
            <template #default="{ row }">
              <div class="cat-name">
                <span class="cat-icon"><el-icon><Files /></el-icon></span>
                <b>{{ row.name }}</b>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="设备数量" width="110" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.deviceCount !== undefined" type="info" effect="plain" size="small">
                {{ row.deviceCount }} 台
              </el-tag>
              <span v-else class="text-muted">-</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150" align="center">
            <template #default="{ row }">
              <el-button type="primary" link size="small" @click="openEdit(row)">编辑</el-button>
              <el-button type="danger" link size="small" @click="handleDelete(row)">删除</el-button>
            </template>
          </el-table-column>
          <template #empty>
            <EmptyState description="暂无分类，请先新增设备分类" />
          </template>
        </el-table>
      </PageCard>

      <div class="side-card">
        <PageCard title="分类说明">
          <div class="tips">
            <div class="tip-item">
              <span class="tip-index">1</span>
              <p>分类用于设备筛选与统计中的「分类占比」，建议按设备用途划分。</p>
            </div>
            <div class="tip-item">
              <span class="tip-index">2</span>
              <p>排序值越小越靠前，可自行调整以控制前端展示顺序。</p>
            </div>
            <div class="tip-item">
              <span class="tip-index">3</span>
              <p>删除分类前请确认该分类下已无设备，否则后端会拒绝删除。</p>
            </div>
          </div>
          <div class="stat-mini">
            <div class="mini-item">
              <span>分类总数</span>
              <b>{{ categories.length }}</b>
            </div>
            <div class="mini-item">
              <span>已关联设备</span>
              <b>{{ linkedCount }}</b>
            </div>
          </div>
        </PageCard>
      </div>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑分类' : '新增分类'"
      width="420px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="form.name" placeholder="如 计算设备" maxlength="20" show-word-limit />
        </el-form-item>
        <el-form-item label="排序" prop="sort">
          <el-input-number v-model="form.sort" :min="1" :max="999" style="width: 100%" />
          <div class="field-tip">数值越小越靠前</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageCard from '@/components/PageCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import {
  getCategories,
  createCategory,
  updateCategory,
  deleteCategory
} from '@/api/category'

const categories = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const submitting = ref(false)
const isEdit = ref(false)
const editingId = ref(null)
const formRef = ref(null)

const form = reactive({ name: '', sort: 1 })

const rules = {
  name: [
    { required: true, message: '请输入分类名称', trigger: 'blur' },
    { min: 2, max: 20, message: '分类名称长度为 2 - 20 个字符', trigger: 'blur' }
  ],
  sort: [{ required: true, message: '请输入排序值', trigger: 'change' }]
}

const linkedCount = computed(() =>
  categories.value.reduce((sum, item) => sum + Number(item.deviceCount || 0), 0)
)

async function loadData() {
  loading.value = true
  try {
    categories.value = (await getCategories()) || []
  } catch (e) {
    categories.value = []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  isEdit.value = false
  editingId.value = null
  form.name = ''
  form.sort = categories.value.length + 1
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

function openEdit(row) {
  isEdit.value = true
  editingId.value = row.id
  form.name = row.name || ''
  form.sort = row.sort ?? 1
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

async function submitForm() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  submitting.value = true
  try {
    const payload = { name: form.name.trim(), sort: form.sort }
    if (isEdit.value) {
      await updateCategory(editingId.value, payload)
      ElMessage.success('分类已更新')
    } else {
      await createCategory(payload)
      ElMessage.success('分类新增成功')
    }
    dialogVisible.value = false
    loadData()
  } catch (e) {
    // 统一错误提示
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定要删除分类「${row.name}」吗？分类下存在设备时将无法删除。`,
      '删除分类',
      { confirmButtonText: '确定删除', cancelButtonText: '取消', type: 'warning' }
    )
  } catch (e) {
    return
  }
  try {
    await deleteCategory(row.id)
    ElMessage.success('分类已删除')
    loadData()
  } catch (e) {
    // 统一错误提示
  }
}

onMounted(loadData)
</script>

<style scoped>
.category-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 16px;
  align-items: start;
}

.table-card {
  min-width: 0;
}

.cat-name {
  display: flex;
  align-items: center;
  gap: 9px;
}

.cat-icon {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  background: #eef4ff;
  color: #6f96e0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  flex-shrink: 0;
}

.cat-name b {
  font-size: 13px;
  color: #22314a;
}

.sort-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 26px;
  height: 24px;
  padding: 0 6px;
  border-radius: 6px;
  background: #f2f6fc;
  color: #5c7397;
  font-size: 12px;
  font-weight: 600;
}

.tips {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.tip-item {
  display: flex;
  gap: 9px;
}

.tip-index {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: #eef4ff;
  color: var(--brand);
  font-size: 11px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  margin-top: 1px;
}

.tip-item p {
  font-size: 12px;
  line-height: 1.75;
  color: var(--text-sub);
}

.stat-mini {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px dashed var(--border);
}

.mini-item {
  background: #f8fafd;
  border: 1px solid var(--border-light);
  border-radius: 8px;
  padding: 10px;
  text-align: center;
}

.mini-item span {
  display: block;
  font-size: 11px;
  color: var(--text-muted);
}

.mini-item b {
  display: block;
  margin-top: 5px;
  font-size: 19px;
  color: #24334b;
}

.field-tip {
  font-size: 11px;
  color: var(--text-muted);
  line-height: 1.6;
  margin-top: 2px;
}

@media (max-width: 1100px) {
  .category-grid {
    grid-template-columns: 1fr;
  }
}
</style>
