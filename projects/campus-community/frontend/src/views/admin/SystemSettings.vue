<template>
  <div class="page-container">
    <div
      v-motion
      :initial="{ opacity: 0, y: -20 }"
      :enter="{ opacity: 1, y: 0, transition: { duration: 500 } }"
      class="mb-6"
    >
      <h1 class="text-2xl font-bold gradient-text">系统设置</h1>
      <p class="text-gray-500 dark:text-gray-400 mt-1">配置系统参数、论坛分类与敏感词</p>
    </div>

    <el-tabs v-model="activeTab" class="glass-card px-4 pt-2">
      <!-- 系统参数 -->
      <el-tab-pane label="系统参数" name="settings">
        <div class="p-4" v-loading="settingsLoading">
          <el-form label-position="top">
            <div v-for="setting in settings" :key="setting.id" class="mb-4">
              <el-form-item :label="setting.description || setting.settingKey">
                <el-input v-model="setting.settingValue" />
              </el-form-item>
            </div>
          </el-form>
          <el-empty v-if="!settingsLoading && !settings.length" description="暂无系统参数" />
          <el-button v-if="settings.length" type="primary" :loading="settingsSaving" @click="handleSaveSettings">
            保存设置
          </el-button>
        </div>
      </el-tab-pane>

      <!-- 论坛分类 -->
      <el-tab-pane label="论坛分类" name="categories">
        <div class="p-4">
          <div class="flex justify-end mb-4">
            <el-button type="primary" :icon="Plus" @click="openCategoryDialog()">新增分类</el-button>
          </div>
          <div v-loading="catLoading">
            <el-table :data="categories" stripe>
              <el-table-column prop="categoryName" label="分类名称" />
              <el-table-column prop="description" label="描述" show-overflow-tooltip />
              <el-table-column prop="sort" label="排序" width="80" />
              <el-table-column label="状态" width="90">
                <template #default="{ row }">
                  <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
                    {{ row.status === 1 ? '启用' : '禁用' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="150">
                <template #default="{ row }">
                  <el-button link type="primary" @click="openCategoryDialog(row)">编辑</el-button>
                  <el-button link type="danger" @click="handleDeleteCategory(row.id)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-empty v-if="!catLoading && !categories.length" description="暂无分类" />
          </div>
        </div>
      </el-tab-pane>

      <!-- 敏感词 -->
      <el-tab-pane label="敏感词" name="sensitive">
        <div class="p-4">
          <div class="flex justify-end mb-4">
            <el-button type="primary" :icon="Plus" @click="openWordDialog()">新增敏感词</el-button>
          </div>
          <div v-loading="wordLoading">
            <div class="flex flex-wrap gap-2">
              <el-tag
                v-for="word in sensitiveWords"
                :key="word.id"
                :type="word.status === 1 ? 'danger' : 'info'"
                closable
                class="!text-sm !px-3 !py-1"
                @close="handleDeleteWord(word.id)"
                @click="openWordDialog(word)"
              >
                {{ word.word }}
              </el-tag>
            </div>
            <el-empty v-if="!wordLoading && !sensitiveWords.length" description="暂无敏感词" class="mt-8" />
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 分类对话框 -->
    <el-dialog v-model="catDialogVisible" :title="editingCatId ? '编辑分类' : '新增分类'" width="450px" destroy-on-close>
      <el-form ref="catFormRef" :model="catForm" :rules="catRules" label-position="top">
        <el-form-item label="分类名称" prop="categoryName">
          <el-input v-model="catForm.categoryName" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="catForm.description" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="catForm.sort" :min="0" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="catForm.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="禁用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="catDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="catSaving" @click="handleSaveCategory">保存</el-button>
      </template>
    </el-dialog>

    <!-- 敏感词对话框 -->
    <el-dialog v-model="wordDialogVisible" :title="editingWordId ? '编辑敏感词' : '新增敏感词'" width="400px" destroy-on-close>
      <el-form ref="wordFormRef" :model="wordForm" :rules="wordRules" label-position="top">
        <el-form-item label="敏感词" prop="word">
          <el-input v-model="wordForm.word" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="wordForm.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="禁用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="wordDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="wordSaving" @click="handleSaveWord">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import {
  getSettings, updateSettings,
  getAdminCategories, saveCategory, deleteCategory,
  getSensitiveWords, saveSensitiveWord, deleteSensitiveWord,
} from '@/api/dashboard'
import type { SysSetting, ForumCategory, SensitiveWord } from '@/types'

const activeTab = ref('settings')

const settingsLoading = ref(false)
const settingsSaving = ref(false)
const settings = ref<SysSetting[]>([])

const catLoading = ref(false)
const catSaving = ref(false)
const categories = ref<ForumCategory[]>([])
const catDialogVisible = ref(false)
const editingCatId = ref<number>()
const catFormRef = ref<FormInstance>()
const catForm = reactive({ categoryName: '', description: '', sort: 0, status: 1 })

const wordLoading = ref(false)
const wordSaving = ref(false)
const sensitiveWords = ref<SensitiveWord[]>([])
const wordDialogVisible = ref(false)
const editingWordId = ref<number>()
const wordFormRef = ref<FormInstance>()
const wordForm = reactive({ word: '', status: 1 })

const catRules: FormRules = {
  categoryName: [{ required: true, message: '请输入分类名称', trigger: 'blur' }],
}

const wordRules: FormRules = {
  word: [{ required: true, message: '请输入敏感词', trigger: 'blur' }],
}

async function loadSettings() {
  settingsLoading.value = true
  try {
    const res = await getSettings()
    settings.value = res.data
  } finally {
    settingsLoading.value = false
  }
}

async function handleSaveSettings() {
  settingsSaving.value = true
  try {
    await updateSettings(settings.value)
    ElMessage.success('设置保存成功')
  } finally {
    settingsSaving.value = false
  }
}

async function loadCategories() {
  catLoading.value = true
  try {
    const res = await getAdminCategories()
    categories.value = res.data
  } finally {
    catLoading.value = false
  }
}

function openCategoryDialog(cat?: ForumCategory) {
  editingCatId.value = cat?.id
  catForm.categoryName = cat?.categoryName || ''
  catForm.description = cat?.description || ''
  catForm.sort = cat?.sort ?? 0
  catForm.status = cat?.status ?? 1
  catDialogVisible.value = true
}

async function handleSaveCategory() {
  const valid = await catFormRef.value?.validate().catch(() => false)
  if (!valid) return
  catSaving.value = true
  try {
    await saveCategory({ id: editingCatId.value || 0, ...catForm } as ForumCategory)
    ElMessage.success('保存成功')
    catDialogVisible.value = false
    loadCategories()
  } finally {
    catSaving.value = false
  }
}

async function handleDeleteCategory(id: number) {
  await ElMessageBox.confirm('确定删除该分类？', '警告', { type: 'warning' })
  await deleteCategory(id)
  ElMessage.success('删除成功')
  loadCategories()
}

async function loadSensitiveWords() {
  wordLoading.value = true
  try {
    const res = await getSensitiveWords()
    sensitiveWords.value = res.data
  } finally {
    wordLoading.value = false
  }
}

function openWordDialog(word?: SensitiveWord) {
  editingWordId.value = word?.id
  wordForm.word = word?.word || ''
  wordForm.status = word?.status ?? 1
  wordDialogVisible.value = true
}

async function handleSaveWord() {
  const valid = await wordFormRef.value?.validate().catch(() => false)
  if (!valid) return
  wordSaving.value = true
  try {
    await saveSensitiveWord({ id: editingWordId.value || 0, ...wordForm } as SensitiveWord)
    ElMessage.success('保存成功')
    wordDialogVisible.value = false
    loadSensitiveWords()
  } finally {
    wordSaving.value = false
  }
}

async function handleDeleteWord(id: number) {
  await ElMessageBox.confirm('确定删除该敏感词？', '警告', { type: 'warning' })
  await deleteSensitiveWord(id)
  ElMessage.success('删除成功')
  loadSensitiveWords()
}

onMounted(() => {
  loadSettings()
  loadCategories()
  loadSensitiveWords()
})
</script>
