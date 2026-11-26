<template>
  <div class="dorm-manage">
    <div class="panel">
      <div class="panel-head">
        <span class="panel-title">宿舍管理</span>
        <span class="panel-sub">为院校维护宿舍房型与实景图片，学生端在「院校详情 → 宿舍条件」查看</span>
      </div>
      <div class="filter-bar">
        <el-select v-model="universityId" placeholder="请选择院校" filterable style="width: 260px"
                   @change="load">
          <el-option v-for="u in universities" :key="u.id" :label="u.name" :value="u.id" />
        </el-select>
        <el-button type="success" :disabled="!universityId" @click="openCreate">新增房型</el-button>
        <el-button v-if="universityId" @click="goDetail">查看院校详情</el-button>
      </div>

      <el-empty v-if="!universityId" description="请先选择院校" />
      <el-table v-else v-loading="loading" :data="rows" border stripe>
        <el-table-column label="图片" width="120">
          <template #default="{ row }">
            <el-image v-if="row.imageList?.length" :src="row.imageList[0]" fit="cover"
                      :preview-src-list="row.imageList" preview-teleported
                      style="width: 88px; height: 60px; border-radius: 6px" />
            <span v-else class="no-img">无图</span>
          </template>
        </el-table-column>
        <el-table-column prop="campus" label="校区" width="120" />
        <el-table-column prop="roomType" label="房型" min-width="180" />
        <el-table-column prop="bedCount" label="床位" width="80" />
        <el-table-column prop="price" label="住宿费(元/年)" width="130" />
        <el-table-column label="设施" min-width="220">
          <template #default="{ row }">
            <el-tag v-for="f in row.facilityList" :key="f" size="small" effect="plain" type="info"
                    style="margin: 2px">{{ f }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sortOrder" label="排序" width="80" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑房型' : '新增房型'" width="640px">
      <el-form :model="form" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="校区"><el-input v-model="form.campus" placeholder="如：主校区" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="床位"><el-input-number v-model="form.bedCount" :min="1" :max="12" /></el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="房型名称">
          <el-input v-model="form.roomType" placeholder="如：四人间（上床下桌）" />
        </el-form-item>
        <el-row>
          <el-col :span="12">
            <el-form-item label="住宿费">
              <el-input-number v-model="form.price" :min="0" :step="100" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序">
              <el-input-number v-model="form.sortOrder" :min="0" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="设施">
          <el-input v-model="form.facilities" placeholder="逗号分隔，如：空调,独立卫浴,热水器" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="form.description" type="textarea" :rows="2" />
        </el-form-item>

        <el-form-item label="图片">
          <div class="upload-box">
            <div v-for="(img, idx) in form.imageList" :key="img" class="upload-item">
              <el-image :src="img" fit="cover" :preview-src-list="form.imageList"
                        :initial-index="idx" preview-teleported class="upload-img" />
              <el-icon class="del" @click="form.imageList.splice(idx, 1)"><CircleCloseFilled /></el-icon>
            </div>
            <el-upload :show-file-list="false" :http-request="doUpload" accept="image/*">
              <div class="upload-add">
                <el-icon :size="20"><Plus /></el-icon>
                <span>上传</span>
              </div>
            </el-upload>
          </div>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createDorm, deleteDorm, listDorm, universityOptions, uploadImage, updateDorm
} from '../api'

const router = useRouter()
const loading = ref(false)
const saving = ref(false)
const universities = ref([])
const universityId = ref(null)
const rows = ref([])
const dialogVisible = ref(false)
const form = reactive(emptyForm())

function emptyForm() {
  return {
    id: null, universityId: null, campus: '', roomType: '', bedCount: 4, price: 1200,
    facilities: '', description: '', imageList: [], sortOrder: 0, status: 1
  }
}

async function load() {
  if (!universityId.value) {
    rows.value = []
    return
  }
  loading.value = true
  try {
    const res = await listDorm(universityId.value)
    rows.value = res.data || []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  Object.assign(form, emptyForm())
  form.universityId = universityId.value
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, {
    ...emptyForm(),
    ...row,
    imageList: [...(row.imageList || [])]
  })
  dialogVisible.value = true
}

async function doUpload({ file }) {
  const fd = new FormData()
  fd.append('file', file)
  const res = await uploadImage(fd, 'dorm')
  form.imageList.push(res.data.url)
}

async function save() {
  if (!form.roomType) {
    ElMessage.warning('请填写房型名称')
    return
  }
  saving.value = true
  try {
    const payload = { ...form, imageUrls: form.imageList.join(',') }
    delete payload.imageList
    if (form.id) {
      await updateDorm(form.id, payload)
      ElMessage.success('保存成功')
    } else {
      await createDorm(payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确定删除房型「${row.roomType}」吗？`, '删除确认', { type: 'warning' })
  await deleteDorm(row.id)
  ElMessage.success('删除成功')
  load()
}

function goDetail() {
  router.push(`/college/${universityId.value}`)
}

onMounted(async () => {
  const res = await universityOptions()
  universities.value = res.data || []
  if (universities.value.length) {
    universityId.value = universities.value[0].id
    await load()
  }
})
</script>

<style scoped>
.dorm-manage {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.panel {
  background: #fff;
  border-radius: 12px;
  padding: 16px 18px;
  box-shadow: 0 2px 10px rgba(31, 45, 61, 0.05);
}

.panel-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin-bottom: 12px;
}

.panel-title {
  font-size: 15px;
  font-weight: 600;
}

.panel-sub {
  font-size: 12px;
  color: #9aa5b5;
}

.filter-bar {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.no-img {
  color: #b6bfcd;
  font-size: 12px;
}

.upload-box {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.upload-item {
  position: relative;
  width: 96px;
  height: 72px;
  border-radius: 8px;
  overflow: hidden;
}

.upload-img {
  width: 100%;
  height: 100%;
}

.del {
  position: absolute;
  right: 2px;
  top: 2px;
  color: #fff;
  background: rgba(0, 0, 0, 0.45);
  border-radius: 50%;
  cursor: pointer;
  font-size: 16px;
}

.upload-add {
  width: 96px;
  height: 72px;
  border: 1px dashed #cdd4e0;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  color: #8b97a9;
  font-size: 12px;
  cursor: pointer;
}

.upload-add:hover {
  border-color: #4f6ef7;
  color: #4f6ef7;
}
</style>
