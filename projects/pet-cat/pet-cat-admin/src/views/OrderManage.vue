<template>
  <div class="order-manage">
    <div class="page-head">
      <h2>订单管理</h2>
      <p>查看商城订单明细与收货信息，及时完成发货处理</p>
    </div>

    <div class="panel">
      <el-tabs v-model="statusTab" class="tabs-bar" @tab-change="onTabChange">
        <el-tab-pane v-for="tab in tabs" :key="tab.name" :label="tab.label" :name="tab.name" />
      </el-tabs>

      <div class="toolbar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索订单号 / 收货人 / 电话"
          clearable
          style="width: 250px"
          :prefix-icon="Search"
          @keyup.enter="search"
          @clear="search"
        />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
        <div class="grow"></div>
        <span class="toolbar-hint">共 {{ total }} 笔订单</span>
      </div>

      <el-table v-loading="loading" :data="list" style="width: 100%">
        <el-table-column label="订单号" min-width="186">
          <template #default="{ row }">
            <div class="cell-title">{{ row.orderNo }}</div>
            <div class="cell-sub">编号 {{ row.id }}</div>
          </template>
        </el-table-column>
        <el-table-column label="用户" width="110">
          <template #default="{ row }">
            <span>{{ row.nickname || '平台用户' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="商品" min-width="212">
          <template #default="{ row }">
            <div class="goods">
              <div class="thumb-group">
                <img
                  v-for="(item, index) in (row.itemList || []).slice(0, 3)"
                  :key="index"
                  :src="item.productCover"
                  class="mini-thumb"
                  alt=""
                />
                <span v-if="(row.itemList || []).length > 3" class="more">
                  +{{ (row.itemList || []).length - 3 }}
                </span>
                <span v-if="!(row.itemList || []).length" class="no-goods">无商品</span>
              </div>
              <span class="goods-count">共 {{ totalQuantity(row) }} 件</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="实付金额" width="126">
          <template #default="{ row }">
            <div class="money">¥{{ money(row.payAmount) }}</div>
            <div class="cell-sub">运费 ¥{{ money(row.freight) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="104">
          <template #default="{ row }">
            <span class="dot-tag" :class="statusClass(row.status)">
              <i></i>{{ statusText(row.status) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="下单时间" width="160">
          <template #default="{ row }">
            <span class="time-text">{{ row.createTime || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="146" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">查看详情</el-button>
            <el-button v-if="row.status === 1" link type="primary" @click="ship(row)">发货</el-button>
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

    <!-- 订单详情 -->
    <el-dialog v-model="detailVisible" title="订单详情" width="660px" top="8vh">
      <div v-loading="detailLoading" class="order-detail">
        <template v-if="detail">
          <div class="detail-head">
            <div>
              <div class="detail-no">{{ detail.orderNo }}</div>
              <div class="detail-time">下单时间 {{ detail.createTime || '—' }}</div>
            </div>
            <span class="dot-tag" :class="statusClass(detail.status)">
              <i></i>{{ statusText(detail.status) }}
            </span>
          </div>

          <div class="detail-section">
            <h4>收货信息</h4>
            <div class="receiver">
              <span class="receiver-name">{{ detail.receiver || '—' }}</span>
              <span class="receiver-phone">{{ detail.phone || '—' }}</span>
            </div>
            <p class="receiver-address">{{ detail.address || '未填写收货地址' }}</p>
          </div>

          <div class="detail-section">
            <h4>商品清单</h4>
            <div class="item-list">
              <div v-for="(item, index) in detail.itemList || []" :key="index" class="item-row">
                <img v-if="item.productCover" :src="item.productCover" class="item-cover" alt="" />
                <div v-else class="item-cover item-cover-empty">无图</div>
                <div class="item-main">
                  <div class="cell-title">{{ item.productName }}</div>
                  <div class="cell-sub">单价 ¥{{ money(item.price) }} × {{ item.quantity }}</div>
                </div>
                <span class="item-subtotal">¥{{ money(Number(item.price || 0) * Number(item.quantity || 0)) }}</span>
              </div>
              <div v-if="!(detail.itemList || []).length" class="item-empty">该订单暂无商品明细</div>
            </div>
          </div>

          <div class="detail-section">
            <h4>金额明细</h4>
            <div class="amount-list">
              <div class="amount-row">
                <span>商品总额</span>
                <span>¥{{ money(detail.totalAmount) }}</span>
              </div>
              <div class="amount-row">
                <span>运费</span>
                <span>¥{{ money(detail.freight) }}</span>
              </div>
              <div class="amount-row total">
                <span>实付金额</span>
                <span class="money">¥{{ money(detail.payAmount) }}</span>
              </div>
            </div>
          </div>

          <div class="detail-section">
            <h4>订单进度</h4>
            <div class="progress-list">
              <div class="progress-row">
                <span>下单</span>
                <em>{{ detail.createTime || '—' }}</em>
              </div>
              <div class="progress-row">
                <span>付款</span>
                <em>{{ detail.payTime || '未付款' }}</em>
              </div>
              <div class="progress-row">
                <span>发货</span>
                <em>{{ detail.shipTime || '未发货' }}</em>
              </div>
              <div class="progress-row">
                <span>完成</span>
                <em>{{ detail.finishTime || '未完成' }}</em>
              </div>
            </div>
          </div>

          <div v-if="detail.remark" class="detail-section">
            <h4>买家备注</h4>
            <p class="remark">{{ detail.remark }}</p>
          </div>
        </template>
      </div>

      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button v-if="detail && detail.status === 1" type="primary" :loading="shipping" @click="ship(detail)">
          确认发货
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { getOrderDetail, getOrders, shipOrder } from '../api'

defineOptions({ name: 'OrderManage' })

const tabs = [
  { label: '全部订单', name: 'all' },
  { label: '待付款', name: '0' },
  { label: '待发货', name: '1' },
  { label: '待收货', name: '2' },
  { label: '已完成', name: '3' },
  { label: '已取消', name: '4' }
]

const statusTab = ref('all')
const list = ref([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ page: 1, size: 8, keyword: '' })

function money(value) {
  return Number(value || 0).toFixed(2)
}

function totalQuantity(row) {
  return (row.itemList || []).reduce((sum, item) => sum + Number(item.quantity || 0), 0)
}

function statusText(status) {
  if (status === 0) return '待付款'
  if (status === 1) return '待发货'
  if (status === 2) return '待收货'
  if (status === 3) return '已完成'
  if (status === 4) return '已取消'
  return '未知'
}

function statusClass(status) {
  if (status === 0) return 'warn'
  if (status === 1) return 'warn'
  if (status === 2) return 'info'
  if (status === 3) return 'ok'
  return ''
}

async function load() {
  loading.value = true
  try {
    const res = await getOrders({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined,
      status: statusTab.value === 'all' ? undefined : Number(statusTab.value)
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

function onTabChange() {
  query.page = 1
  load()
}

function search() {
  query.page = 1
  load()
}

function resetQuery() {
  query.keyword = ''
  query.page = 1
  load()
}

/* ---------------- 详情 ---------------- */
const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref(null)

async function openDetail(row) {
  detail.value = row
  detailVisible.value = true
  detailLoading.value = true
  try {
    const res = await getOrderDetail(row.id)
    if (res.data) detail.value = res.data
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  } finally {
    detailLoading.value = false
  }
}

/* ---------------- 发货 ---------------- */
const shipping = ref(false)

async function ship(order) {
  try {
    await ElMessageBox.confirm(
      `确认订单 ${order.orderNo} 已打包发货？发货后买家可在「我的订单」查看物流状态。`,
      '确认发货',
      { confirmButtonText: '确认发货', cancelButtonText: '取消', type: 'warning' }
    )
  } catch (e) {
    return
  }
  shipping.value = true
  try {
    await shipOrder(order.id)
    ElMessage.success('已标记为已发货')
    detailVisible.value = false
    load()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  } finally {
    shipping.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.tabs-bar {
  padding: 4px 20px 0;
}

.tabs-bar :deep(.el-tabs__header) {
  margin-bottom: 0;
}

.tabs-bar :deep(.el-tabs__content) {
  display: none;
}

.toolbar-hint {
  color: var(--ink-4);
  font-size: 12px;
}

.goods {
  display: flex;
  align-items: center;
  gap: 10px;
}

.thumb-group {
  display: flex;
  align-items: center;
  gap: 4px;
}

.mini-thumb {
  width: 36px;
  height: 36px;
  border-radius: 8px;
  object-fit: cover;
  background: #f4efe7;
}

.more {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 8px;
  background: #faf7f2;
  color: var(--ink-3);
  font-family: "Times New Roman", Georgia, serif;
  font-size: 11.5px;
}

.no-goods {
  color: var(--ink-4);
  font-size: 12px;
}

.goods-count {
  color: var(--ink-3);
  font-size: 11.5px;
  white-space: nowrap;
}

.money {
  color: var(--ink);
  font-family: "Times New Roman", Georgia, serif;
  font-size: 15px;
  font-weight: 700;
}

.time-text {
  color: var(--ink-3);
  font-size: 12.5px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  padding: 14px 20px;
  border-top: 1px solid var(--line);
}

/* ---------------- 详情 ---------------- */
.order-detail {
  min-height: 180px;
}

.detail-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding-bottom: 16px;
  border-bottom: 1px dashed var(--line);
}

.detail-no {
  color: var(--ink);
  font-family: "Times New Roman", Georgia, serif;
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0.4px;
}

.detail-time {
  margin-top: 6px;
  color: var(--ink-4);
  font-size: 11.5px;
}

.detail-section {
  margin-top: 20px;
}

.detail-section h4 {
  margin: 0 0 11px;
  padding-left: 9px;
  border-left: 3px solid var(--orange);
  color: var(--ink);
  font-size: 13.5px;
  font-weight: 700;
  line-height: 1.2;
}

.receiver {
  display: flex;
  align-items: baseline;
  gap: 12px;
}

.receiver-name {
  color: var(--ink);
  font-size: 13.5px;
  font-weight: 600;
}

.receiver-phone {
  color: var(--ink-3);
  font-family: "Times New Roman", Georgia, serif;
  font-size: 13px;
}

.receiver-address {
  margin: 7px 0 0;
  color: var(--ink-2);
  font-size: 12.5px;
  line-height: 1.7;
}

.item-list {
  border: 1px solid var(--line);
  border-radius: 10px;
  overflow: hidden;
}

.item-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 11px 13px;
  border-bottom: 1px solid var(--line);
}

.item-row:last-child {
  border-bottom: none;
}

.item-cover {
  width: 40px;
  height: 40px;
  flex: 0 0 40px;
  border-radius: 8px;
  object-fit: cover;
  background: #f4efe7;
}

.item-cover-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--ink-4);
  font-size: 10.5px;
}

.item-main {
  flex: 1;
  min-width: 0;
}

.item-subtotal {
  color: var(--ink);
  font-family: "Times New Roman", Georgia, serif;
  font-size: 14px;
  font-weight: 700;
}

.item-empty {
  padding: 16px;
  color: var(--ink-4);
  font-size: 12px;
  text-align: center;
}

.amount-list {
  padding: 4px 14px;
  border-radius: 10px;
  background: #fbf8f2;
}

.amount-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 0;
  color: var(--ink-3);
  font-size: 12.5px;
}

.amount-row.total {
  border-top: 1px dashed var(--line);
  color: var(--ink);
  font-weight: 600;
}

.amount-row.total .money {
  color: var(--orange-d);
  font-size: 17px;
}

.progress-list {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px 20px;
}

.progress-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 8px 11px;
  border-radius: 8px;
  background: #fbf8f2;
  font-size: 12px;
}

.progress-row span {
  color: var(--ink-3);
}

.progress-row em {
  font-style: normal;
  color: var(--ink-2);
  font-family: "Times New Roman", Georgia, serif;
  font-size: 12px;
}

.remark {
  margin: 0;
  padding: 12px 14px;
  border-radius: 10px;
  background: #fbf7f0;
  color: var(--ink-2);
  font-size: 12.5px;
  line-height: 1.75;
  white-space: pre-wrap;
}
</style>
