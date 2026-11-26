<template>
  <div class="cat-manage">
    <div class="page-head">
      <h2>猫咪档案</h2>
      <p>维护待领养猫咪的基本资料、健康情况与救助故事</p>
    </div>

    <div class="panel">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索猫咪名字"
          clearable
          style="width: 190px"
          :prefix-icon="Search"
          @keyup.enter="search"
          @clear="search"
        />
        <el-select v-model="query.breedId" placeholder="全部品种" clearable style="width: 148px">
          <el-option v-for="item in breeds" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 136px">
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
        <div class="grow"></div>
        <el-button @click="openBreedDialog">品种管理</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增猫咪</el-button>
      </div>

      <el-table v-loading="loading" :data="list" style="width: 100%">
        <el-table-column label="封面" width="78">
          <template #default="{ row }">
            <img v-if="row.cover" :src="row.cover" class="cell-thumb" alt="" />
            <div v-else class="thumb-empty">无图</div>
          </template>
        </el-table-column>
        <el-table-column label="猫咪" min-width="176">
          <template #default="{ row }">
            <div class="cell-title">{{ row.name }}</div>
            <div class="cell-sub">编号 {{ row.id }} · {{ row.color || '毛色未填写' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="品种" width="120">
          <template #default="{ row }">{{ row.breedName || '—' }}</template>
        </el-table-column>
        <el-table-column label="月龄" width="92">
          <template #default="{ row }">{{ row.ageMonth ? row.ageMonth + ' 个月' : '—' }}</template>
        </el-table-column>
        <el-table-column label="性别" width="76">
          <template #default="{ row }">{{ genderText(row.gender) }}</template>
        </el-table-column>
        <el-table-column label="城市" width="100">
          <template #default="{ row }">{{ row.city || '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="102">
          <template #default="{ row }">
            <span class="dot-tag" :class="statusClass(row.status)">
              <i></i>{{ statusText(row.status) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="浏览" width="80">
          <template #default="{ row }">
            <span class="view-count">{{ row.viewCount || 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="186" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="toggleStatus(row)">
              {{ row.status === 3 ? '重新上架' : '下架' }}
            </el-button>
            <el-button link type="danger" @click="removeCat(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.page"
          background
          layout="total, prev, pager, next"
          :page-size="query.size"
          :total="total"
          @current-change="load"
        />
      </div>
    </div>

    <!-- 猫咪档案编辑 -->
    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑猫咪档案' : '新增猫咪档案'"
      width="720px"
      top="6vh"
      :close-on-click-modal="false"
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88px" class="cat-form">
        <div class="form-grid">
          <el-form-item label="猫咪名字" prop="name">
            <el-input v-model="form.name" placeholder="例如：奶糖" maxlength="20" />
          </el-form-item>
          <el-form-item label="品种" prop="breedId">
            <el-select v-model="form.breedId" placeholder="请选择品种" style="width: 100%">
              <el-option v-for="item in breeds" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="月龄" prop="ageMonth">
            <el-input-number v-model="form.ageMonth" :min="1" :max="240" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="性别" prop="gender">
            <el-radio-group v-model="form.gender">
              <el-radio :value="1">公猫</el-radio>
              <el-radio :value="2">母猫</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="毛色">
            <el-input v-model="form.color" placeholder="例如：银渐层" maxlength="20" />
          </el-form-item>
          <el-form-item label="所在城市" prop="city">
            <el-input v-model="form.city" placeholder="例如：杭州" maxlength="20" />
          </el-form-item>
        </div>

        <el-form-item label="封面图" prop="cover">
          <div class="cover-field">
            <div class="cover-preview">
              <img v-if="form.cover" :src="form.cover" alt="" />
              <span v-else class="cover-empty">暂无封面</span>
            </div>
            <div class="cover-actions">
              <el-upload
                :show-file-list="false"
                :disabled="coverUploading"
                accept="image/*"
                :http-request="uploadCover"
              >
                <el-button plain :loading="coverUploading">上传封面</el-button>
              </el-upload>
              <el-button v-if="form.cover" link type="danger" @click="form.cover = ''">移除</el-button>
              <p class="field-tip">建议 800 × 800 正方形图片，支持 JPG / PNG</p>
            </div>
          </div>
        </el-form-item>

        <el-form-item label="轮播图">
          <div class="img-grid">
            <div v-for="(url, index) in imageUrls" :key="url + index" class="img-cell">
              <img :src="url" alt="" />
              <button type="button" class="img-del" title="移除" @click="removeImage(index)">×</button>
            </div>
            <el-upload
              v-if="imageUrls.length < 3"
              :show-file-list="false"
              :disabled="imageUploading"
              accept="image/*"
              :http-request="uploadExtra"
            >
              <div class="img-add">
                <el-icon><Plus /></el-icon>
                <span>添加</span>
              </div>
            </el-upload>
            <div class="field-tip img-tip">最多上传 3 张，用于详情页轮播展示</div>
          </div>
        </el-form-item>

        <div class="form-grid">
          <el-form-item label="健康状况">
            <el-input v-model="form.healthStatus" placeholder="例如：已体检，健康" maxlength="40" />
          </el-form-item>
          <el-form-item label="所在状态">
            <el-select v-model="form.status" style="width: 100%">
              <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="是否绝育">
            <el-radio-group v-model="form.sterilized">
              <el-radio :value="1">已绝育</el-radio>
              <el-radio :value="0">未绝育</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="是否疫苗">
            <el-radio-group v-model="form.vaccinated">
              <el-radio :value="1">已接种</el-radio>
              <el-radio :value="0">未接种</el-radio>
            </el-radio-group>
          </el-form-item>
        </div>

        <el-form-item label="性格描述">
          <el-input
            v-model="form.catCharacter"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="例如：亲人、不怕生，喜欢趴在窗台晒太阳"
          />
        </el-form-item>

        <el-form-item label="救助故事">
          <el-input
            v-model="form.story"
            type="textarea"
            :rows="4"
            maxlength="800"
            show-word-limit
            placeholder="记录猫咪的来源与救助经过，帮助领养人了解它的过往"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存档案</el-button>
      </template>
    </el-dialog>

    <!-- 品种管理 -->
    <el-dialog v-model="breedDialog" title="品种管理" width="600px" :close-on-click-modal="false">
      <el-form ref="breedFormRef" :model="breedForm" :rules="breedRules" label-width="76px" class="breed-form">
        <div class="breed-row">
          <el-form-item label="品种名称" prop="name">
            <el-input v-model="breedForm.name" placeholder="例如：英国短毛猫" maxlength="20" style="width: 180px" />
          </el-form-item>
          <el-form-item label="排序">
            <el-input-number v-model="breedForm.sort" :min="0" :max="999" controls-position="right" style="width: 100px" />
          </el-form-item>
          <el-button type="primary" :loading="breedSaving" @click="submitBreed">
            {{ breedForm.id ? '保存修改' : '添加品种' }}
          </el-button>
          <el-button v-if="breedForm.id" @click="resetBreedForm">取消</el-button>
        </div>
        <el-form-item label="品种简介">
          <el-input v-model="breedForm.intro" placeholder="一句话介绍该品种的体型与性格（选填）" maxlength="120" />
        </el-form-item>
      </el-form>

      <el-table :data="breeds" size="small" max-height="300" v-loading="breedLoading">
        <el-table-column prop="name" label="品种" min-width="120" />
        <el-table-column prop="sort" label="排序" width="70" />
        <el-table-column prop="intro" label="简介" min-width="180" show-overflow-tooltip />
        <el-table-column label="操作" width="110">
          <template #default="{ row }">
            <el-button link type="primary" @click="editBreed(row)">编辑</el-button>
            <el-button link type="danger" @click="removeBreed(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <template #footer>
        <el-button @click="breedDialog = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import {
  deleteBreed,
  deleteCat,
  getBreeds,
  getCats,
  saveBreed,
  saveCat,
  setCatStatus,
  uploadImage
} from '../api'

defineOptions({ name: 'CatManage' })

const statusOptions = [
  { label: '待领养', value: 0 },
  { label: '审核中', value: 1 },
  { label: '已领养', value: 2 },
  { label: '已下架', value: 3 }
]

const list = ref([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ page: 1, size: 8, keyword: '', breedId: null, status: null })

const breeds = ref([])
const breedLoading = ref(false)

/* ---------------- 列表 ---------------- */
async function load() {
  loading.value = true
  try {
    const res = await getCats({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined,
      breedId: query.breedId || undefined,
      status: query.status === null ? undefined : query.status
    })
    list.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (e) {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

function resetQuery() {
  query.keyword = ''
  query.breedId = null
  query.status = null
  query.page = 1
  load()
}

async function loadBreeds() {
  breedLoading.value = true
  try {
    const res = await getBreeds()
    breeds.value = res.data || []
  } catch (e) {
    breeds.value = []
  } finally {
    breedLoading.value = false
  }
}

/* ---------------- 文案映射 ---------------- */
function genderText(gender) {
  if (gender === 1) return '公猫'
  if (gender === 2) return '母猫'
  return '未知'
}

function statusText(status) {
  const item = statusOptions.find((s) => s.value === status)
  return item ? item.label : '未知'
}

function statusClass(status) {
  if (status === 0) return 'ok'
  if (status === 1) return 'warn'
  if (status === 2) return 'info'
  return ''
}

/* ---------------- 猫咪表单 ---------------- */
const dialogVisible = ref(false)
const saving = ref(false)
const coverUploading = ref(false)
const imageUploading = ref(false)
const formRef = ref(null)
const imageUrls = ref([])

const emptyForm = () => ({
  id: null,
  name: '',
  breedId: null,
  ageMonth: 6,
  gender: 1,
  color: '',
  city: '',
  cover: '',
  healthStatus: '',
  sterilized: 0,
  vaccinated: 0,
  catCharacter: '',
  story: '',
  status: 0
})

const form = reactive(emptyForm())

const rules = {
  name: [{ required: true, message: '请填写猫咪名字', trigger: 'blur' }],
  breedId: [{ required: true, message: '请选择猫咪品种', trigger: 'change' }],
  ageMonth: [{ required: true, message: '请填写月龄', trigger: 'blur' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }],
  city: [{ required: true, message: '请填写所在城市', trigger: 'blur' }],
  cover: [{ required: true, message: '请上传封面图', trigger: 'change' }]
}

function resetForm() {
  Object.assign(form, emptyForm())
  imageUrls.value = []
  formRef.value?.clearValidate()
}

function openCreate() {
  Object.assign(form, emptyForm())
  imageUrls.value = []
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, emptyForm(), {
    id: row.id,
    name: row.name,
    breedId: row.breedId,
    ageMonth: row.ageMonth || 1,
    gender: row.gender || 1,
    color: row.color || '',
    city: row.city || '',
    cover: row.cover || '',
    healthStatus: row.healthStatus || '',
    sterilized: row.sterilized ?? 0,
    vaccinated: row.vaccinated ?? 0,
    catCharacter: row.catCharacter || '',
    story: row.story || '',
    status: row.status ?? 0
  })
  imageUrls.value = (row.images || '')
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)
    .slice(0, 3)
  dialogVisible.value = true
}

async function uploadCover(options) {
  const data = new FormData()
  data.append('file', options.file)
  coverUploading.value = true
  try {
    const res = await uploadImage(data)
    form.cover = res.data?.url || ''
    ElMessage.success('封面已上传')
    return form.cover
  } finally {
    coverUploading.value = false
  }
}

async function uploadExtra(options) {
  const data = new FormData()
  data.append('file', options.file)
  imageUploading.value = true
  try {
    const res = await uploadImage(data)
    const url = res.data?.url || ''
    if (url && imageUrls.value.length < 3) {
      imageUrls.value.push(url)
      ElMessage.success('图片已上传')
    }
    return url
  } finally {
    imageUploading.value = false
  }
}

function removeImage(index) {
  imageUrls.value.splice(index, 1)
}

async function submitForm() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  saving.value = true
  try {
    await saveCat({ ...form, images: imageUrls.value.join(',') })
    ElMessage.success(form.id ? '猫咪档案已更新' : '猫咪档案已创建')
    dialogVisible.value = false
    if (!form.id) {
      query.page = 1
    }
    load()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row) {
  const next = row.status === 3 ? 0 : 3
  try {
    await setCatStatus(row.id, next)
    ElMessage.success(next === 3 ? '已将该猫咪下架' : '已重新上架')
    load()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  }
}

async function removeCat(row) {
  try {
    await ElMessageBox.confirm(`确定删除「${row.name}」的档案吗？删除后不可恢复。`, '删除档案', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteCat(row.id)
    ElMessage.success('已删除')
    if (list.value.length === 1 && query.page > 1) {
      query.page -= 1
    }
    load()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  }
}

/* ---------------- 品种管理 ---------------- */
const breedDialog = ref(false)
const breedSaving = ref(false)
const breedFormRef = ref(null)
const breedForm = reactive({ id: null, name: '', intro: '', sort: 0 })

const breedRules = {
  name: [{ required: true, message: '请填写品种名称', trigger: 'blur' }]
}

function resetBreedForm() {
  breedForm.id = null
  breedForm.name = ''
  breedForm.intro = ''
  breedForm.sort = 0
  breedFormRef.value?.clearValidate()
}

function openBreedDialog() {
  resetBreedForm()
  breedDialog.value = true
  loadBreeds()
}

function editBreed(row) {
  breedForm.id = row.id
  breedForm.name = row.name
  breedForm.intro = row.intro || ''
  breedForm.sort = row.sort || 0
  breedFormRef.value?.clearValidate()
}

async function submitBreed() {
  if (!breedFormRef.value) return
  try {
    await breedFormRef.value.validate()
  } catch (e) {
    return
  }
  breedSaving.value = true
  try {
    await saveBreed({ ...breedForm })
    ElMessage.success(breedForm.id ? '品种已更新' : '品种已添加')
    resetBreedForm()
    await loadBreeds()
    load()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  } finally {
    breedSaving.value = false
  }
}

async function removeBreed(row) {
  try {
    await ElMessageBox.confirm(`确定删除品种「${row.name}」吗？`, '删除品种', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteBreed(row.id)
    ElMessage.success('已删除')
    if (breedForm.id === row.id) resetBreedForm()
    loadBreeds()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  }
}

onMounted(() => {
  load()
  loadBreeds()
})
</script>

<style scoped>
.thumb-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 46px;
  height: 46px;
  border: 1px dashed var(--line);
  border-radius: 9px;
  background: #faf7f2;
  color: var(--ink-4);
  font-size: 11px;
}

.view-count {
  color: var(--ink-3);
  font-family: "Times New Roman", Georgia, serif;
  font-size: 14px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  padding: 14px 20px;
  border-top: 1px solid var(--line);
}

/* ---------------- 表单 ---------------- */
.cat-form :deep(.el-form-item) {
  margin-bottom: 20px;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  column-gap: 20px;
}

.field-tip {
  margin: 0;
  color: var(--ink-4);
  font-size: 11.5px;
  line-height: 1.6;
}

.cover-field {
  display: flex;
  align-items: flex-start;
  gap: 16px;
}

.cover-preview {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 96px;
  height: 96px;
  overflow: hidden;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #faf7f2;
}

.cover-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-empty {
  color: var(--ink-4);
  font-size: 11.5px;
}

.cover-actions {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 8px;
  padding-top: 4px;
}

.cover-actions :deep(.el-button + .el-button) {
  margin-left: 0;
}

.img-grid {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.img-cell {
  position: relative;
  width: 78px;
  height: 78px;
  overflow: hidden;
  border-radius: 10px;
  background: #f4efe7;
}

.img-cell img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.img-del {
  position: absolute;
  top: 4px;
  right: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 19px;
  height: 19px;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: rgba(32, 29, 25, 0.62);
  color: #fff;
  font-size: 13px;
  line-height: 1;
  cursor: pointer;
}

.img-del:hover {
  background: var(--red);
}

.img-add {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  width: 78px;
  height: 78px;
  border: 1px dashed #d8cdbd;
  border-radius: 10px;
  background: #faf7f2;
  color: var(--ink-3);
  font-size: 11.5px;
  cursor: pointer;
  transition: all 0.18s;
}

.img-add:hover {
  border-color: var(--orange);
  color: var(--orange-d);
}

.img-tip {
  width: 100%;
  margin-top: 2px;
}

/* ---------------- 品种 ---------------- */
.breed-form {
  padding-bottom: 6px;
}

.breed-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  flex-wrap: wrap;
}

.breed-form :deep(.el-form-item) {
  margin-bottom: 14px;
}

.breed-form .breed-row :deep(.el-button) {
  margin-top: 0;
}
</style>
