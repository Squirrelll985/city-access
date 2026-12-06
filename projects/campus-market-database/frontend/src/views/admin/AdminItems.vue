<script setup>
import { onMounted, ref } from 'vue'
import * as api from '../../api.js'
import { categoryLabel, statusLabel } from '../../utils.js'
import { itemImageSrc } from '../../utils/itemImage.js'

const rows = ref([])
const err = ref('')
const msg = ref('')
const imgVersion = ref({})

onMounted(load)

async function load() {
  err.value = ''
  try {
    rows.value = await api.getItems()
  } catch (e) {
    err.value = api.formatErr(e)
  }
}

function previewUrl(it) {
  const base = itemImageSrc(it)
  if (!base || base.startsWith('http')) {
    return base
  }
  const v = imgVersion.value[it.itemId] || 0
  return `${base}?v=${v}`
}

function onImgError(it, e) {
  const el = e?.target
  if (!el || !it?.itemId) return
  const fallback = `https://picsum.photos/seed/${encodeURIComponent(it.itemId)}/72/54`
  if (el.src !== fallback) {
    el.src = fallback
  }
}

function onPickFile(it, e) {
  const file = e.target.files?.[0]
  e.target.value = ''
  if (file) {
    upload(it, file)
  }
}

async function upload(it, file) {
  err.value = ''
  msg.value = ''
  try {
    const updated = await api.uploadItemImage(it.itemId, file)
    const idx = rows.value.findIndex((r) => r.itemId === it.itemId)
    if (idx >= 0) {
      rows.value[idx] = updated
    }
    imgVersion.value[it.itemId] = Date.now()
    msg.value = `已更新商品 ${it.itemId} 的图片`
  } catch (e) {
    err.value = api.formatErr(e)
  }
}

async function clearImage(it) {
  if (!confirm(`确认删除商品 ${it.itemId} 的自定义图片？`)) {
    return
  }
  err.value = ''
  msg.value = ''
  try {
    const updated = await api.removeItemImage(it.itemId)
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
</script>

<template>
  <div>
    <h2>商品管理</h2>
        <p class="muted">管理员可为每件商品上传本地图片（JPG/PNG/GIF/WEBP），保存至服务器并在商城展示。<strong>请使用管理员 u001 登录。</strong></p>
    <p v-if="msg" class="ok-msg">{{ msg }}</p>
    <p v-if="err" class="err">{{ err }}</p>
    <div class="table-wrap">
      <table>
        <thead>
          <tr>
            <th>图片</th>
            <th>ID</th>
            <th>名称</th>
            <th>类别</th>
            <th>价格</th>
            <th>状态</th>
            <th>卖家</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="it in rows" :key="it.itemId">
            <td>
          <img
            class="thumb"
            :src="previewUrl(it)"
            :alt="it.itemName"
            @error="onImgError(it, $event)"
          />
            </td>
            <td>{{ it.itemId }}</td>
            <td>{{ it.itemName }}</td>
            <td>{{ categoryLabel(it.category) }}</td>
            <td>¥ {{ Number(it.price).toFixed(2) }}</td>
            <td>{{ statusLabel(it.status) }}</td>
            <td>{{ it.sellerName }}</td>
            <td class="ops">
              <label class="btn btn-primary btn-xs">
                上传/更换
                <input type="file" accept="image/jpeg,image/png,image/gif,image/webp" hidden @change="onPickFile(it, $event)" />
              </label>
              <button
                v-if="it.imageUrl"
                type="button"
                class="btn btn-ghost btn-xs"
                @click="clearImage(it)"
              >
                清除图片
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<style scoped>
h2 {
  margin: 0 0 0.35rem;
}
.muted {
  margin-bottom: 0.75rem;
  font-size: 0.88rem;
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
  padding: 0.3rem 0.55rem;
  margin-right: 0.25rem;
  cursor: pointer;
}
label.btn-xs {
  display: inline-block;
}
</style>
