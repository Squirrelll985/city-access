<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { cancelOrder, createReview, getOrder, getOrders, getReview } from '../api'

const orders = ref([])
const loading = ref(false)
const error = ref('')
const notice = ref('')
const filter = ref('')
const detail = ref(null)
const detailReview = ref(null)
const reviewTarget = ref(null)
const submittingReview = ref(false)
const reviewError = ref('')

const tabs = [
  { key: '', label: '全部' },
  { key: 'CREATED', label: '待确认' },
  { key: 'CONFIRMED', label: '已确认' },
  { key: 'IN_SERVICE', label: '服务中' },
  { key: 'COMPLETED', label: '已完成' },
  { key: 'CANCELLED', label: '已取消' },
]

const flow = [
  { key: 'CREATED', label: '已提交' },
  { key: 'CONFIRMED', label: '已确认' },
  { key: 'IN_SERVICE', label: '服务中' },
  { key: 'COMPLETED', label: '已完成' },
]

const statusMap = {
  CREATED: { text: '待确认', step: 0 },
  CONFIRMED: { text: '已确认', step: 1 },
  IN_SERVICE: { text: '服务中', step: 2 },
  COMPLETED: { text: '已完成', step: 3 },
  CANCELLED: { text: '已取消', step: -1 },
}

const reviewFields = [
  { key: 'skillScore', label: '服务技能' },
  { key: 'attitudeScore', label: '服务态度' },
  { key: 'punctualityScore', label: '守时情况' },
]

const review = reactive({
  skillScore: 5,
  attitudeScore: 5,
  punctualityScore: 5,
  content: '',
})

const visible = computed(() => (
  filter.value ? orders.value.filter((order) => order.status === filter.value) : orders.value
))

const counts = computed(() => {
  const result = {}
  orders.value.forEach((order) => {
    result[order.status] = (result[order.status] || 0) + 1
  })
  return result
})

onMounted(load)

async function load() {
  loading.value = true
  error.value = ''
  try {
    orders.value = await getOrders()
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

function countFor(key) {
  return key ? (counts.value[key] || 0) : orders.value.length
}

function meta(status) {
  return statusMap[status] || { text: status || '未知', step: -1 }
}

function statusClass(status) {
  return 'status-' + String(status || 'unknown').toLowerCase()
}

function formatDateTime(value) {
  return value ? value.replace('T', ' ').slice(0, 16) : '—'
}

function timeRange(order) {
  const start = order?.startTime ? order.startTime.slice(0, 5) : ''
  const end = order?.endTime ? order.endTime.slice(0, 5) : ''
  if (!start) return '—'
  return end ? `${start} - ${end}` : start
}

function canCancel(order) {
  return order.status === 'CREATED' || order.status === 'CONFIRMED'
}

function stepClass(order, index) {
  const current = flow.findIndex((item) => item.key === order.status)
  if (current < 0) return ''
  if (order.status === 'COMPLETED' || index < current) return 'done'
  if (index === current) return 'current'
  return ''
}

function flash(message) {
  notice.value = message
  window.setTimeout(() => {
    if (notice.value === message) notice.value = ''
  }, 3000)
}

async function cancel(order) {
  if (!window.confirm(`确认取消订单 ${order.orderNo} 吗？`)) return
  try {
    await cancelOrder(order.id)
    flash('订单已取消')
    if (detail.value?.id === order.id) {
      detail.value = await getOrder(order.id)
    }
    await load()
  } catch (e) {
    error.value = e.message
  }
}

async function openDetail(order) {
  detail.value = order
  detailReview.value = null
  if (order.reviewed) {
    try {
      detailReview.value = await getReview(order.id)
    } catch (e) {
      detailReview.value = null
    }
  }
}

function openReview(order) {
  reviewTarget.value = order
  reviewError.value = ''
  review.skillScore = 5
  review.attitudeScore = 5
  review.punctualityScore = 5
  review.content = ''
}

async function submitReview() {
  if (!reviewTarget.value) return
  submittingReview.value = true
  reviewError.value = ''
  try {
    await createReview({
      orderId: reviewTarget.value.id,
      skillScore: review.skillScore,
      attitudeScore: review.attitudeScore,
      punctualityScore: review.punctualityScore,
      content: review.content.trim(),
    })
    reviewTarget.value = null
    flash('评价成功，感谢你的反馈')
    await load()
  } catch (e) {
    reviewError.value = e.message
  } finally {
    submittingReview.value = false
  }
}
</script>

<template>
  <section class="page">
    <div class="page-head">
      <div>
        <p class="eyebrow">ORDER CENTER</p>
        <h2>我的订单</h2>
        <p class="sub">查看每笔预约的当前状态、服务人员和服务时间，未开始的订单可以取消。</p>
      </div>
      <button type="button" class="btn btn-ghost" @click="load">刷新订单</button>
    </div>

    <p v-if="error" class="alert alert-error">{{ error }}</p>
    <p v-if="notice" class="alert alert-success">{{ notice }}</p>

    <div class="tabs">
      <button
        v-for="tab in tabs"
        :key="tab.key"
        type="button"
        class="tab"
        :class="{ active: filter === tab.key }"
        @click="filter = tab.key"
      >
        {{ tab.label }}
        <em v-if="countFor(tab.key)">{{ countFor(tab.key) }}</em>
      </button>
    </div>

    <div v-if="loading" class="loading">正在加载订单记录…</div>

    <div v-else-if="!visible.length" class="empty">
      <p>这里还没有订单记录。</p>
      <RouterLink class="btn btn-primary" to="/services">去预约服务</RouterLink>
    </div>

    <div v-else class="order-list">
      <article v-for="order in visible" :key="order.id" class="order-card">
        <div class="order-head">
          <div>
            <strong class="order-no">{{ order.orderNo }}</strong>
            <p class="muted">下单时间 {{ formatDateTime(order.createdAt) }}</p>
          </div>
          <span class="badge" :class="statusClass(order.status)">{{ meta(order.status).text }}</span>
        </div>

        <div class="order-grid">
          <div class="order-field"><span>服务项目</span><b>{{ order.serviceName || '—' }}</b></div>
          <div class="order-field"><span>服务人员</span><b>{{ order.providerName || '待分配' }}</b></div>
          <div class="order-field"><span>服务时间</span><b>{{ order.serviceDate }} {{ timeRange(order) }}</b></div>
          <div class="order-field"><span>服务地址</span><b>{{ order.address }}</b></div>
          <div class="order-field"><span>联系人</span><b>{{ order.contactName }}</b></div>
          <div class="order-field"><span>订单金额</span><b class="amount">¥{{ order.amount }}</b></div>
        </div>

        <div v-if="order.status !== 'CANCELLED'" class="steps">
          <div
            v-for="(step, index) in flow"
            :key="step.key"
            class="step"
            :class="stepClass(order, index)"
          >
            <i></i>
            <span>{{ step.label }}</span>
          </div>
        </div>

        <div class="order-foot">
          <span class="muted">{{ order.remark || '无备注' }}</span>
          <div class="actions">
            <button type="button" class="btn btn-ghost btn-sm" @click="openDetail(order)">查看详情</button>
            <button
              v-if="canCancel(order)"
              type="button"
              class="btn btn-ghost btn-sm danger"
              @click="cancel(order)"
            >
              取消预约
            </button>
            <button
              v-if="order.status === 'COMPLETED' && !order.reviewed"
              type="button"
              class="btn btn-primary btn-sm"
              @click="openReview(order)"
            >
              评价服务
            </button>
            <span v-else-if="order.status === 'COMPLETED'" class="muted">已评价</span>
          </div>
        </div>
      </article>
    </div>

    <!-- 订单详情 -->
    <div v-if="detail" class="modal-mask" @click.self="detail = null">
      <div class="modal">
        <div class="modal-head">
          <h3>订单详情</h3>
          <button type="button" class="icon-btn" @click="detail = null">×</button>
        </div>
        <div class="detail-grid">
          <div><span>订单号</span><b>{{ detail.orderNo }}</b></div>
          <div><span>订单状态</span><b>{{ meta(detail.status).text }}</b></div>
          <div><span>服务项目</span><b>{{ detail.serviceName || '—' }}</b></div>
          <div><span>服务人员</span><b>{{ detail.providerName || '待分配' }}</b></div>
          <div><span>服务日期</span><b>{{ detail.serviceDate }}</b></div>
          <div><span>服务时段</span><b>{{ timeRange(detail) }}</b></div>
          <div><span>服务地址</span><b>{{ detail.address }}</b></div>
          <div><span>联系人</span><b>{{ detail.contactName }} · {{ detail.contactPhone }}</b></div>
          <div><span>订单金额</span><b class="amount">¥{{ detail.amount }}</b></div>
          <div><span>下单时间</span><b>{{ formatDateTime(detail.createdAt) }}</b></div>
          <div class="detail-wide"><span>备注</span><b>{{ detail.remark || '无' }}</b></div>
        </div>

        <div v-if="detailReview" class="review-view">
          <h4>我的评价</h4>
          <p>
            服务技能 {{ detailReview.skillScore }} 星 ·
            服务态度 {{ detailReview.attitudeScore }} 星 ·
            守时情况 {{ detailReview.punctualityScore }} 星
          </p>
          <p class="muted">{{ detailReview.content || '未填写评价内容' }}</p>
        </div>

        <div class="modal-actions">
          <button type="button" class="btn btn-ghost" @click="detail = null">关闭</button>
          <button
            v-if="canCancel(detail)"
            type="button"
            class="btn btn-danger"
            @click="cancel(detail)"
          >
            取消预约
          </button>
        </div>
      </div>
    </div>

    <!-- 评价 -->
    <div v-if="reviewTarget" class="modal-mask" @click.self="reviewTarget = null">
      <div class="modal">
        <div class="modal-head">
          <h3>评价订单 {{ reviewTarget.orderNo }}</h3>
          <button type="button" class="icon-btn" @click="reviewTarget = null">×</button>
        </div>
        <p class="muted">{{ reviewTarget.serviceName }} · {{ reviewTarget.providerName || '平台分配' }}</p>

        <div v-for="field in reviewFields" :key="field.key" class="rating-row">
          <span>{{ field.label }}</span>
          <div class="stars">
            <button
              v-for="score in 5"
              :key="score"
              type="button"
              class="star"
              :class="{ on: review[field.key] >= score }"
              @click="review[field.key] = score"
            >
              ★
            </button>
          </div>
        </div>

        <label class="field">
          <span>评价内容（选填）</span>
          <textarea v-model="review.content" rows="4" placeholder="说说这次服务体验，帮助其他用户选择"></textarea>
        </label>

        <p v-if="reviewError" class="alert alert-error">{{ reviewError }}</p>
        <div class="modal-actions">
          <button type="button" class="btn btn-ghost" @click="reviewTarget = null">取消</button>
          <button type="button" class="btn btn-primary" :disabled="submittingReview" @click="submitReview">
            {{ submittingReview ? '提交中…' : '提交评价' }}
          </button>
        </div>
      </div>
    </div>
  </section>
</template>
