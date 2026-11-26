<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <div class="page-title">耗材管理</div>
        <div class="page-desc">维护耗材库存与预警线，支持入库 / 出库登记，低库存耗材会红色标记</div>
      </div>
      <div class="header-extra">
        <span v-if="lowStockCount" class="low-chip">
          <el-icon><WarningFilled /></el-icon>低库存 {{ lowStockCount }} 项
        </span>
        <el-button type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon>新增耗材
        </el-button>
      </div>
    </div>

    <PageCard>
      <div class="filter-bar">
        <el-input
          v-model="keyword"
          placeholder="搜索耗材名称 / 规格"
          clearable
          :prefix-icon="Search"
          style="width: 260px"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-button type="primary" @click="handleSearch">
          <el-icon><Search /></el-icon>查询
        </el-button>
        <el-button @click="handleReset">
          <el-icon><RefreshLeft /></el-icon>重置
        </el-button>
      </div>
    </PageCard>

    <PageCard :padding="false">
      <el-table v-loading="loading" :data="records" :fit="true" style="width: 100%">
        <el-table-column label="耗材名称" min-width="170">
          <template #default="{ row }">
            <div class="consumable-cell">
              <span class="consumable-icon" :class="{ low: isLowStock(row) }">
                <el-icon><Box /></el-icon>
              </span>
              <div class="consumable-name">
                <b>{{ row.name }}</b>
                <small>{{ row.remark || '暂无备注' }}</small>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="spec" label="规格" min-width="110" show-overflow-tooltip>
          <template #default="{ row }">{{ row.spec || '-' }}</template>
        </el-table-column>

        <el-table-column prop="unit" label="单位" width="70" align="center">
          <template #default="{ row }">{{ row.unit || '-' }}</template>
        </el-table-column>

        <el-table-column label="库存" width="140" align="center">
          <template #default="{ row }">
            <div class="stock-cell" :class="{ 'is-low': isLowStock(row) }">
              <span class="stock-num">{{ row.stock ?? 0 }}</span>
              <span class="stock-unit">{{ row.unit || '' }}</span>
              <el-tag v-if="isLowStock(row)" type="danger" size="small" effect="light">低库存</el-tag>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="预警线" width="90" align="center">
          <template #default="{ row }">{{ row.warnStock ?? '-' }}</template>
        </el-table-column>

        <el-table-column label="更新时间" width="105">
          <template #default="{ row }">{{ formatMonthDay(row.updateTime || row.createTime) }}</template>
        </el-table-column>

        <el-table-column label="操作" width="200" align="center" fixed="right">
          <template #default="{ row }">
            <div class="row-actions">
              <el-button type="success" link size="small" @click="openStock(row, 'IN')">入库</el-button>
              <el-button type="warning" link size="small" @click="openStock(row, 'OUT')">出库</el-button>
              <el-button type="primary" link size="small" @click="openEdit(row)">编辑</el-button>
              <el-button type="danger" link size="small" @click="handleDelete(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>

        <template #empty>
          <EmptyState description="暂无耗材，点击右上角新增耗材" />
        </template>
      </el-table>

      <div class="pagination-inner">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          :layout="isMobile ? 'prev, pager, next' : 'total, sizes, prev, pager, next, jumper'"
          background
          @current-change="loadData"
          @size-change="handleSizeChange"
        />
      </div>
    </PageCard>

    <!-- 新增 / 编辑 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑耗材' : '新增耗材'"
      width="560px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="92px">
        <div class="form-grid">
          <el-form-item label="耗材名称" prop="name">
            <el-input v-model="form.name" placeholder="如 移液枪头" maxlength="50" />
          </el-form-item>
          <el-form-item label="规格" prop="spec">
            <el-input v-model="form.spec" placeholder="如 1000μL" maxlength="50" />
          </el-form-item>
          <el-form-item label="单位" prop="unit">
            <el-input v-model="form.unit" placeholder="如 盒 / 个 / 瓶" maxlength="10" />
          </el-form-item>
          <el-form-item label="当前库存" prop="stock">
            <el-input-number v-model="form.stock" :min="0" :max="99999" style="width: 100%" />
          </el-form-item>
          <el-form-item label="预警线" prop="warnStock">
            <el-input-number v-model="form.warnStock" :min="0" :max="99999" style="width: 100%" />
            <div class="field-tip">库存低于等于预警线时标记为低库存</div>
          </el-form-item>
        </div>
        <el-form-item label="备注">
          <el-input
            v-model="form.remark"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="耗材存放位置、注意事项等"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">
          {{ isEdit ? '保存修改' : '确认新增' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 出入库 -->
    <el-dialog
      v-model="stockVisible"
      :title="stockForm.type === 'IN' ? '耗材入库' : '耗材出库'"
      width="460px"
      :close-on-click-modal="false"
    >
      <div v-if="currentRow" class="stock-summary">
        <div class="stock-info">
          <div class="stock-name">{{ currentRow.name }}</div>
          <div class="stock-meta">
            {{ currentRow.spec || '暂无规格' }} · 当前库存
            <b :class="{ 'text-danger': isLowStock(currentRow) }">{{ currentRow.stock ?? 0 }}</b>
            {{ currentRow.unit || '' }}
          </div>
        </div>
        <el-tag :type="stockForm.type === 'IN' ? 'success' : 'warning'" effect="light">
          {{ stockForm.type === 'IN' ? '入库' : '出库' }}
        </el-tag>
      </div>

      <el-form ref="stockFormRef" :model="stockForm" :rules="stockRules" label-width="82px">
        <el-form-item label="操作类型">
          <el-radio-group v-model="stockForm.type">
            <el-radio-button value="IN">入库</el-radio-button>
            <el-radio-button value="OUT">出库</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="数量" prop="quantity">
          <el-input-number v-model="stockForm.quantity" :min="1" :max="9999" style="width: 100%" />
          <div v-if="stockForm.type === 'OUT'" class="field-tip">
            出库数量不能超过当前库存 {{ currentRow?.stock ?? 0 }}
          </div>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input
            v-model="stockForm.remark"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="请填写出入库原因、经办人等信息"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="stockVisible = false">取消</el-button>
        <el-button
          :type="stockForm.type === 'IN' ? 'success' : 'warning'"
          :loading="stockSubmitting"
          @click="submitStock"
        >
          确认{{ stockForm.type === 'IN' ? '入库' : '出库' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageCard from '@/components/PageCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import {
  getConsumables,
  createConsumable,
  updateConsumable,
  deleteConsumable,
  stockConsumable
} from '@/api/consumable'
import { formatMonthDay } from '@/utils/format'
import { isMobile as isMobileRef } from '@/utils/device'
import { Search } from '@element-plus/icons-vue'

const isMobile = computed(() => isMobileRef.value)

const keyword = ref('')
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)

const dialogVisible = ref(false)
const submitting = ref(false)
const isEdit = ref(false)
const editingId = ref(null)
const formRef = ref(null)

const stockVisible = ref(false)
const stockSubmitting = ref(false)
const currentRow = ref(null)
const stockFormRef = ref(null)

const form = reactive({
  name: '',
  spec: '',
  unit: '',
  stock: 0,
  warnStock: 5,
  remark: ''
})

const rules = {
  name: [{ required: true, message: '请输入耗材名称', trigger: 'blur' }],
  unit: [{ required: true, message: '请输入单位', trigger: 'blur' }],
  stock: [{ required: true, message: '请输入库存数量', trigger: 'change' }],
  warnStock: [{ required: true, message: '请输入预警线', trigger: 'change' }]
}

const stockForm = reactive({
  type: 'IN',
  quantity: 1,
  remark: ''
})

const stockRules = {
  quantity: [
    { required: true, message: '请输入数量', trigger: 'change' },
    {
      validator: (rule, value, callback) => {
        if (stockForm.type === 'OUT' && Number(value) > Number(currentRow.value?.stock ?? 0)) {
          callback(new Error('出库数量不能超过当前库存'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ],
  remark: [{ required: true, message: '请填写备注', trigger: 'blur' }]
}

const lowStockCount = computed(
  () => records.value.filter((item) => isLowStock(item)).length
)

function isLowStock(row) {
  if (!row) return false
  return Number(row.stock ?? 0) <= Number(row.warnStock ?? 0)
}

async function loadData() {
  loading.value = true
  try {
    const data = await getConsumables({
      page: page.value,
      size: size.value,
      keyword: keyword.value || undefined
    })
    records.value = data?.records || []
    total.value = data?.total || 0
  } catch (e) {
    records.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.value = 1
  loadData()
}

function handleReset() {
  keyword.value = ''
  page.value = 1
  loadData()
}

function handleSizeChange() {
  page.value = 1
  loadData()
}

function resetForm() {
  form.name = ''
  form.spec = ''
  form.unit = ''
  form.stock = 0
  form.warnStock = 5
  form.remark = ''
}

function openCreate() {
  isEdit.value = false
  editingId.value = null
  resetForm()
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

function openEdit(row) {
  isEdit.value = true
  editingId.value = row.id
  form.name = row.name || ''
  form.spec = row.spec || ''
  form.unit = row.unit || ''
  form.stock = row.stock ?? 0
  form.warnStock = row.warnStock ?? 5
  form.remark = row.remark || ''
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

async function submitForm() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  submitting.value = true
  try {
    const payload = {
      name: form.name.trim(),
      spec: form.spec.trim(),
      unit: form.unit.trim(),
      stock: form.stock,
      warnStock: form.warnStock,
      remark: form.remark.trim()
    }
    if (isEdit.value) {
      await updateConsumable(editingId.value, payload)
      ElMessage.success('耗材信息已更新')
    } else {
      await createConsumable(payload)
      ElMessage.success('耗材新增成功')
    }
    dialogVisible.value = false
    loadData()
  } catch (e) {
    // 统一错误提示
  } finally {
    submitting.value = false
  }
}

function openStock(row, type) {
  if (type === 'OUT' && Number(row.stock ?? 0) <= 0) {
    ElMessage.warning('该耗材库存为 0，无法出库')
    return
  }
  currentRow.value = row
  stockForm.type = type
  stockForm.quantity = 1
  stockForm.remark = ''
  stockVisible.value = true
  stockFormRef.value?.clearValidate()
}

async function submitStock() {
  if (!stockFormRef.value) return
  try {
    await stockFormRef.value.validate()
  } catch (e) {
    return
  }
  stockSubmitting.value = true
  try {
    await stockConsumable(currentRow.value.id, {
      type: stockForm.type,
      quantity: stockForm.quantity,
      remark: stockForm.remark.trim()
    })
    ElMessage.success(stockForm.type === 'IN' ? '入库成功' : '出库成功')
    stockVisible.value = false
    loadData()
  } catch (e) {
    // 统一错误提示
  } finally {
    stockSubmitting.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定要删除耗材「${row.name}」吗？删除后不可恢复。`,
      '删除耗材',
      { confirmButtonText: '确定删除', cancelButtonText: '取消', type: 'warning' }
    )
  } catch (e) {
    return
  }
  try {
    await deleteConsumable(row.id)
    ElMessage.success('耗材已删除')
    if (records.value.length === 1 && page.value > 1) page.value -= 1
    loadData()
  } catch (e) {
    // 统一错误提示
  }
}

onMounted(loadData)
</script>

<style scoped>
.header-extra {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.low-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  color: #f56c6c;
  background: #fff1f1;
  border: 1px solid #ffd7d7;
  border-radius: 20px;
  padding: 6px 12px;
}

.consumable-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.consumable-icon {
  width: 34px;
  height: 34px;
  border-radius: 8px;
  background: #eef4ff;
  color: #6f96e0;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.consumable-icon.low {
  background: #fff1f1;
  color: #f56c6c;
}

.consumable-name b {
  display: block;
  font-size: 13px;
  color: #22314a;
}

.consumable-name small {
  display: block;
  font-size: 11px;
  color: var(--text-muted);
  margin-top: 2px;
  max-width: 260px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.stock-cell {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  color: #2c3e57;
}

.stock-cell.is-low .stock-num {
  color: #f56c6c;
  font-weight: 700;
}

.stock-num {
  font-weight: 600;
}

.stock-unit {
  font-size: 11px;
  color: var(--text-muted);
}

.stock-cell .el-tag {
  margin-left: 4px;
}

.row-actions {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 1px;
  flex-wrap: wrap;
}

.pagination-inner {
  display: flex;
  justify-content: flex-end;
  padding: 16px 20px 20px;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  column-gap: 16px;
}

.form-grid .el-form-item {
  margin-bottom: 18px;
}

.field-tip {
  font-size: 11px;
  color: var(--text-muted);
  line-height: 1.6;
  margin-top: 2px;
}

.stock-summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px;
  background: #f8fafd;
  border: 1px solid var(--border-light);
  border-radius: 8px;
  margin-bottom: 18px;
}

.stock-name {
  font-size: 14px;
  font-weight: 600;
  color: #1d2b42;
}

.stock-meta {
  margin-top: 4px;
  font-size: 12px;
  color: var(--text-muted);
}

@media (max-width: 768px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
  .pagination-inner {
    justify-content: center;
    padding: 14px 12px 16px;
  }
}
</style>
