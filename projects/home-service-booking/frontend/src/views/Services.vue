<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { createOrder, getServices, recommendProviders } from '../api'
import { session } from '../store'

const router = useRouter()
const route = useRoute()

const services = ref([])
const selected = ref(null)
const providers = ref([])
const providerId = ref(null)
const area = ref('海珠区')
const loadingServices = ref(true)
const loadingProviders = ref(false)
const submitting = ref(false)
const error = ref('')
const formError = ref('')
const success = ref(null)

const now = new Date()
const today = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
const areaOptions = ['海珠区', '天河区', '越秀区', '番禺区', '荔湾区', '白云区', '黄埔区']

const form = reactive({
  serviceDate: today,
  startTime: '09:00',
  endTime: '11:00',
  contactName: '',
  contactPhone: '',
  address: '',
  remark: '',
})

const selectedProviderName = computed(() => {
  if (!providerId.value) return '不指定'
  const target = providers.value.find((item) => item.provider.id === providerId.value)
  return target ? target.provider.name : '不指定'
})

const duration = computed(() => {
  const minutes = selected.value?.durationMinutes
  if (!minutes) return '以实际服务为准'
  if (minutes >= 60 && minutes % 60 === 0) return `${minutes / 60} 小时`
  return `${minutes} 分钟`
})

onMounted(async () => {
  form.contactPhone = session.user?.phone || ''
  await loadServices()
})

async function changeArea() {
  providerId.value = null
  await loadProviders()
}

async function loadServices() {
  loadingServices.value = true
  error.value = ''
  try {
    services.value = await getServices()
    if (services.value.length) {
      await selectService(services.value[0])
    }
  } catch (e) {
    error.value = e.message
  } finally {
    loadingServices.value = false
  }
}

async function selectService(service) {
  selected.value = service
  providerId.value = null
  success.value = null
  await loadProviders()
}

async function loadProviders() {
  if (!selected.value) return
  loadingProviders.value = true
  try {
    const list = await recommendProviders(selected.value.category, area.value)
    providers.value = list.slice(0, 8)
  } catch (e) {
    providers.value = []
    error.value = e.message
  } finally {
    loadingProviders.value = false
  }
}

function ensureLogin() {
  if (session.token) return true
  router.push({ path: '/login', query: { redirect: route.fullPath } })
  return false
}

function validate() {
  if (!form.serviceDate) return '请选择服务日期'
  if (!form.startTime) return '请选择开始时间'
  if (form.endTime && form.endTime <= form.startTime) return '结束时间必须晚于开始时间'
  if (!form.address.trim()) return '请填写服务地址'
  if (!form.contactName.trim()) return '请填写联系人'
  if (!form.contactPhone.trim()) return '请填写联系电话'
  if (!/^[0-9-]{6,20}$/.test(form.contactPhone.trim())) return '联系电话格式不正确'
  return ''
}

async function submit() {
  formError.value = ''
  if (!ensureLogin()) return
  if (!selected.value) {
    formError.value = '请先选择服务项目'
    return
  }
  const message = validate()
  if (message) {
    formError.value = message
    return
  }
  submitting.value = true
  try {
    success.value = await createOrder({
      serviceId: selected.value.id,
      providerId: providerId.value,
      serviceDate: form.serviceDate,
      startTime: form.startTime,
      endTime: form.endTime || null,
      address: form.address.trim(),
      contactName: form.contactName.trim(),
      contactPhone: form.contactPhone.trim(),
      remark: form.remark.trim(),
    })
  } catch (e) {
    formError.value = e.message
  } finally {
    submitting.value = false
  }
}

function timeRange(order) {
  const start = order?.startTime ? order.startTime.slice(0, 5) : ''
  const end = order?.endTime ? order.endTime.slice(0, 5) : ''
  return start && end ? `${start} - ${end}` : start
}

function serviceIcon(category) {
  const icons = {
    保洁: '⌂',
    照护: '♡',
    烹饪: '☕',
    家电清洗: '◎',
    母婴护理: '✿',
  }
  return icons[category] || '✦'
}
</script>

<template>
  <section class="page">
    <div class="page-head">
      <div>
        <p class="eyebrow">SERVICE CATALOG</p>
        <h2>选择服务并预约</h2>
        <p class="sub">先选择服务项目，再从推荐人员中指定服务人员，填写预约信息后提交订单。</p>
      </div>
      <label class="inline-field">
        <span>服务区域</span>
        <select v-model="area" @change="changeArea">
          <option v-for="item in areaOptions" :key="item" :value="item">{{ item }}</option>
        </select>
      </label>
    </div>

    <p v-if="error" class="alert alert-error">{{ error }}</p>
    <div v-if="loadingServices" class="loading">正在加载服务项目…</div>

    <div v-else class="service-grid">
      <article
        v-for="service in services"
        :key="service.id"
        class="service"
        :class="{ active: selected && selected.id === service.id }"
        @click="selectService(service)"
      >
        <div class="service-icon">{{ serviceIcon(service.category) }}</div>
        <h3>{{ service.name }}</h3>
        <p>{{ service.description }}</p>
        <div class="service-meta">
          <strong>¥{{ service.price }}</strong>
          <small>{{ service.durationMinutes }} 分钟</small>
        </div>
      </article>
    </div>

    <div v-if="selected && !loadingServices" class="booking">
      <div class="panel">
        <div class="panel-head">
          <h3>推荐服务人员</h3>
          <span class="hint">{{ selected.category }} · {{ area }}</span>
        </div>

        <div v-if="loadingProviders" class="loading small">正在匹配服务人员…</div>
        <template v-else>
          <div
            class="provider-option"
            :class="{ active: providerId === null }"
            @click="providerId = null"
          >
            <div>
              <strong>不指定服务人员</strong>
              <span>由平台在接单后统一分配</span>
            </div>
            <span class="radio" :class="{ on: providerId === null }"></span>
          </div>
          <div
            v-for="item in providers"
            :key="item.provider.id"
            class="provider-option"
            :class="{ active: providerId === item.provider.id }"
            @click="providerId = item.provider.id"
          >
            <div>
              <strong>
                {{ item.provider.name }}
                <em class="rating">★ {{ item.provider.rating }}</em>
              </strong>
              <span>{{ item.provider.skillTags }} · {{ item.provider.serviceArea }}</span>
            </div>
            <b class="score">{{ item.score }}</b>
          </div>
          <p v-if="!providers.length" class="empty small">
            当前区域暂无可接单的服务人员，可以不指定人员直接提交预约。
          </p>
        </template>
      </div>

      <div class="panel">
        <div class="panel-head">
          <h3>预约信息</h3>
          <span class="hint">{{ selected.name }}</span>
        </div>
        <form @submit.prevent="submit">
          <div class="form-grid">
            <label class="field">
              <span>服务日期</span>
              <input v-model="form.serviceDate" type="date" :min="today" />
            </label>
            <label class="field">
              <span>开始时间</span>
              <input v-model="form.startTime" type="time" />
            </label>
            <label class="field">
              <span>结束时间</span>
              <input v-model="form.endTime" type="time" />
            </label>
            <label class="field">
              <span>联系人</span>
              <input v-model="form.contactName" placeholder="请输入联系人姓名" />
            </label>
            <label class="field">
              <span>联系电话</span>
              <input v-model="form.contactPhone" placeholder="如 13800138000" />
            </label>
            <label class="field field-wide">
              <span>服务地址</span>
              <input v-model="form.address" placeholder="请输入详细地址" />
            </label>
            <label class="field field-wide">
              <span>备注（选填）</span>
              <textarea v-model="form.remark" rows="3" placeholder="如：家里有宠物、需要自带清洁工具"></textarea>
            </label>
          </div>

          <div class="summary">
            <div><span>服务项目</span><strong>{{ selected.name }}</strong></div>
            <div><span>预约时长</span><strong>{{ duration }}</strong></div>
            <div><span>服务人员</span><strong>{{ selectedProviderName }}</strong></div>
            <div class="total"><span>合计</span><strong>¥{{ selected.price }}</strong></div>
          </div>

          <p v-if="formError" class="alert alert-error">{{ formError }}</p>
          <button class="btn btn-primary btn-block" type="submit" :disabled="submitting">
            {{ session.token ? (submitting ? '提交中…' : '提交预约') : '登录后提交预约' }}
          </button>
        </form>
      </div>
    </div>

    <div v-if="success" class="modal-mask" @click.self="success = null">
      <div class="modal success-modal">
        <div class="success-icon">✓</div>
        <h3>预约提交成功</h3>
        <p>订单号 <strong>{{ success.orderNo }}</strong></p>
        <p class="muted">{{ success.serviceName }} · {{ success.serviceDate }} {{ timeRange(success) }}</p>
        <div class="modal-actions">
          <button type="button" class="btn btn-ghost" @click="success = null">继续预约</button>
          <RouterLink class="btn btn-primary" to="/orders">查看我的订单</RouterLink>
        </div>
      </div>
    </div>
  </section>
</template>
