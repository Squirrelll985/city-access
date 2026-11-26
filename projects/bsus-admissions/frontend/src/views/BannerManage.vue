<template>
  <div class="banner-page">
    <div class="panel">
      <div class="panel-head">
        <div>
          <div class="panel-title">首页轮播图</div>
          <div class="panel-sub">上传迎新 / 主题图片，首页自动轮播（3–5 张为宜）</div>
        </div>
        <div class="actions">
          <el-upload :show-file-list="false" :http-request="upload" accept="image/*">
            <el-button type="primary"><el-icon><Upload /></el-icon> 上传图片</el-button>
          </el-upload>
          <el-button @click="openCreate">新增（填图片地址）</el-button>
        </div>
      </div>

      <el-row :gutter="14">
        <el-col :xs="24" :sm="12" :md="8" v-for="b in list" :key="b.id">
          <div class="banner-card">
            <el-image :src="b.imageUrl" fit="cover" class="banner-img" :preview-src-list="[b.imageUrl]"
                      preview-teleported />
            <div class="banner-body">
              <div class="banner-title">{{ b.title || '（未设置标题）' }}</div>
              <div class="banner-sub">{{ b.subtitle }}</div>
              <div class="banner-meta">
                排序 {{ b.sort }} ·
                <el-tag :type="b.enabled === 1 ? 'success' : 'info'" size="small">
                  {{ b.enabled === 1 ? '启用' : '停用' }}
                </el-tag>
              </div>
              <div class="banner-ops">
                <el-button link type="primary" @click="openEdit(b)">编辑</el-button>
                <el-button link type="danger" @click="remove(b)">删除</el-button>
              </div>
            </div>
          </div>
        </el-col>
      </el-row>
      <el-empty v-if="!list.length" description="还没有轮播图" />
    </div>

    <div class="panel">
      <div class="panel-head">
        <div>
          <div class="panel-title">界面主题</div>
          <div class="panel-sub">亮色 / 暗色模式，保存后对所有访问者生效</div>
        </div>
      </div>
      <div class="theme-row">
        <div v-for="t in themes" :key="t.value" class="theme-card" :class="{ active: current === t.value }"
             @click="setTheme(t.value)">
          <div class="theme-preview" :style="{ background: t.bg }">
            <span :style="{ background: t.bar }"></span>
            <span :style="{ background: t.bar2 }"></span>
          </div>
          <div class="theme-name">{{ t.label }}</div>
          <el-icon v-if="current === t.value" class="check"><CircleCheckFilled /></el-icon>
        </div>
        <span class="muted">当前主题：{{ current === 'dark' ? '暗色' : '亮色' }}</span>
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑轮播' : '新增轮播'" width="520px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="图片">
          <div class="up-box">
            <el-image v-if="form.imageUrl" :src="form.imageUrl" fit="cover" class="up-preview" />
            <el-upload :show-file-list="false" :http-request="(o) => upload(o, true)" accept="image/*">
              <el-button size="small">上传</el-button>
            </el-upload>
          </div>
        </el-form-item>
        <el-form-item label="标题"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="副标题"><el-input v-model="form.subtitle" /></el-form-item>
        <el-form-item label="跳转链接"><el-input v-model="form.linkUrl" placeholder="/volunteer" /></el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  allBanners, configAll, createBanner, deleteBanner, saveConfig, updateBanner, uploadImage
} from '../api'
import { applyTheme, theme } from '../store/theme'

const list = ref([])
const dialogVisible = ref(false)
const form = reactive({ id: null, imageUrl: '', title: '', subtitle: '', linkUrl: '', sort: 0, enabled: 1 })
const current = ref(theme.value)

const themes = [
  { value: 'light', label: '亮色模式', bg: '#f2f4f8', bar: '#ffffff', bar2: '#e8edf5' },
  { value: 'dark', label: '暗色模式', bg: '#12151c', bar: '#1b1f29', bar2: '#262b37' }
]

async function load() {
  const res = await allBanners()
  list.value = res.data || []
}

function openCreate() {
  Object.assign(form, { id: null, imageUrl: '', title: '', subtitle: '', linkUrl: '', sort: 0, enabled: 1 })
  dialogVisible.value = true
}

function openEdit(b) {
  Object.assign(form, b)
  dialogVisible.value = true
}

async function upload({ file }, forForm = false) {
  const fd = new FormData()
  fd.append('file', file)
  const res = await uploadImage(fd, 'banner')
  if (forForm) {
    form.imageUrl = res.data.url
  } else {
    Object.assign(form, {
      id: null, imageUrl: res.data.url, title: '', subtitle: '', linkUrl: '', sort: list.value.length, enabled: 1
    })
    dialogVisible.value = true
  }
  ElMessage.success('上传成功')
}

async function save() {
  if (!form.imageUrl) {
    ElMessage.warning('请先上传图片')
    return
  }
  if (form.id) await updateBanner(form.id, { ...form })
  else await createBanner({ ...form })
  ElMessage.success('保存成功')
  dialogVisible.value = false
  load()
}

async function remove(b) {
  await ElMessageBox.confirm('确定删除这张轮播图吗？', '删除确认', { type: 'warning' })
  await deleteBanner(b.id)
  ElMessage.success('已删除')
  load()
}

async function setTheme(value) {
  applyTheme(value)
  current.value = value
  await saveConfig('theme', value)
  ElMessage.success('主题已保存')
}

onMounted(async () => {
  await load()
  const res = await configAll().catch(() => ({ data: {} }))
  current.value = res.data?.theme || theme.value
})
</script>

<style scoped>
.banner-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.panel {
  background: var(--panel);
  border-radius: 14px;
  padding: 18px 20px;
  box-shadow: 0 2px 10px rgba(31, 45, 61, 0.06);
}

.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 14px;
  flex-wrap: wrap;
}

.panel-title {
  font-size: 17px;
  font-weight: 600;
  color: var(--text);
}

.panel-sub {
  font-size: 12px;
  color: var(--text-3);
  margin-top: 2px;
}

.actions {
  display: flex;
  gap: 10px;
}

.banner-card {
  border: 1px solid var(--border);
  border-radius: 12px;
  overflow: hidden;
  margin-bottom: 14px;
}

.banner-img {
  width: 100%;
  height: 150px;
  display: block;
}

.banner-body {
  padding: 10px 12px 12px;
}

.banner-title {
  font-weight: 600;
  color: var(--text);
}

.banner-sub {
  font-size: 12px;
  color: var(--text-3);
  margin: 4px 0 6px;
  min-height: 18px;
}

.banner-meta {
  font-size: 12px;
  color: var(--text-3);
  display: flex;
  align-items: center;
  gap: 6px;
}

.banner-ops {
  margin-top: 6px;
}

.theme-row {
  display: flex;
  gap: 18px;
  align-items: center;
  flex-wrap: wrap;
}

.theme-card {
  position: relative;
  border: 2px solid var(--border);
  border-radius: 12px;
  padding: 10px;
  cursor: pointer;
  width: 150px;
}

.theme-card.active {
  border-color: var(--primary);
}

.theme-preview {
  height: 70px;
  border-radius: 8px;
  padding: 8px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.theme-preview span {
  display: block;
  height: 12px;
  border-radius: 4px;
}

.theme-name {
  text-align: center;
  font-size: 13px;
  margin-top: 8px;
  color: var(--text);
}

.check {
  position: absolute;
  right: 8px;
  top: 8px;
  color: var(--primary);
}

.up-box {
  display: flex;
  gap: 10px;
  align-items: center;
}

.up-preview {
  width: 160px;
  height: 70px;
  border-radius: 8px;
}
</style>
