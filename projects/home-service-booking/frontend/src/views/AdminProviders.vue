<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import {
  adminCreateProvider,
  adminDeleteProvider,
  adminListProviders,
  adminToggleProvider,
  adminUpdateProvider,
} from '../api'

const providers = ref([])
const keyword = ref('')
const availableFilter = ref('')
const loading = ref(false)
const error = ref('')
const notice = ref('')

const showForm = ref(false)
const saving = ref(false)
const formError = ref('')

const form = reactive({
  id: null,
  name: '',
  phone: '',
  skillTags: '',
  serviceArea: '',
  rating: 5,
  completedCount: 0,
  available: 1,
})

const stats = computed(() => ({
  total: providers.value.length,
  available: providers.value.filter((item) => item.available === 1).length,
  disabled: providers.value.filter((item) => item.available !== 1).length,
  orders: providers.value.reduce((sum, item) => sum + (item.orderCount || 0), 0),
}))

onMounted(load)

async function load() {
  loading.value = true
  error.value = ''
  try {
    providers.value = await adminListProviders({
      keyword: keyword.value.trim() || undefined,
      available: availableFilter.value === '' ? undefined : Number(availableFilter.value),
    })
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

function resetForm() {
  form.id = null
  form.name = ''
  form.phone = ''
  form.skillTags = ''
  form.serviceArea = ''
  form.rating = 5
  form.completedCount = 0
  form.available = 1
  formError.value = ''
}

function openCreate() {
  resetForm()
  showForm.value = true
}

function openEdit(provider) {
  resetForm()
  form.id = provider.id
  form.name = provider.name || ''
  form.phone = provider.phone || ''
  form.skillTags = provider.skillTags || ''
  form.serviceArea = provider.serviceArea || ''
  form.rating = provider.rating == null ? 5 : Number(provider.rating)
  form.completedCount = provider.completedCount || 0
  form.available = provider.available === 1 ? 1 : 0
  showForm.value = true
}

function validate() {
  if (!form.name.trim()) return '请填写服务人员姓名'
  if (!form.phone.trim()) return '请填写联系电话'
  if (!/^[0-9-]{6,20}$/.test(form.phone.trim())) return '联系电话格式不正确'
  if (form.rating < 0 || form.rating > 5) return '评分需要在 0 到 5 之间'
  return ''
}

async function save() {
  formError.value = validate()
  if (formError.value) return
  saving.value = true
  try {
    const payload = {
      name: form.name.trim(),
      phone: form.phone.trim(),
      skillTags: form.skillTags.trim(),
      serviceArea: form.serviceArea.trim(),
      rating: Number(form.rating),
      completedCount: Number(form.completedCount) || 0,
      available: Number(form.available),
    }
    if (form.id) {
      await adminUpdateProvider(form.id, payload)
      flash('服务人员信息已更新')
    } else {
      await adminCreateProvider(payload)
      flash('服务人员已新增')
    }
    showForm.value = false
    await load()
  } catch (e) {
    formError.value = e.message
  } finally {
    saving.value = false
  }
}

async function toggle(provider) {
  const next = provider.available === 1 ? 0 : 1
  const label = next === 1 ? '启用' : '停用'
  if (!window.confirm(`确认${label}服务人员「${provider.name}」吗？`)) return
  try {
    await adminToggleProvider(provider.id, next)
    flash(`已${label}${provider.name}`)
    await load()
  } catch (e) {
    error.value = e.message
  }
}

async function remove(provider) {
  if (!window.confirm(`确认删除服务人员「${provider.name}」吗？此操作不可恢复。`)) return
  try {
    await adminDeleteProvider(provider.id)
    flash('服务人员已删除')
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
        <p class="eyebrow">ADMIN · PROVIDERS</p>
        <h2>服务人员管理</h2>
        <p class="sub">维护服务人员的技能、服务区域和接单状态，停用后不会再出现在用户端推荐列表中。</p>
      </div>
      <button type="button" class="btn btn-primary" @click="openCreate">新增服务人员</button>
    </div>

    <div class="stats">
      <div class="stat"><span>服务人员总数</span><strong>{{ stats.total }}</strong></div>
      <div class="stat"><span>当前可接单</span><strong>{{ stats.available }}</strong></div>
      <div class="stat"><span>已停用</span><strong>{{ stats.disabled }}</strong></div>
      <div class="stat"><span>累计关联订单</span><strong>{{ stats.orders }}</strong></div>
    </div>

    <div class="toolbar">
      <input
        v-model="keyword"
        class="search"
        placeholder="搜索姓名、电话、技能或服务区域"
        @keyup.enter="load"
      />
      <select v-model="availableFilter" @change="load">
        <option value="">全部状态</option>
        <option value="1">可接单</option>
        <option value="0">已停用</option>
      </select>
      <button type="button" class="btn btn-ghost" @click="load">查询</button>
    </div>

    <p v-if="error" class="alert alert-error">{{ error }}</p>
    <p v-if="notice" class="alert alert-success">{{ notice }}</p>

    <div v-if="loading" class="loading">正在加载服务人员…</div>

    <div v-else-if="!providers.length" class="empty">
      <p>没有符合条件的服务人员。</p>
      <button type="button" class="btn btn-primary" @click="openCreate">新增第一位服务人员</button>
    </div>

    <div v-else class="table-wrap">
      <table class="table">
        <thead>
          <tr>
            <th>服务人员</th>
            <th>技能标签</th>
            <th>服务区域</th>
            <th>评分</th>
            <th>完成单数</th>
            <th>关联订单</th>
            <th>状态</th>
            <th class="actions-col">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="provider in providers" :key="provider.id">
            <td>
              <b>{{ provider.name }}</b>
              <small class="muted">{{ provider.phone }}</small>
            </td>
            <td>{{ provider.skillTags || '—' }}</td>
            <td>{{ provider.serviceArea || '—' }}</td>
            <td><span class="rating">★ {{ provider.rating }}</span></td>
            <td>{{ provider.completedCount || 0 }}</td>
            <td>{{ provider.orderCount || 0 }}</td>
            <td>
              <span class="badge" :class="provider.available === 1 ? 'status-completed' : 'status-cancelled'">
                {{ provider.available === 1 ? '可接单' : '已停用' }}
              </span>
            </td>
            <td>
              <div class="row-actions">
                <button type="button" class="btn btn-ghost btn-sm" @click="openEdit(provider)">编辑</button>
                <button type="button" class="btn btn-ghost btn-sm" @click="toggle(provider)">
                  {{ provider.available === 1 ? '停用' : '启用' }}
                </button>
                <button type="button" class="btn btn-ghost btn-sm danger" @click="remove(provider)">删除</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="showForm" class="modal-mask" @click.self="showForm = false">
      <div class="modal">
        <div class="modal-head">
          <h3>{{ form.id ? '编辑服务人员' : '新增服务人员' }}</h3>
          <button type="button" class="icon-btn" @click="showForm = false">×</button>
        </div>

        <form @submit.prevent="save">
          <div class="form-grid">
            <label class="field">
              <span>姓名</span>
              <input v-model="form.name" placeholder="如：李阿姨" />
            </label>
            <label class="field">
              <span>联系电话</span>
              <input v-model="form.phone" placeholder="如：13900001111" />
            </label>
            <label class="field">
              <span>评分（0-5）</span>
              <input v-model.number="form.rating" type="number" min="0" max="5" step="0.1" />
            </label>
            <label class="field">
              <span>完成单数</span>
              <input v-model.number="form.completedCount" type="number" min="0" />
            </label>
            <label class="field field-wide">
              <span>技能标签（逗号分隔）</span>
              <input v-model="form.skillTags" placeholder="如：保洁,深度保洁" />
            </label>
            <label class="field field-wide">
              <span>服务区域（逗号分隔）</span>
              <input v-model="form.serviceArea" placeholder="如：海珠区,番禺区" />
            </label>
            <label class="field">
              <span>接单状态</span>
              <select v-model.number="form.available">
                <option :value="1">可接单</option>
                <option :value="0">停用</option>
              </select>
            </label>
          </div>

          <p v-if="formError" class="alert alert-error">{{ formError }}</p>

          <div class="modal-actions">
            <button type="button" class="btn btn-ghost" @click="showForm = false">取消</button>
            <button type="submit" class="btn btn-primary" :disabled="saving">
              {{ saving ? '保存中…' : '保存' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </section>
</template>
