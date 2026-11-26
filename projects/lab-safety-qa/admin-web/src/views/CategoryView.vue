<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1 class="page-title">分类管理</h1>
        <p class="page-desc">按业务主题组织实验室安全知识，最多支持两级分类。删除前会校验分类下文档与子分类。</p>
      </div>
      <el-button type="primary" @click="openCreate(0)">
        <el-icon><Plus /></el-icon>新增一级分类
      </el-button>
    </div>

    <div class="category-layout">
      <section class="panel tree-panel">
        <div class="tree-head">
          <div>
            <h3 class="panel-title">分类树</h3>
            <span class="panel-sub">共 {{ totalCount }} 个分类</span>
          </div>
          <el-button circle text @click="load">
            <el-icon><Refresh /></el-icon>
          </el-button>
        </div>
        <div class="tree-search">
          <el-input v-model="keyword" placeholder="搜索分类名称" clearable @keyup.enter="load">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-button @click="load">搜索</el-button>
        </div>
        <el-tree
          v-if="tree.length"
          ref="treeRef"
          :data="tree"
          node-key="id"
          :props="{ label: 'name', children: 'children' }"
          default-expand-all
          highlight-current
          :expand-on-click-node="false"
          @node-click="selectNode"
        >
          <template #default="{ data }">
            <div class="tree-node">
              <span class="node-icon"><el-icon><component :is="iconComponent(data.icon)" /></el-icon></span>
              <span class="node-name">{{ data.name }}</span>
              <span class="node-count">{{ data.docCount }}</span>
              <el-icon v-if="data.enabled === 0" class="node-off"><Hide /></el-icon>
            </div>
          </template>
        </el-tree>
        <div v-else class="empty-hint">暂无分类，请先新增一级分类。</div>
      </section>

      <section class="panel detail-panel">
        <template v-if="selected">
          <div class="detail-cover" :style="{ backgroundImage: `url(${selected.coverUrl || '/covers/default.svg'})` }">
            <div class="cover-shade"></div>
            <div class="cover-copy">
              <span>{{ selected.code }}</span>
              <h2>{{ selected.name }}</h2>
              <p>{{ selected.docCount }} 篇文档 · 排序值 {{ selected.sortNo }}</p>
            </div>
          </div>
          <div class="detail-body">
            <div class="detail-grid">
              <div class="meta-item">
                <span>分类名称</span>
                <strong>{{ selected.name }}</strong>
              </div>
              <div class="meta-item">
                <span>分类编码</span>
                <strong class="mono">{{ selected.code }}</strong>
              </div>
              <div class="meta-item">
                <span>上级分类</span>
                <strong>{{ parentName(selected) || '一级分类' }}</strong>
              </div>
              <div class="meta-item">
                <span>状态</span>
                <el-tag :type="selected.enabled === 1 ? 'success' : 'info'" effect="light" size="small">
                  {{ selected.enabled === 1 ? '启用' : '停用' }}
                </el-tag>
              </div>
            </div>
            <div class="actions">
              <el-button type="primary" @click="openEdit(selected)">
                <el-icon><Edit /></el-icon>编辑分类
              </el-button>
              <el-button v-if="!selected.parentId" @click="openCreate(selected.id)">
                <el-icon><Plus /></el-icon>新增子分类
              </el-button>
              <el-button type="danger" plain @click="remove(selected)">
                <el-icon><Delete /></el-icon>删除
              </el-button>
            </div>
            <div class="tips">
              <el-icon><InfoFilled /></el-icon>
              <span>分类封面会作为该分类下文档的默认封面展示在移动端首页。删除分类前必须先移动或删除其下全部文档。</span>
            </div>
          </div>
        </template>
        <div v-else class="detail-empty">
          <div class="empty-icon"><el-icon :size="34"><Files /></el-icon></div>
          <h3>选择一个分类</h3>
          <p>在左侧分类树中点击节点，查看分类详情、编辑分类或新增子分类。</p>
          <el-button type="primary" plain @click="openCreate(0)">新增一级分类</el-button>
        </div>
      </section>
    </div>

    <el-drawer v-model="drawer" :title="form.id ? '编辑分类' : '新增分类'" size="430px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="form.name" maxlength="20" show-word-limit placeholder="例如：危险化学品" />
        </el-form-item>
        <el-form-item label="上级分类">
          <el-select v-model="form.parentId" style="width: 100%" placeholder="选择上级分类">
            <el-option label="无（一级分类）" :value="0" />
            <el-option v-for="item in parentOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
          <div class="field-hint">系统最多支持两级分类，二级分类下不可再建子分类。</div>
        </el-form-item>
        <el-form-item label="分类图标">
          <div class="icon-picker">
            <button v-for="item in iconOptions" :key="item.value" type="button" class="icon-choice"
              :class="{ active: form.icon === item.value }" @click="form.icon = item.value">
              <el-icon><component :is="item.icon" /></el-icon>
            </button>
          </div>
        </el-form-item>
        <el-form-item label="封面地址">
          <el-input v-model="form.coverUrl" placeholder="/covers/regulation.svg" />
          <div class="cover-preview" :style="{ backgroundImage: `url(${form.coverUrl || '/covers/default.svg'})` }"></div>
        </el-form-item>
        <div class="form-two">
          <el-form-item label="排序值">
            <el-input-number v-model="form.sortNo" :min="0" :max="9999" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="启用状态">
            <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <div class="drawer-foot">
          <el-button @click="drawer = false">取消</el-button>
          <el-button type="primary" :loading="saving" @click="save">保存分类</el-button>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { categoryApi } from '../api'

const tree = ref([])
const treeRef = ref()
const keyword = ref('')
const selected = ref(null)
const drawer = ref(false)
const saving = ref(false)
const formRef = ref()

const form = reactive({
  id: null,
  name: '',
  parentId: 0,
  icon: 'folder',
  coverUrl: '/covers/default.svg',
  sortNo: 0,
  enabled: 1
})

const rules = {
  name: [
    { required: true, message: '请输入分类名称', trigger: 'blur' },
    { max: 20, message: '分类名称不能超过20个字', trigger: 'blur' }
  ]
}

const iconOptions = [
  { value: 'shield', icon: 'Umbrella' },
  { value: 'flask', icon: 'CoffeeCup' },
  { value: 'microscope', icon: 'Aim' },
  { value: 'alert', icon: 'Warning' },
  { value: 'book', icon: 'Reading' },
  { value: 'folder', icon: 'Folder' }
]

const totalCount = computed(() => {
  let count = 0
  const walk = (nodes) => nodes.forEach((node) => {
    count += 1
    if (node.children?.length) walk(node.children)
  })
  walk(tree.value)
  return count
})

const parentOptions = computed(() => {
  return tree.value
    .filter((node) => node.id !== form.id)
    .map((node) => ({ id: node.id, name: node.name }))
})

function iconComponent(icon) {
  return iconOptions.find((item) => item.value === icon)?.icon || 'Folder'
}

function parentName(node) {
  if (!node.parentId) return ''
  const walk = (nodes) => {
    for (const item of nodes) {
      if (item.id === node.parentId) return item.name
      if (item.children?.length) {
        const found = walk(item.children)
        if (found) return found
      }
    }
    return ''
  }
  return walk(tree.value)
}

async function load() {
  try {
    tree.value = await categoryApi.tree(keyword.value.trim())
    if (selected.value) {
      const found = findNode(tree.value, selected.value.id)
      selected.value = found || null
    }
    await nextTick()
    if (selected.value && treeRef.value) {
      treeRef.value.setCurrentKey(selected.value.id)
    }
  } catch (error) {
    ElMessage.error(error.message || '分类加载失败')
  }
}

function findNode(nodes, id) {
  for (const node of nodes) {
    if (node.id === id) return node
    if (node.children?.length) {
      const found = findNode(node.children, id)
      if (found) return found
    }
  }
  return null
}

function selectNode(data) {
  selected.value = data
}

function resetForm(parentId = 0) {
  Object.assign(form, {
    id: null,
    name: '',
    parentId,
    icon: parentId ? 'folder' : 'shield',
    coverUrl: '/covers/default.svg',
    sortNo: 0,
    enabled: 1
  })
}

function openCreate(parentId = 0) {
  resetForm(parentId)
  drawer.value = true
}

function openEdit(node) {
  Object.assign(form, {
    id: node.id,
    name: node.name,
    parentId: node.parentId || 0,
    icon: node.icon || 'folder',
    coverUrl: node.coverUrl || '/covers/default.svg',
    sortNo: node.sortNo ?? 0,
    enabled: node.enabled ?? 1
  })
  drawer.value = true
}

async function save() {
  try {
    await formRef.value.validate()
  } catch (error) {
    return
  }
  saving.value = true
  try {
    const payload = {
      name: form.name.trim(),
      parentId: form.parentId || 0,
      icon: form.icon,
      coverUrl: form.coverUrl,
      sortNo: form.sortNo,
      enabled: form.enabled
    }
    if (form.id) {
      await categoryApi.update(form.id, payload)
      ElMessage.success('分类已更新')
    } else {
      const id = await categoryApi.create(payload)
      ElMessage.success('分类已创建')
      selected.value = { id }
    }
    drawer.value = false
    const keepId = form.id || selected.value?.id
    await load()
    if (keepId) {
      const node = findNode(tree.value, keepId)
      if (node) selected.value = node
    }
  } catch (error) {
    ElMessage.error(error.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function remove(node) {
  try {
    await ElMessageBox.confirm(`确定删除分类“${node.name}”吗？该操作不可撤销。`, '删除分类', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await categoryApi.remove(node.id)
    ElMessage.success('分类已删除')
    selected.value = null
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error.message || '删除失败')
    }
  }
}

onMounted(load)
</script>

<style scoped>
.category-layout {
  display: grid;
  grid-template-columns: 370px minmax(0, 1fr);
  gap: 16px;
}

.tree-panel {
  min-height: 620px;
  padding-bottom: 12px;
}

.tree-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 20px 20px 14px;
}

.tree-search {
  display: flex;
  gap: 8px;
  padding: 0 18px 14px;
}

.tree-search .el-input {
  flex: 1;
}

.tree-node {
  display: flex;
  align-items: center;
  width: 100%;
  min-width: 0;
  gap: 8px;
  padding-right: 8px;
}

.node-icon {
  display: grid;
  flex: 0 0 24px;
  width: 24px;
  height: 24px;
  color: #3c806c;
  background: #eaf5f0;
  border-radius: 6px;
  place-items: center;
}

.node-name {
  overflow: hidden;
  flex: 1;
  font-size: 13px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.node-count {
  display: inline-grid;
  min-width: 22px;
  height: 18px;
  padding: 0 5px;
  color: #7a8d84;
  font-family: "Times New Roman", serif;
  font-size: 10px;
  background: #f1f6f3;
  border-radius: 9px;
  place-items: center;
}

.node-off {
  color: #a8b3ad;
}

:deep(.el-tree-node__content) {
  height: 42px;
  border-radius: 7px;
}

:deep(.el-tree-node.is-current > .el-tree-node__content) {
  background: #e9f5ef;
}

.detail-panel {
  overflow: hidden;
  min-height: 620px;
}

.detail-cover {
  position: relative;
  height: 230px;
  background-position: center;
  background-size: cover;
}

.cover-shade {
  position: absolute;
  inset: 0;
  background: linear-gradient(90deg, rgba(7, 32, 28, 0.82), rgba(7, 32, 28, 0.2));
}

.cover-copy {
  position: absolute;
  inset: auto 30px 26px;
  color: #fff;
}

.cover-copy span {
  font-family: "Times New Roman", serif;
  font-size: 10px;
  letter-spacing: 1.5px;
  opacity: 0.7;
}

.cover-copy h2 {
  margin: 8px 0 6px;
  font-size: 27px;
  font-weight: 600;
}

.cover-copy p {
  margin: 0;
  color: #c7ded6;
  font-size: 11px;
}

.detail-body {
  padding: 26px 30px;
}

.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 22px;
}

.meta-item {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 7px;
}

.meta-item span {
  color: #82938b;
  font-size: 11px;
}

.meta-item strong {
  font-size: 14px;
  font-weight: 500;
}

.meta-item .mono {
  font-family: "Times New Roman", monospace;
  color: #567067;
}

.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 30px;
}

.tips {
  display: flex;
  gap: 8px;
  align-items: flex-start;
  margin-top: 26px;
  padding: 13px 14px;
  color: #70847a;
  font-size: 11px;
  line-height: 1.7;
  background: #f5f9f7;
  border-radius: 8px;
}

.tips .el-icon {
  flex: 0 0 auto;
  margin-top: 2px;
  color: #488b76;
}

.detail-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 600px;
  padding: 40px;
  text-align: center;
}

.empty-icon {
  display: grid;
  width: 74px;
  height: 74px;
  color: #76a393;
  background: #eef7f2;
  border-radius: 20px;
  place-items: center;
}

.detail-empty h3 {
  margin: 18px 0 8px;
  font-size: 18px;
}

.detail-empty p {
  max-width: 330px;
  margin: 0 0 20px;
  color: #8b9a93;
  font-size: 12px;
  line-height: 1.8;
}

.field-hint {
  margin-top: 5px;
  color: #96a39d;
  font-size: 10px;
  line-height: 1.5;
}

.icon-picker {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.icon-choice {
  display: grid;
  width: 36px;
  height: 36px;
  color: #5b766b;
  cursor: pointer;
  background: #f7faf8;
  border: 1px solid #e1eae5;
  border-radius: 8px;
  place-items: center;
}

.icon-choice.active {
  color: #1f6f5f;
  background: #e9f5ef;
  border-color: #75b7a2;
}

.cover-preview {
  height: 84px;
  margin-top: 10px;
  background-position: center;
  background-size: cover;
  border-radius: 9px;
}

.form-two {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.drawer-foot {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 1100px) {
  .category-layout {
    grid-template-columns: 1fr;
  }
}
</style>
