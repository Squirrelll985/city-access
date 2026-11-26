<template>
  <div class="admin-card">
    <div class="toolbar">
      <el-input v-model="query.keyword" placeholder="商品名称关键词" clearable style="width: 200px"
                @keyup.enter="reload" @clear="reload" />
      <el-cascader v-model="query.categoryId" :options="categoryOptions" :props="cascaderProps"
                   placeholder="全部分类" clearable style="width: 200px" />
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
        <el-option label="已上架" :value="1" />
        <el-option label="已下架" :value="0" />
      </el-select>
      <el-button type="primary" @click="reload">查询</el-button>
      <el-button @click="resetQuery">重置</el-button>
      <div class="spacer" />
      <el-button type="danger" @click="openDialog()">新增商品</el-button>
    </div>

    <el-table v-loading="loading" :data="rows">
      <el-table-column label="商品" min-width="300">
        <template #default="{ row }">
          <div class="product-cell">
            <img :src="row.mainImage" class="thumb" alt="" />
            <div class="product-text">
              <div class="name">{{ row.name }}</div>
              <div class="text-muted">ID：{{ row.id }}</div>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="categoryName" label="分类" width="110" />
      <el-table-column label="售价" width="110">
        <template #default="{ row }"><span class="price">¥{{ money(row.price) }}</span></template>
      </el-table-column>
      <el-table-column label="库存" width="100" align="center">
        <template #default="{ row }">
          <span :class="{ 'stock-warn': row.stock <= 10 }">{{ row.stock }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="sales" label="销量" width="90" align="center" />
      <el-table-column label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-switch :model-value="row.status === 1" @change="(value) => switchStatus(row, value)" />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" align="center">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination v-model:current-page="query.pageNum" background layout="prev, pager, next, total"
                     :page-size="query.pageSize" :total="total" @current-change="load" />
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑商品' : '新增商品'" width="700px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="商品名称"><el-input v-model="form.name" maxlength="100" show-word-limit /></el-form-item>
        <el-form-item label="所属分类">
          <el-cascader v-model="form.categoryId" :options="categoryOptions" :props="cascaderProps"
                       placeholder="请选择分类" style="width: 100%" />
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="售价">
              <el-input-number v-model="form.price" :min="0" :precision="2" :step="10" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="市场价">
              <el-input-number v-model="form.marketPrice" :min="0" :precision="2" :step="10" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="库存">
              <el-input-number v-model="form.stock" :min="0" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="上架销售">
              <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="商品主图">
          <el-upload :show-file-list="false" :http-request="uploadMain" accept="image/*">
            <img v-if="form.mainImage" :src="form.mainImage" class="upload-img" alt="" />
            <div v-else class="upload-box">
              <el-icon><Plus /></el-icon>
              <span>上传图片</span>
            </div>
          </el-upload>
        </el-form-item>
        <el-form-item label="商品详情">
          <el-input v-model="form.detail" type="textarea" :rows="4" maxlength="500" show-word-limit />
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
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { categoryApi, productApi, uploadApi } from '../../api'
import { money } from '../../utils/constants'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const categoryOptions = ref([])
const cascaderProps = {
  value: 'id',
  label: 'name',
  children: 'children',
  checkStrictly: true,
  emitPath: false
}

const query = reactive({ pageNum: 1, pageSize: 10, keyword: '', categoryId: null, status: null })
const form = reactive({
  id: null,
  name: '',
  categoryId: null,
  price: 0,
  marketPrice: 0,
  stock: 0,
  mainImage: '',
  detail: '',
  status: 1
})

async function load() {
  loading.value = true
  try {
    const data = await productApi.adminPage({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      keyword: query.keyword || undefined,
      categoryId: query.categoryId || undefined,
      status: query.status === '' ? undefined : query.status
    })
    rows.value = data.list
    total.value = data.total
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

function reload() {
  query.pageNum = 1
  load()
}

function resetQuery() {
  query.keyword = ''
  query.categoryId = null
  query.status = null
  reload()
}

function openDialog(row) {
  Object.assign(form, {
    id: null,
    name: '',
    categoryId: null,
    price: 0,
    marketPrice: 0,
    stock: 0,
    mainImage: '',
    detail: '',
    status: 1
  })
  if (row) Object.assign(form, row)
  dialogVisible.value = true
}

async function save() {
  if (!form.name.trim()) return ElMessage.warning('请填写商品名称')
  if (!form.categoryId) return ElMessage.warning('请选择商品分类')
  saving.value = true
  try {
    const payload = { ...form }
    if (form.id) {
      await productApi.update(form.id, payload)
      ElMessage.success('商品已更新')
    } else {
      await productApi.save(payload)
      ElMessage.success('商品已创建')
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
    await productApi.changeStatus(row.id, value ? 1 : 0)
    row.status = value ? 1 : 0
    ElMessage.success(value ? '已上架' : '已下架')
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除商品「${row.name}」吗？`, '删除商品', { type: 'warning' })
    await productApi.remove(row.id)
    ElMessage.success('已删除')
    load()
  } catch (e) {
    if (e instanceof Error) ElMessage.error(e.message)
  }
}

async function uploadMain(option) {
  try {
    const res = await uploadApi.upload(option.file)
    form.mainImage = res.url
    ElMessage.success('图片上传成功')
  } catch (e) {
    ElMessage.error(e.message)
  }
}

onMounted(async () => {
  try {
    categoryOptions.value = await categoryApi.adminTree()
  } catch (e) {
    ElMessage.error(e.message)
  }
  load()
})
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
  flex-wrap: wrap;
}

.spacer {
  flex: 1;
}

.product-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.thumb {
  width: 52px;
  height: 52px;
  border-radius: 8px;
  object-fit: cover;
  background: #f2f3f5;
  flex-shrink: 0;
}

.product-text {
  min-width: 0;
}

.name {
  font-size: 13px;
  line-height: 1.5;
}

.stock-warn {
  color: #e6a23c;
  font-weight: 700;
}

.upload-img {
  width: 100px;
  height: 100px;
  border-radius: 8px;
  object-fit: cover;
  border: 1px solid #dcdfe6;
}

.upload-box {
  width: 100px;
  height: 100px;
  border: 1px dashed #c0c4cc;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  color: #909399;
  font-size: 12px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
