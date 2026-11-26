<template>
  <div class="product-manage">
    <div class="page-head">
      <h2>商品管理</h2>
      <p>维护商城商品的分类、价格与库存，控制上下架状态</p>
    </div>

    <div class="panel">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索商品名称"
          clearable
          style="width: 190px"
          :prefix-icon="Search"
          @keyup.enter="search"
          @clear="search"
        />
        <el-select v-model="query.categoryId" placeholder="全部分类" clearable style="width: 150px">
          <el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 132px">
          <el-option label="在售" :value="1" />
          <el-option label="已下架" :value="0" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
        <div class="grow"></div>
        <el-button @click="openCategoryDialog">分类管理</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增商品</el-button>
      </div>

      <el-table v-loading="loading" :data="list" style="width: 100%">
        <el-table-column label="图片" width="78">
          <template #default="{ row }">
            <img v-if="row.cover" :src="row.cover" class="cell-thumb" alt="" />
            <div v-else class="thumb-empty">无图</div>
          </template>
        </el-table-column>
        <el-table-column label="商品" min-width="210">
          <template #default="{ row }">
            <div class="cell-title">{{ row.name }}</div>
            <div class="cell-sub">{{ row.subtitle || '暂无副标题' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="分类" width="120">
          <template #default="{ row }">{{ row.categoryName || '—' }}</template>
        </el-table-column>
        <el-table-column label="价格" width="132">
          <template #default="{ row }">
            <div class="money">¥{{ money(row.price) }}</div>
            <div v-if="Number(row.originalPrice) > 0" class="origin">¥{{ money(row.originalPrice) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="库存" width="86">
          <template #default="{ row }">
            <span :class="['stock', Number(row.stock) <= 5 ? 'low' : '']">{{ row.stock ?? 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column label="销量" width="86">
          <template #default="{ row }">
            <span class="sales">{{ row.sales || 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="126">
          <template #default="{ row }">
            <div class="status-cell">
              <el-switch
                :model-value="row.status === 1"
                :loading="switchingId === row.id"
                @change="(val) => toggleStatus(row, val)"
              />
              <span>{{ row.status === 1 ? '在售' : '已下架' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="132" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="removeProduct(row)">删除</el-button>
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

    <!-- 商品编辑 -->
    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑商品' : '新增商品'"
      width="700px"
      top="7vh"
      :close-on-click-modal="false"
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="86px" class="product-form">
        <div class="form-grid">
          <el-form-item label="商品分类" prop="categoryId">
            <el-select v-model="form.categoryId" placeholder="请选择分类" style="width: 100%">
              <el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="商品名称" prop="name">
            <el-input v-model="form.name" placeholder="例如：天然豆腐猫砂 6L" maxlength="40" />
          </el-form-item>
        </div>

        <el-form-item label="副标题">
          <el-input v-model="form.subtitle" placeholder="一句话卖点，展示在商品名称下方" maxlength="60" />
        </el-form-item>

        <div class="form-grid">
          <el-form-item label="售价" prop="price">
            <el-input-number
              v-model="form.price"
              :min="0"
              :max="99999"
              :precision="2"
              :step="1"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="原价">
            <el-input-number
              v-model="form.originalPrice"
              :min="0"
              :max="99999"
              :precision="2"
              :step="1"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="库存" prop="stock">
            <el-input-number v-model="form.stock" :min="0" :max="99999" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="计价单位" prop="unit">
            <el-input v-model="form.unit" placeholder="例如：袋 / 件 / 盒" maxlength="10" />
          </el-form-item>
        </div>

        <el-form-item label="商品封面" prop="cover">
          <div class="cover-field">
            <div class="cover-preview">
              <img v-if="form.cover" :src="form.cover" alt="" />
              <span v-else class="cover-empty">暂无图片</span>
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

        <el-form-item label="商品状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">上架在售</el-radio>
            <el-radio :value="0">暂不上架</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="商品详情">
          <el-input
            v-model="form.detail"
            type="textarea"
            :rows="5"
            maxlength="1000"
            show-word-limit
            placeholder="填写规格、适用猫咪、使用方法等说明"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存商品</el-button>
      </template>
    </el-dialog>

    <!-- 分类管理 -->
    <el-dialog v-model="categoryDialog" title="分类管理" width="560px" :close-on-click-modal="false">
      <el-form ref="categoryFormRef" :model="categoryForm" :rules="categoryRules" label-width="72px">
        <div class="category-row">
          <el-form-item label="分类名称" prop="name">
            <el-input v-model="categoryForm.name" placeholder="例如：猫粮主食" maxlength="20" style="width: 180px" />
          </el-form-item>
          <el-form-item label="排序">
            <el-input-number v-model="categoryForm.sort" :min="0" :max="999" controls-position="right" style="width: 100px" />
          </el-form-item>
          <el-button type="primary" :loading="categorySaving" @click="submitCategory">
            {{ categoryForm.id ? '保存修改' : '添加分类' }}
          </el-button>
          <el-button v-if="categoryForm.id" @click="resetCategoryForm">取消</el-button>
        </div>
      </el-form>

      <el-table :data="categories" size="small" max-height="300" v-loading="categoryLoading">
        <el-table-column prop="name" label="分类名称" min-width="140" />
        <el-table-column prop="sort" label="排序" width="80" />
        <el-table-column label="操作" width="110">
          <template #default="{ row }">
            <el-button link type="primary" @click="editCategory(row)">编辑</el-button>
            <el-button link type="danger" @click="removeCategory(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <template #footer>
        <el-button @click="categoryDialog = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import {
  deleteCategory,
  deleteProduct,
  getCategories,
  getProducts,
  saveCategory,
  saveProduct,
  setProductStatus,
  uploadImage
} from '../api'

defineOptions({ name: 'ProductManage' })

const list = ref([])
const total = ref(0)
const loading = ref(false)
const switchingId = ref(null)
const query = reactive({ page: 1, size: 8, keyword: '', categoryId: null, status: null })

const categories = ref([])
const categoryLoading = ref(false)

function money(value) {
  return Number(value || 0).toFixed(2)
}

async function load() {
  loading.value = true
  try {
    const res = await getProducts({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined,
      categoryId: query.categoryId || undefined,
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

async function loadCategories() {
  categoryLoading.value = true
  try {
    const res = await getCategories()
    categories.value = res.data || []
  } catch (e) {
    categories.value = []
  } finally {
    categoryLoading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

function resetQuery() {
  query.keyword = ''
  query.categoryId = null
  query.status = null
  query.page = 1
  load()
}

/* ---------------- 商品表单 ---------------- */
const dialogVisible = ref(false)
const saving = ref(false)
const coverUploading = ref(false)
const formRef = ref(null)

const emptyForm = () => ({
  id: null,
  categoryId: null,
  name: '',
  subtitle: '',
  cover: '',
  price: null,
  originalPrice: 0,
  stock: 0,
  unit: '件',
  detail: '',
  status: 1
})

const form = reactive(emptyForm())

const rules = {
  categoryId: [{ required: true, message: '请选择商品分类', trigger: 'change' }],
  name: [{ required: true, message: '请填写商品名称', trigger: 'blur' }],
  price: [{ required: true, message: '请填写商品售价', trigger: 'blur' }],
  stock: [{ required: true, message: '请填写库存数量', trigger: 'blur' }],
  unit: [{ required: true, message: '请填写计价单位', trigger: 'blur' }],
  cover: [{ required: true, message: '请上传商品封面', trigger: 'change' }]
}

function resetForm() {
  Object.assign(form, emptyForm())
  formRef.value?.clearValidate()
}

function openCreate() {
  Object.assign(form, emptyForm())
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, emptyForm(), {
    id: row.id,
    categoryId: row.categoryId,
    name: row.name,
    subtitle: row.subtitle || '',
    cover: row.cover || '',
    price: Number(row.price || 0),
    originalPrice: Number(row.originalPrice || 0),
    stock: row.stock ?? 0,
    unit: row.unit || '件',
    detail: row.detail || '',
    status: row.status ?? 1
  })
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

async function submitForm() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  saving.value = true
  try {
    await saveProduct({ ...form })
    ElMessage.success(form.id ? '商品已更新' : '商品已创建')
    dialogVisible.value = false
    if (!form.id) query.page = 1
    load()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row, checked) {
  switchingId.value = row.id
  try {
    await setProductStatus(row.id, checked ? 1 : 0)
    row.status = checked ? 1 : 0
    ElMessage.success(checked ? '商品已上架' : '商品已下架')
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  } finally {
    switchingId.value = null
  }
}

async function removeProduct(row) {
  try {
    await ElMessageBox.confirm(`确定删除商品「${row.name}」吗？删除后不可恢复。`, '删除商品', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteProduct(row.id)
    ElMessage.success('已删除')
    if (list.value.length === 1 && query.page > 1) {
      query.page -= 1
    }
    load()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  }
}

/* ---------------- 分类管理 ---------------- */
const categoryDialog = ref(false)
const categorySaving = ref(false)
const categoryFormRef = ref(null)
const categoryForm = reactive({ id: null, name: '', sort: 0 })

const categoryRules = {
  name: [{ required: true, message: '请填写分类名称', trigger: 'blur' }]
}

function resetCategoryForm() {
  categoryForm.id = null
  categoryForm.name = ''
  categoryForm.sort = 0
  categoryFormRef.value?.clearValidate()
}

function openCategoryDialog() {
  resetCategoryForm()
  categoryDialog.value = true
  loadCategories()
}

function editCategory(row) {
  categoryForm.id = row.id
  categoryForm.name = row.name
  categoryForm.sort = row.sort || 0
  categoryFormRef.value?.clearValidate()
}

async function submitCategory() {
  if (!categoryFormRef.value) return
  try {
    await categoryFormRef.value.validate()
  } catch (e) {
    return
  }
  categorySaving.value = true
  try {
    await saveCategory({ ...categoryForm })
    ElMessage.success(categoryForm.id ? '分类已更新' : '分类已添加')
    resetCategoryForm()
    await loadCategories()
    load()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  } finally {
    categorySaving.value = false
  }
}

async function removeCategory(row) {
  try {
    await ElMessageBox.confirm(`确定删除分类「${row.name}」吗？`, '删除分类', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteCategory(row.id)
    ElMessage.success('已删除')
    if (categoryForm.id === row.id) resetCategoryForm()
    loadCategories()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  }
}

onMounted(() => {
  load()
  loadCategories()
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

.money {
  color: var(--orange-d);
  font-family: "Times New Roman", Georgia, serif;
  font-size: 15px;
  font-weight: 700;
}

.origin {
  color: var(--ink-4);
  font-size: 11.5px;
  text-decoration: line-through;
}

.stock {
  color: var(--ink-2);
  font-family: "Times New Roman", Georgia, serif;
  font-size: 14px;
}

.stock.low {
  color: var(--red);
  font-weight: 700;
}

.sales {
  color: var(--ink-3);
  font-family: "Times New Roman", Georgia, serif;
  font-size: 14px;
}

.status-cell {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--ink-3);
  font-size: 12px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  padding: 14px 20px;
  border-top: 1px solid var(--line);
}

/* ---------------- 表单 ---------------- */
.product-form :deep(.el-form-item) {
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

/* ---------------- 分类 ---------------- */
.category-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  flex-wrap: wrap;
}

.category-row :deep(.el-form-item) {
  margin-bottom: 14px;
}
</style>
