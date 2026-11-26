<template>
  <div class="admin-card">
    <div class="toolbar">
      <el-input v-model="query.orderNo" placeholder="订单号 / 收货人" clearable style="width: 220px"
                @keyup.enter="reload" @clear="reload" />
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
        <el-option v-for="(item, key) in ORDER_STATUS" :key="key" :label="item.text" :value="Number(key)" />
      </el-select>
      <el-button type="primary" @click="reload">查询</el-button>
      <el-button @click="resetQuery">重置</el-button>
    </div>

    <el-table v-loading="loading" :data="rows">
      <el-table-column type="expand">
        <template #default="{ row }">
          <div class="expand">
            <div v-for="item in row.items" :key="item.id" class="expand-item">
              <img :src="item.productImage" class="thumb" alt="" />
              <span class="item-name">{{ item.productName }}</span>
              <span class="text-muted">¥{{ money(item.price) }} × {{ item.quantity }}</span>
              <span>¥{{ money(item.price * item.quantity) }}</span>
            </div>
            <div v-if="row.remark" class="text-muted remark">备注：{{ row.remark }}</div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="orderNo" label="订单号" width="200" />
      <el-table-column label="用户" width="120">
        <template #default="{ row }">{{ row.username || '-' }}</template>
      </el-table-column>
      <el-table-column label="实付金额" width="120">
        <template #default="{ row }"><span class="price">¥{{ money(row.payAmount) }}</span></template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusOf(row.status).type" size="small">{{ statusOf(row.status).text }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="收货人" width="110">
        <template #default="{ row }">{{ row.receiver }}</template>
      </el-table-column>
      <el-table-column prop="createTime" label="下单时间" width="170" />
      <el-table-column label="操作" width="210" align="center">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          <el-button v-if="row.status === 1" link type="success" @click="openShip(row)">发货</el-button>
          <el-button v-if="row.status === 0 || row.status === 1" link type="danger" @click="cancel(row)">取消</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination v-model:current-page="query.pageNum" background layout="prev, pager, next, total"
                     :page-size="query.pageSize" :total="total" @current-change="load" />
    </div>

    <el-dialog v-model="shipVisible" title="订单发货" width="420px">
      <el-form label-width="90px">
        <el-form-item label="订单号">{{ shipOrder?.orderNo }}</el-form-item>
        <el-form-item label="物流单号">
          <el-input v-model="trackingNo" placeholder="请输入模拟物流单号，如 SF1234567890" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="shipVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="ship">确认发货</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="订单详情" size="540px">
      <template v-if="detail">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="订单号">{{ detail.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="用户">{{ detail.username }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="statusOf(detail.status).type">{{ statusOf(detail.status).text }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="收货信息">{{ detail.receiver }} {{ detail.phone }}</el-descriptions-item>
          <el-descriptions-item label="收货地址">{{ detail.address }}</el-descriptions-item>
          <el-descriptions-item v-if="detail.trackingNo" label="物流单号">{{ detail.trackingNo }}</el-descriptions-item>
          <el-descriptions-item label="下单时间">{{ detail.createTime }}</el-descriptions-item>
          <el-descriptions-item label="支付时间">{{ detail.payTime || '-' }}</el-descriptions-item>
          <el-descriptions-item label="发货时间">{{ detail.shipTime || '-' }}</el-descriptions-item>
          <el-descriptions-item label="订单金额">¥{{ money(detail.totalAmount) }}（优惠 ¥{{ money(detail.discountAmount) }}）</el-descriptions-item>
          <el-descriptions-item label="实付金额">
            <span class="price">¥{{ money(detail.payAmount) }}</span>
          </el-descriptions-item>
        </el-descriptions>

        <div class="drawer-items">
          <div v-for="item in detail.items" :key="item.id" class="expand-item">
            <img :src="item.productImage" class="thumb" alt="" />
            <span class="item-name">{{ item.productName }}</span>
            <span class="text-muted">¥{{ money(item.price) }} × {{ item.quantity }}</span>
          </div>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi } from '../../api'
import { money, ORDER_STATUS } from '../../utils/constants'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const query = reactive({ pageNum: 1, pageSize: 10, orderNo: '', status: null })
const shipVisible = ref(false)
const shipOrder = ref(null)
const trackingNo = ref('')
const detailVisible = ref(false)
const detail = ref(null)

const statusOf = (status) => ORDER_STATUS[status] || { text: '未知', type: 'info' }

async function load() {
  loading.value = true
  try {
    const data = await orderApi.adminPage({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      orderNo: query.orderNo || undefined,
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
  query.orderNo = ''
  query.status = null
  reload()
}

function openShip(order) {
  shipOrder.value = order
  trackingNo.value = ''
  shipVisible.value = true
}

async function ship() {
  if (!trackingNo.value.trim()) return ElMessage.warning('请输入物流单号')
  saving.value = true
  try {
    await orderApi.ship(shipOrder.value.id, trackingNo.value.trim())
    ElMessage.success('发货成功')
    shipVisible.value = false
    load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

async function cancel(order) {
  try {
    await ElMessageBox.confirm('取消后将回滚库存，确定要取消吗？', '取消订单', { type: 'warning' })
    await orderApi.adminCancel(order.id)
    ElMessage.success('订单已取消')
    load()
  } catch (e) {
    if (e instanceof Error) ElMessage.error(e.message)
  }
}

async function openDetail(order) {
  try {
    detail.value = await orderApi.adminDetail(order.id)
    detailVisible.value = true
  } catch (e) {
    ElMessage.error(e.message)
  }
}

onMounted(load)
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}

.expand {
  padding: 6px 16px 10px;
}

.expand-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 0;
  border-bottom: 1px dashed #f0f0f0;
}

.item-name {
  flex: 1;
  font-size: 13px;
}

.thumb {
  width: 44px;
  height: 44px;
  border-radius: 6px;
  object-fit: cover;
  background: #f2f3f5;
}

.remark {
  padding-top: 8px;
  font-size: 12px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}

.drawer-items {
  margin-top: 16px;
}
</style>
