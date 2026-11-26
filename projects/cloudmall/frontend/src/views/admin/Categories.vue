<template>
  <div class="admin-card">
    <div class="toolbar">
      <span class="text-muted">支持二级分类，删除前需先移除子分类和商品</span>
      <div class="spacer" />
      <el-button type="danger" @click="openDialog(null, null)">新增一级分类</el-button>
    </div>

    <el-table v-loading="loading" :data="tree" row-key="id" :tree-props="{ children: 'children' }" default-expand-all>
      <el-table-column prop="name" label="分类名称" min-width="220" />
      <el-table-column label="层级" width="100" align="center">
        <template #default="{ row }">
          <el-tag size="small" :type="row.parentId === 0 ? 'danger' : 'info'" effect="plain">
            {{ row.parentId === 0 ? '一级' : '二级' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="icon" label="图标" width="130" />
      <el-table-column prop="sort" label="排序" width="90" align="center" />
      <el-table-column label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-switch :model-value="row.status === 1" @change="(value) => switchStatus(row, value)" />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="230" align="center">
        <template #default="{ row }">
          <el-button v-if="row.parentId === 0" link type="primary" @click="openDialog(null, row.id)">新增子分类</el-button>
          <el-button link type="primary" @click="openDialog(row, row.parentId)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑分类' : '新增分类'" width="480px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="上级分类">
          <el-select v-model="form.parentId" style="width: 100%">
            <el-option label="顶级分类" :value="0" />
            <el-option v-for="c in roots" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="分类名称"><el-input v-model="form.name" maxlength="20" /></el-form-item>
        <el-form-item label="图标名称">
          <el-input v-model="form.icon" placeholder="Element Plus 图标名，如 Monitor" />
        </el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sort" :min="0" /></el-form-item>
        <el-form-item label="显示">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="danger" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { categoryApi } from '../../api'

const tree = ref([])
const roots = computed(() => tree.value)
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const form = reactive({ id: null, name: '', parentId: 0, icon: '', sort: 0, status: 1 })

async function load() {
  loading.value = true
  try {
    tree.value = await categoryApi.adminTree()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

function openDialog(row, parentId) {
  Object.assign(form, {
    id: null,
    name: '',
    parentId: parentId ?? 0,
    icon: '',
    sort: 0,
    status: 1
  })
  if (row) Object.assign(form, row)
  dialogVisible.value = true
}

async function save() {
  if (!form.name.trim()) return ElMessage.warning('请填写分类名称')
  saving.value = true
  try {
    if (form.id) {
      await categoryApi.update(form.id, form)
      ElMessage.success('分类已更新')
    } else {
      await categoryApi.save(form)
      ElMessage.success('分类已创建')
    }
    dialogVisible.value = false
    load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

async function switchStatus(row, value) {
  try {
    await categoryApi.update(row.id, { ...row, status: value ? 1 : 0 })
    row.status = value ? 1 : 0
    ElMessage.success('状态已更新')
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除分类「${row.name}」吗？`, '删除分类', { type: 'warning' })
    await categoryApi.remove(row.id)
    ElMessage.success('已删除')
    load()
  } catch (e) {
    if (e instanceof Error) ElMessage.error(e.message)
  }
}

onMounted(load)
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}

.spacer {
  flex: 1;
}
</style>
