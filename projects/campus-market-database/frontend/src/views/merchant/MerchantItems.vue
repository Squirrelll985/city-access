<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import * as api from '../../api.js'
import { categoryLabel, statusLabel } from '../../utils.js'
import { itemImageSrc, onItemImageError } from '../../utils/itemImage.js'

const rows = ref([])
const err = ref('')
const msg = ref('')
const submitting = ref(false)
const imgVersion = ref({})
const filterStatus = ref('all')
const filterKeyword = ref('')

const form = ref({
  itemName: '',
  category: 'Electronics',
  price: null,
  itemId: '',
})
const imageFile = ref(null)
const imagePreview = ref('')

const filteredRows = computed(() => {
  let list = rows.value
  if (filterStatus.value !== 'all') {
    const st = Number(filterStatus.value)
    list = list.filter((r) => r.status === st)
  }
  const q = filterKeyword.value.trim().toLowerCase()
  if (q) {
    list = list.filter(
      (r) => r.itemName.toLowerCase().includes(q) || r.itemId.toLowerCase().includes(q),
    )
  }
  return list
})

async function load() {
  err.value = ''
  try {
    rows.value = await api.merchantItems({})
  } catch (e) {
    err.value = api.formatErr(e)
  }
}

onMounted(load)
onBeforeUnmount(clearPreview)

function clearPreview() {
  if (imagePreview.value) {
    URL.revokeObjectURL(imagePreview.value)
  }
  imagePreview.value = ''
  imageFile.value = null
}

function resetForm() {
  form.value = { itemName: '', category: 'Electronics', price: null, itemId: '' }
  clearPreview()
}

function onPickListingImage(e) {
  const file = e.target.files?.[0]
  e.target.value = ''
  if (!file) return
  if (!/^image\/(jpeg|png|gif|webp)$/i.test(file.type)) {
    err.value = '仅支持 JPG、PNG、GIF、WEBP 图片'
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    err.value = '图片不能超过 5MB'
    return
  }
  err.value = ''
  clearPreview()
  imageFile.value = file
  imagePreview.value = URL.createObjectURL(file)
}

function previewUrl(it) {
  const base = itemImageSrc(it, 72, 54)
  if (!base || base.startsWith('http')) {
    return base
  }
  const v = imgVersion.value[it.itemId] || 0
  return `${base}?v=${v}`
}

async function add() {
  err.value = ''
  msg.value = ''
  const name = form.value.itemName?.trim()
  if (!name) {
    err.value = '请输入商品名称'
    return
  }
  const price = Number(form.value.price)
  if (!Number.isFinite(price) || price <= 0) {
    err.value = '价格须大于 0'
    return
  }

  submitting.value = true
  try {
    const created = await api.createItem({
      itemName: name,
      category: form.value.category,
      price,
      itemId: form.value.itemId?.trim() || undefined,
    })
    if (imageFile.value) {
      await api.uploadMerchantItemImage(created.itemId, imageFile.value)
    }
    msg.value = `商品 ${created.itemId} 已上架${imageFile.value ? '（含图片）' : ''}`
    resetForm()
    await load()
  } catch (e) {
    err.value = api.formatErr(e)
  } finally {
    submitting.value = false
  }
}

function onPickFile(it, e) {
  const file = e.target.files?.[0]
  e.target.value = ''
  if (file) {
    uploadImage(it, file)
  }
}

async function uploadImage(it, file) {
  err.value = ''
  msg.value = ''
  try {
    const updated = await api.uploadMerchantItemImage(it.itemId, file)
    const idx = rows.value.findIndex((r) => r.itemId === it.itemId)
    if (idx >= 0) {
      rows.value[idx] = updated
    }
    imgVersion.value[it.itemId] = Date.now()
    msg.value = `已更新 ${it.itemName} 的图片`
  } catch (e) {
    err.value = api.formatErr(e)
  }
}

async function clearImage(it) {
  if (!confirm(`确认删除「${it.itemName}」的自定义图片？`)) {
    return
  }
  err.value = ''
  msg.value = ''
  try {
    const updated = await api.removeMerchantItemImage(it.itemId)
    const idx = rows.value.findIndex((r) => r.itemId === it.itemId)
    if (idx >= 0) {
      rows.value[idx] = updated
    }
    imgVersion.value[it.itemId] = Date.now()
    msg.value = '已恢复为默认占位图'
  } catch (e) {
    err.value = api.formatErr(e)
  }
}

async function changePrice(it) {
  const v = prompt('新价格', String(it.price))
  if (v == null) return
  const price = Number(v)
  if (!Number.isFinite(price) || price <= 0) {
    err.value = '价格须大于 0'
    return
  }
  err.value = ''
  try {
    await api.updateItemPrice(it.itemId, price)
    msg.value = '价格已更新'
    await load()
  } catch (e) {
    err.value = api.formatErr(e)
  }
}

async function remove(it) {
  if (!confirm(`确认删除未售商品「${it.itemName}」？`)) return
  err.value = ''
  try {
    await api.deleteItem(it.itemId)
    msg.value = '已删除'
    await load()
  } catch (e) {
    err.value = api.formatErr(e)
  }
}
</script>

<template>
  <div>
    <h2 class="h">我的货源</h2>
    <p class="muted">填写商品信息并可选上传图片，提交后写入 item 表；仅可管理自己发布的商品。</p>
    <p v-if="msg" class="ok-msg">{{ msg }}</p>
    <p v-if="err" class="err">{{ err }}</p>

    <div class="card panel">
      <h3>上架新商品</h3>
      <div class="listing">
        <div class="cover-box">
          <img
            v-if="imagePreview"
            :src="imagePreview"
            alt="预览"
            class="cover-preview"
          />
          <div v-else class="cover-placeholder">商品图片（可选）</div>
          <label class="btn btn-ghost btn-xs cover-btn">
            选择图片
            <input
              type="file"
              accept="image/jpeg,image/png,image/gif,image/webp"
              hidden
              @change="onPickListingImage"
            />
          </label>
          <button
            v-if="imagePreview"
            type="button"
            class="btn btn-ghost btn-xs cover-btn"
            @click="clearPreview"
          >
            清除
          </button>
        </div>
        <div class="fields">
          <label class="field">
            <span>商品名称</span>
            <input v-model="form.itemName" class="input" placeholder="如：二手台灯" maxlength="64" />
          </label>
          <label class="field">
            <span>类别</span>
            <select v-model="form.category" class="select">
              <option value="Book">图书</option>
              <option value="DailyGoods">生活用品</option>
              <option value="Electronics">电子</option>
              <option value="Furniture">家具</option>
            </select>
          </label>
          <label class="field">
            <span>价格（元）</span>
            <input
              v-model.number="form.price"
              type="number"
              min="0.01"
              step="0.01"
              class="input"
              placeholder="0.00"
            />
          </label>
          <label class="field">
            <span>自定义编号（可选）</span>
            <input v-model="form.itemId" class="input" placeholder="留空则自动生成" maxlength="32" />
          </label>
          <div class="actions">
            <button type="button" class="btn btn-primary" :disabled="submitting" @click="add">
              {{ submitting ? '上架中…' : '确认上架' }}
            </button>
            <button type="button" class="btn btn-ghost" :disabled="submitting" @click="resetForm">
              重置
            </button>
          </div>
        </div>
      </div>
    </div>

    <div class="toolbar card">
      <input v-model="filterKeyword" class="input" placeholder="搜索名称或编号" />
      <select v-model="filterStatus" class="select narrow">
        <option value="all">全部状态</option>
        <option value="0">未售出</option>
        <option value="1">已售出</option>
      </select>
      <span class="muted count">共 {{ filteredRows.length }} 件</span>
    </div>

    <div class="table-wrap card">
      <table>
        <thead>
          <tr>
            <th>图片</th>
            <th>ID</th>
            <th>名称</th>
            <th>类别</th>
            <th>价格</th>
            <th>状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="!filteredRows.length">
            <td colspan="7" class="empty">暂无商品，请先上架</td>
          </tr>
          <tr v-for="it in filteredRows" :key="it.itemId">
            <td>
              <img
                class="thumb"
                :src="previewUrl(it)"
                :alt="it.itemName"
                @error="onItemImageError($event, it, 72, 54)"
              />
            </td>
            <td>{{ it.itemId }}</td>
            <td>{{ it.itemName }}</td>
            <td>{{ categoryLabel(it.category) }}</td>
            <td>¥ {{ Number(it.price).toFixed(2) }}</td>
            <td>
              <span :class="it.status === 1 ? 'badge badge-warn' : 'badge badge-ok'">
                {{ statusLabel(it.status) }}
              </span>
            </td>
            <td class="ops">
              <label class="btn btn-ghost btn-xs">
                换图
                <input
                  type="file"
                  accept="image/jpeg,image/png,image/gif,image/webp"
                  hidden
                  @change="onPickFile(it, $event)"
                />
              </label>
              <button
                v-if="it.imageUrl"
                type="button"
                class="btn btn-ghost btn-xs"
                @click="clearImage(it)"
              >
                清图
              </button>
              <button type="button" class="btn btn-ghost btn-xs" @click="changePrice(it)">改价</button>
              <button
                v-if="it.status === 0"
                type="button"
                class="btn btn-danger btn-xs"
                @click="remove(it)"
              >
                删除
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<style scoped>
.h {
  margin: 0 0 0.5rem;
}
.panel {
  padding: 1rem;
  margin-bottom: 1rem;
}
.panel h3 {
  margin: 0 0 0.75rem;
  font-size: 0.95rem;
}
.listing {
  display: flex;
  flex-wrap: wrap;
  gap: 1.25rem;
  align-items: flex-start;
}
.cover-box {
  width: 160px;
  flex-shrink: 0;
  text-align: center;
}
.cover-preview,
.cover-placeholder {
  width: 160px;
  height: 120px;
  border-radius: 8px;
  border: 1px dashed var(--border);
  object-fit: cover;
  background: #f9fafb;
}
.cover-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 0.8rem;
  color: var(--text-muted);
  padding: 0.5rem;
}
.cover-btn {
  margin-top: 0.5rem;
  margin-right: 0.25rem;
}
.fields {
  flex: 1;
  min-width: 240px;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 0.75rem;
}
.field {
  display: flex;
  flex-direction: column;
  gap: 0.3rem;
  font-size: 0.82rem;
  color: var(--text-muted);
}
.actions {
  grid-column: 1 / -1;
  display: flex;
  gap: 0.5rem;
  margin-top: 0.25rem;
}
.toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  align-items: center;
  padding: 0.75rem 1rem;
  margin-bottom: 1rem;
}
.toolbar .input {
  flex: 1;
  min-width: 160px;
}
.narrow {
  max-width: 140px;
}
.count {
  font-size: 0.85rem;
  margin-left: auto;
}
.thumb {
  width: 72px;
  height: 54px;
  object-fit: cover;
  border-radius: 6px;
  border: 1px solid var(--border);
  background: #f3f4f6;
}
.ops {
  white-space: nowrap;
}
.btn-xs {
  font-size: 0.75rem;
  padding: 0.25rem 0.5rem;
  margin-right: 0.2rem;
  margin-bottom: 0.2rem;
  cursor: pointer;
}
label.btn-xs {
  display: inline-block;
}
.empty {
  text-align: center;
  color: var(--text-muted);
  padding: 1.5rem;
}
</style>
