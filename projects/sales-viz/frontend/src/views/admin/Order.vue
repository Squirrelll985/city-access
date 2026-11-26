<template>
  <div class="page-card">
    <div class="toolbar">
      <el-input
        v-model="query.keyword"
        placeholder="订单号"
        style="width: 220px"
        clearable
        @keyup.enter="search"
      />
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
        <el-option label="待付款" :value="0" />
        <el-option label="待发货" :value="1" />
        <el-option label="待收货" :value="2" />
        <el-option label="已完成" :value="3" />
        <el-option label="已取消" :value="4" />
      </el-select>
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        value-format="YYYY-MM-DD"
        range-separator="至"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        style="width: 260px"
      />
      <el-button type="primary" :icon="Search" @click="search">查询</el-button>
      <el-button :icon="RefreshLeft" @click="reset">重置</el-button>
    </div>

    <el-table :data="list" v-loading="loading" style="width: 100%">
      <el-table-column prop="orderNo" label="订单号" width="200" />
      <el-table-column prop="username" label="会员" width="110" />
      <el-table-column label="商品" min-width="220">
        <template #default="{ row }">
          <div class="items">
            <span v-for="it in row.items.slice(0, 2)" :key="it.id" class="item-tag">
              {{ it.productName }} × {{ it.quantity }}
            </span>
            <span v-if="row.items.length > 2" class="text-muted">等 {{ row.items.length }} 种</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="实付金额" width="120" align="right">
        <template #default="{ row }">
          <span class="price">{{ row.payAmount }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="tagType(row.status)" effect="plain" size="small">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="下单时间" width="170" />
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button text type="primary" size="small" @click="detail(row)">详情</el-button>
          <el-button v-if="row.status === 1" text type="success" size="small" @click="deliver(row)">发货</el-button>
          <el-button v-if="row.status === 0 || row.status === 1" text type="danger" size="small" @click="cancel(row)">
            取消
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

    <el-drawer v-model="drawer" title="订单详情" size="520px">
      <template v-if="current">
        <div class="drawer-head">
          <div class="no">{{ current.orderNo }}</div>
          <el-tag :type="tagType(current.status)" effect="light">{{ statusText(current.status) }}</el-tag>
        </div>
        <el-descriptions :column="1" border size="small" style="margin-bottom: 16px">
          <el-descriptions-item label="会员账号">{{ current.username }}</el-descriptions-item>
          <el-descriptions-item label="收货人">{{ current.receiverName }} / {{ current.receiverPhone }}</el-descriptions-item>
          <el-descriptions-item label="收货地址">{{ current.receiverAddress }}</el-descriptions-item>
          <el-descriptions-item label="下单时间">{{ current.createTime }}</el-descriptions-item>
          <el-descriptions-item label="支付时间">{{ current.payTime || '-' }}</el-descriptions-item>
          <el-descriptions-item label="发货时间">{{ current.deliveryTime || '-' }}</el-descriptions-item>
          <el-descriptions-item label="订单备注">{{ current.remark || '无' }}</el-descriptions-item>
        </el-descriptions>

        <el-table :data="current.items" size="small" style="width: 100%">
          <el-table-column prop="productName" label="商品" />
          <el-table-column label="单价" width="90">
            <template #default="{ row }">¥{{ row.price }}</template>
          </el-table-column>
          <el-table-column prop="quantity" label="数量" width="70" />
          <el-table-column label="小计" width="90">
            <template #default="{ row }">¥{{ row.subtotal }}</template>
          </el-table-column>
        </el-table>

        <div class="drawer-total">
          <div><span>商品总额</span>¥{{ current.totalAmount }}</div>
          <div><span>优惠金额</span>{{ Number(current.discountAmount) > 0 ? '-¥' + current.discountAmount : '¥0.00' }}</div>
          <div><span>运费</span>¥{{ current.freight || '0.00' }}</div>
          <div class="final"><span>实付金额</span><b>¥{{ current.payAmount }}</b></div>
        </div>      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, RefreshLeft } from '@element-plus/icons-vue'
import { getAdminOrderPage, getAdminOrderDetail, deliverOrder, adminCancelOrder } from '../../api'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const drawer = ref(false)
const current = ref(null)
const dateRange = ref([])

const query = reactive({ pageNum: 1, pageSize: 10, keyword: '', status: null, startDate: '', endDate: '' })

const STATUS = ['待付款', '待发货', '待收货', '已完成', '已取消']
const TAGS = ['danger', 'warning', 'primary', 'success', 'info']

function statusText(s) {
  return STATUS[s]
}

function tagType(s) {
  return TAGS[s]
}

async function load() {
  loading.value = true
  try {
    if (dateRange.value && dateRange.value.length === 2) {
      query.startDate = dateRange.value[0]
      query.endDate = dateRange.value[1]
    } else {
      query.startDate = ''
      query.endDate = ''
    }
    const res = await getAdminOrderPage(query)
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
  query.status = null
  dateRange.value = []
  search()
}

async function detail(row) {
  const res = await getAdminOrderDetail(row.id)
  current.value = res.data
  drawer.value = true
}

async function deliver(row) {
  await ElMessageBox.confirm('确认对订单 ' + row.orderNo + ' 执行发货吗？', '发货确认')
  await deliverOrder(row.id)
  ElMessage.success('已发货')
  load()
}

async function cancel(row) {
  const { value } = await ElMessageBox.prompt('请输入取消原因', '取消订单', {
    inputValue: '库存异常，无法履约'
  })
  await adminCancelOrder(row.id, value)
  ElMessage.success('订单已取消')
  load()
}

onMounted(load)
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 14px;
}

.items {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.item-tag {
  font-size: 12px;
  color: #475569;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}

.drawer-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.drawer-head .no {
  font-size: 16px;
  font-weight: 600;
  color: #1f2937;
}

.drawer-total {
  margin-top: 16px;
  width: 260px;
  margin-left: auto;
  font-size: 13px;
  color: #64748b;
}

.drawer-total div {
  display: flex;
  justify-content: space-between;
  padding: 6px 0;
}

.drawer-total .final {
  border-top: 1px dashed #e6ecf2;
  padding-top: 10px;
  color: #334155;
}

.drawer-total .final b {
  color: #e5484d;
  font-size: 18px;
}
</style>
