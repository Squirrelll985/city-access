<template>
  <div class="product-page">
    <div class="page-card">
      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="商品名称 / 品牌 / 条形码"
          style="width: 240px"
          clearable
          @keyup.enter="search"
        />
        <el-select v-model="query.categoryId" placeholder="全部分类" clearable style="width: 150px" @change="search">
          <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px" @change="search">
          <el-option label="上架中" :value="1" />
          <el-option label="已下架" :value="0" />
        </el-select>
        <el-checkbox v-model="warnOnly" @change="search">只看库存预警</el-checkbox>
        <el-button type="primary" :icon="Search" @click="search">查询</el-button>
        <el-button :icon="RefreshLeft" @click="reset">重置</el-button>
        <div class="spacer"></div>
        <el-button type="success" :icon="Plus" @click="openEdit()">新增商品</el-button>
      </div>

      <el-table :data="list" v-loading="loading" style="width: 100%">
        <el-table-column label="商品" min-width="260">
          <template #default="{ row }">
            <div class="goods-cell">
              <img :src="row.image" :alt="row.name" />
              <div>
                <div class="name">{{ row.name }}</div>
                <div class="sub">{{ row.brand }} · {{ row.spec }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="categoryName" label="分类" width="110" />
        <el-table-column label="零售价" width="100" align="right">
          <template #default="{ row }">¥{{ row.price }}</template>
        </el-table-column>
        <el-table-column label="库存" width="130">
          <template #default="{ row }">
            <span :class="{ danger: row.stock <= row.warnStock }">{{ row.stock }}</span>
            <span class="sub"> / 预警 {{ row.warnStock }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="sales" label="累计销量" width="100" align="right" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain" size="small">
              {{ row.status === 1 ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button text type="warning" size="small" @click="openStock(row)">库存</el-button>
            <el-button text :type="row.status === 1 ? 'danger' : 'success'" size="small" @click="toggle(row)">
              {{ row.status === 1 ? '下架' : '上架' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          background
          @current-change="load"
          @size-change="load"
        />
      </div>
    </div>

    <el-dialog v-model="editVisible" :title="form.id ? '编辑商品' : '新增商品'" width="620px" destroy-on-close>
      <el-form :model="form" label-width="86px">
        <el-form-item label="商品名称">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="分类">
              <el-select v-model="form.categoryId" style="width: 100%">
                <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="品牌">
              <el-input v-model="form.brand" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="规格">
              <el-input v-model="form.spec" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="单位">
              <el-input v-model="form.unit" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="零售价">
              <el-input-number v-model="form.price" :min="0" :precision="2" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="成本价">
              <el-input-number v-model="form.costPrice" :min="0" :precision="2" style="width: 100%" />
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
            <el-form-item label="预警值">
              <el-input-number v-model="form.warnStock" :min="0" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="条形码">
          <el-input v-model="form.barcode" />
        </el-form-item>
        <el-form-item label="图片地址">
          <el-input v-model="form.image" placeholder="/img/products/p01.png" />
        </el-form-item>
        <el-form-item label="商品描述">
          <el-input v-model="form.description" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">上架</el-radio>
            <el-radio :value="0">下架</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="stockVisible" title="库存调整" width="420px">
      <div class="stock-head">{{ stockRow?.name }}</div>
      <el-form label-width="86px">
        <el-form-item label="当前库存">
          <span>{{ stockRow?.stock }} {{ stockRow?.unit }}</span>
        </el-form-item>
        <el-form-item label="调整类型">
          <el-radio-group v-model="stockForm.type">
            <el-radio :value="1">入库</el-radio>
            <el-radio :value="2">出库</el-radio>
            <el-radio :value="3">盘点</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="数量">
          <el-input-number v-model="stockForm.quantity" :min="1" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="stockForm.remark" placeholder="如：供应商补货" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="stockVisible = false">取消</el-button>
        <el-button type="primary" @click="doAdjust">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, RefreshLeft, Plus } from '@element-plus/icons-vue'
import {
  getAdminProductPage,
  getCategoryList,
  saveProduct,
  setProductStatus,
  adjustStock
} from '../../api'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const categories = ref([])
const warnOnly = ref(false)
const editVisible = ref(false)
const stockVisible = ref(false)
const stockRow = ref(null)

const query = reactive({ pageNum: 1, pageSize: 10, keyword: '', categoryId: null, status: null })
const form = ref({})
const stockForm = reactive({ type: 1, quantity: 10, remark: '' })

async function load() {
  loading.value = true
  try {
    const res = await getAdminProductPage({ ...query, warnOnly: warnOnly.value ? 1 : 0 })
    list.value = res.data.records
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

function search() {
  query.pageNum = 1
  load()
}

function reset() {
  query.keyword = ''
  query.categoryId = null
  query.status = null
  warnOnly.value = false
  search()
}

function openEdit(row) {
  form.value = row
    ? { ...row }
    : { name: '', categoryId: null, brand: '', spec: '', unit: '件', price: 0, costPrice: 0, stock: 0, warnStock: 20, status: 1, image: '' }
  editVisible.value = true
}

async function save() {
  await saveProduct(form.value)
  ElMessage.success('保存成功')
  editVisible.value = false
  load()
}

async function toggle(row) {
  await ElMessageBox.confirm('确定将「' + row.name + '」' + (row.status === 1 ? '下架' : '上架') + '吗？', '提示')
  await setProductStatus(row.id, row.status === 1 ? 0 : 1)
  ElMessage.success('操作成功')
  load()
}

function openStock(row) {
  stockRow.value = row
  stockForm.type = 1
  stockForm.quantity = 10
  stockForm.remark = ''
  stockVisible.value = true
}

async function doAdjust() {
  await adjustStock(stockRow.value.id, stockForm.quantity, stockForm.type, stockForm.remark)
  ElMessage.success('库存已更新')
  stockVisible.value = false
  load()
}

onMounted(async () => {
  const res = await getCategoryList()
  categories.value = res.data || []
  load()
})
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 14px;
}

.spacer {
  flex: 1;
}

.goods-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.goods-cell img {
  width: 42px;
  height: 42px;
  border-radius: 8px;
  object-fit: cover;
  background: #f7f9fb;
}

.name {
  font-size: 13px;
  color: #1f2937;
}

.sub {
  font-size: 12px;
  color: #94a3b8;
}

.danger {
  color: #e5484d;
  font-weight: 600;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}

.stock-head {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 16px;
  color: #14532d;
}
</style>
