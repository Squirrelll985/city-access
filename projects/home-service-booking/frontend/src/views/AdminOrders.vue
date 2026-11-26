<script setup>
import { computed, onMounted, ref } from 'vue'
import { adminListOrders, adminUpdateOrderStatus } from '../api'

const orders = ref([])
const status = ref('')
const keyword = ref('')
const loading = ref(false)
const error = ref('')
const notice = ref('')

const statusMap = {
  CREATED: '待确认',
  CONFIRMED: '已确认',
  IN_SERVICE: '服务中',
  COMPLETED: '已完成',
  CANCELLED: '已取消',
}

const nextAction = {
  CREATED: { label: '确认订单', status: 'CONFIRMED' },
  CONFIRMED: { label: '开始服务', status: 'IN_SERVICE' },
  IN_SERVICE: { label: '完成订单', status: 'COMPLETED' },
}

const summary = computed(() => ({
  total: orders.value.length,
  pending: orders.value.filter((item) => item.status === 'CREATED').length,
  serving: orders.value.filter((item) => item.status === 'IN_SERVICE').length,
  completed: orders.value.filter((item) => item.status === 'COMPLETED').length,
}))

onMounted(load)

async function load() {
  loading.value = true
  error.value = ''
  try {
    orders.value = await adminListOrders({
      status: status.value || undefined,
      keyword: keyword.value.trim() || undefined,
    })
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

function statusText(value) {
  return statusMap[value] || value
}

function statusClass(value) {
  return 'status-' + String(value || 'unknown').toLowerCase()
}

function formatDateTime(value) {
  return value ? value.replace('T', ' ').slice(0, 16) : '—'
}

function timeRange(order) {
  const start = order.startTime ? order.startTime.slice(0, 5) : ''
  const end = order.endTime ? order.endTime.slice(0, 5) : ''
  if (!start) return '—'
  return end ? `${start} - ${end}` : start
}

async function advance(order) {
  const action = nextAction[order.status]
  if (!action) return
  if (!window.confirm(`确认将订单 ${order.orderNo} 变更为「${statusText(action.status)}」吗？`)) return
  try {
    await adminUpdateOrderStatus(order.id, action.status)
    flash('订单状态已更新')
    await load()
  } catch (e) {
    error.value = e.message
  }
}

async function cancel(order) {
  if (!window.confirm(`确认取消订单 ${order.orderNo} 吗？`)) return
  try {
    await adminUpdateOrderStatus(order.id, 'CANCELLED')
    flash('订单已取消')
    await load()
  } catch (e) {
    error.value = e.message
  }
}

function flash(message) {
  notice.value = message
  window.setTimeout(() => {
    if (notice.value === message) notice.value = ''
  }, 3000)
}
</script>

<template>
  <section class="page">
    <div class="page-head">
      <div>
        <p class="eyebrow">ADMIN · ORDERS</p>
        <h2>订单管理</h2>
        <p class="sub">查看全部预约订单，并把订单从待确认推进到已完成。</p>
      </div>
      <button type="button" class="btn btn-ghost" @click="load">刷新</button>
    </div>

    <div class="stats">
      <div class="stat"><span>订单总数</span><strong>{{ summary.total }}</strong></div>
      <div class="stat"><span>待确认</span><strong>{{ summary.pending }}</strong></div>
      <div class="stat"><span>服务中</span><strong>{{ summary.serving }}</strong></div>
      <div class="stat"><span>已完成</span><strong>{{ summary.completed }}</strong></div>
    </div>

    <div class="toolbar">
      <input
        v-model="keyword"
        class="search"
        placeholder="搜索订单号、地址或联系人"
        @keyup.enter="load"
      />
      <select v-model="status" @change="load">
        <option value="">全部状态</option>
        <option value="CREATED">待确认</option>
        <option value="CONFIRMED">已确认</option>
        <option value="IN_SERVICE">服务中</option>
        <option value="COMPLETED">已完成</option>
        <option value="CANCELLED">已取消</option>
      </select>
      <button type="button" class="btn btn-ghost" @click="load">查询</button>
    </div>

    <p v-if="error" class="alert alert-error">{{ error }}</p>
    <p v-if="notice" class="alert alert-success">{{ notice }}</p>

    <div v-if="loading" class="loading">正在加载订单…</div>

    <div v-else-if="!orders.length" class="empty">
      <p>没有符合条件的订单。</p>
    </div>

    <div v-else class="table-wrap">
      <table class="table">
        <thead>
          <tr>
            <th>订单号</th>
            <th>服务项目</th>
            <th>服务人员</th>
            <th>服务时间</th>
            <th>地址 / 联系人</th>
            <th>金额</th>
            <th>状态</th>
            <th class="actions-col">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="order in orders" :key="order.id">
            <td>
              <b>{{ order.orderNo }}</b>
              <small class="muted">{{ formatDateTime(order.createdAt) }}</small>
            </td>
            <td>{{ order.serviceName || '—' }}</td>
            <td>{{ order.providerName || '待分配' }}</td>
            <td>
              {{ order.serviceDate }}
              <small class="muted">{{ timeRange(order) }}</small>
            </td>
            <td>
              {{ order.address }}
              <small class="muted">{{ order.contactName }} · {{ order.contactPhone }}</small>
            </td>
            <td>¥{{ order.amount }}</td>
            <td>
              <span class="badge" :class="statusClass(order.status)">{{ statusText(order.status) }}</span>
            </td>
            <td>
              <div class="row-actions">
                <button
                  v-if="nextAction[order.status]"
                  type="button"
                  class="btn btn-primary btn-sm"
                  @click="advance(order)"
                >
                  {{ nextAction[order.status].label }}
                </button>
                <button
                  v-if="order.status === 'CREATED' || order.status === 'CONFIRMED'"
                  type="button"
                  class="btn btn-ghost btn-sm danger"
                  @click="cancel(order)"
                >
                  取消
                </button>
                <span v-if="!nextAction[order.status] && order.status !== 'CANCELLED'" class="muted">—</span>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>
</template>
