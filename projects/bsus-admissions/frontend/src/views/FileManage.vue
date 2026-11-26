<template>
  <div class="file-page">
    <div class="panel">
      <div class="panel-head">
        <div>
          <div class="panel-title">文件资源管理</div>
          <div class="panel-sub">Banner、宿舍图片、招生简章等上传记录（文件存于 backend/uploads）</div>
        </div>
        <div class="actions">
          <el-select v-model="fileType" placeholder="全部类型" clearable style="width: 140px" @change="reload">
            <el-option label="banner" value="banner" />
            <el-option label="dorm" value="dorm" />
            <el-option label="brochure" value="brochure" />
            <el-option label="common" value="common" />
          </el-select>
          <el-upload :show-file-list="false" :http-request="upload" accept="image/*">
            <el-button type="primary"><el-icon><Upload /></el-icon> 上传图片</el-button>
          </el-upload>
        </div>
      </div>

      <el-row :gutter="14">
        <el-col :xs="24" :sm="12" :md="6" v-for="f in rows" :key="f.id">
          <div class="file-card">
            <el-image :src="f.path" fit="cover" class="file-img" :preview-src-list="[f.path]" preview-teleported />
            <div class="file-body">
              <div class="file-name" :title="f.fileName">{{ f.fileName }}</div>
              <div class="file-meta">
                <el-tag size="small" effect="plain">{{ f.fileType }}</el-tag>
                <span>{{ sizeText(f.size) }}</span>
              </div>
              <div class="file-ops">
                <el-button link type="primary" @click="copy(f.path)">复制地址</el-button>
                <el-button link type="danger" @click="remove(f)">删除</el-button>
              </div>
            </div>
          </div>
        </el-col>
      </el-row>
      <el-empty v-if="!rows.length" description="还没有上传记录，上传一张图片试试" />

      <div class="pager">
        <el-pagination background layout="total, prev, pager, next" :total="total"
                       v-model:current-page="current" :page-size="size" @current-change="load" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '../api/request'
import { uploadImage } from '../api'

const rows = ref([])
const total = ref(0)
const current = ref(1)
const size = 12
const fileType = ref('')

async function load() {
  const res = await request.get('/file/page', {
    params: { current: current.value, size, fileType: fileType.value }
  })
  rows.value = res.data.records || []
  total.value = Number(res.data.total || 0)
}

function reload() {
  current.value = 1
  load()
}

async function upload({ file }) {
  const fd = new FormData()
  fd.append('file', file)
  await uploadImage(fd, fileType.value || 'common')
  ElMessage.success('上传成功')
  reload()
}

function sizeText(n) {
  if (!n) return '-'
  return n > 1024 * 1024 ? `${(n / 1024 / 1024).toFixed(1)} MB` : `${Math.round(n / 1024)} KB`
}

async function copy(path) {
  const url = `${location.origin}${path}`
  await navigator.clipboard.writeText(url).catch(() => {})
  ElMessage.success('已复制：' + url)
}

async function remove(f) {
  await ElMessageBox.confirm('确定删除这条文件记录吗？（磁盘文件保留）', '删除确认', { type: 'warning' })
  await request.delete(`/file/${f.id}`)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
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

.file-card {
  border: 1px solid var(--border);
  border-radius: 12px;
  overflow: hidden;
  margin-bottom: 14px;
}

.file-img {
  width: 100%;
  height: 130px;
  display: block;
}

.file-body {
  padding: 10px 12px 12px;
}

.file-name {
  font-size: 13px;
  color: var(--text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.file-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--text-3);
  margin: 6px 0;
}

.file-ops {
  display: flex;
  gap: 6px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 8px;
}
</style>
