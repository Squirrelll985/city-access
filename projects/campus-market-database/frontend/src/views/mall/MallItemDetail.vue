<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter, RouterLink } from 'vue-router'
import * as api from '../../api.js'
import { useAuth } from '../../auth.js'
import { categoryLabel, statusLabel } from '../../utils.js'
import { itemImageSrc, onItemImageError } from '../../utils/itemImage.js'

const route = useRoute()
const router = useRouter()
const { profile, isLoggedIn } = useAuth()

const item = ref(null)
const err = ref('')
const msg = ref('')
const loading = ref(true)
const buying = ref(false)
const showConfirm = ref(false)

const itemId = computed(() => route.params.itemId)

onMounted(load)

async function load() {
  loading.value = true
  err.value = ''
  try {
    item.value = await api.getItem(itemId.value)
  } catch (e) {
    err.value = api.formatErr(e)
  } finally {
    loading.value = false
  }
}

function imgUrl(it) {
  return itemImageSrc(it, 720, 480)
}

function tryBuy() {
  err.value = ''
  msg.value = ''
  if (!isLoggedIn.value) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (profile.value?.role === 'MERCHANT') {
    err.value = '商家账号不能购买，请使用「用户」身份登录（如 u003）'
    return
  }
  if (profile.value?.role !== 'USER' && profile.value?.role !== 'ADMIN') {
    err.value = '请使用普通用户账号登录后再购买'
    return
  }
  if (item.value?.status !== 0) {
    err.value = '该商品已售出'
    return
  }
  showConfirm.value = true
}

async function confirmBuy() {
  buying.value = true
  err.value = ''
  try {
    const order = await api.purchase({ itemId: item.value.itemId })
    showConfirm.value = false
    router.push({ path: '/mall/orders', query: { highlight: order.orderId } })
  } catch (e) {
    err.value = api.formatErr(e)
  } finally {
    buying.value = false
  }
}
</script>

<template>
  <div class="detail-page">
    <button type="button" class="btn btn-ghost back" @click="router.back()">← 返回</button>

    <div v-if="loading" class="muted">加载中…</div>
    <p v-else-if="err && !item" class="err">{{ err }}</p>

    <div v-else-if="item" class="detail card">
      <div class="gallery">
        <img
          :src="imgUrl(item)"
          :alt="item.itemName"
          @error="onItemImageError($event, item, 720, 480)"
        />
      </div>
      <div class="info">
        <h1>{{ item.itemName }}</h1>
        <p class="price">¥ {{ Number(item.price).toFixed(2) }}</p>
        <p class="muted meta">
          编号 {{ item.itemId }} · {{ categoryLabel(item.category) }} · 卖家 {{ item.sellerName }}
        </p>
        <span :class="item.status === 1 ? 'badge badge-warn' : 'badge badge-ok'">
          {{ statusLabel(item.status) }}
        </span>

        <div class="desc card inner">
          <h3>商品说明</h3>
          <p>
            校园二手闲置，卖家 <strong>{{ item.sellerName }}</strong>（{{ item.sellerId }}）发布。
            本平台为课程演示系统：确认购买后将写入 <code>orders</code> 表，并把商品 <code>status</code> 更新为已售。
          </p>
        </div>

        <p v-if="msg" class="ok-msg">{{ msg }}</p>
        <p v-if="err" class="err">{{ err }}</p>

        <div class="actions">
          <button
            v-if="item.status === 0"
            type="button"
            class="btn btn-primary btn-lg"
            :disabled="buying"
            @click="tryBuy"
          >
            立即购买
          </button>
          <button v-else type="button" class="btn btn-ghost btn-lg" disabled>已售出</button>
          <RouterLink to="/mall/items" class="btn btn-ghost btn-lg">继续逛逛</RouterLink>
        </div>
      </div>
    </div>

    <div v-if="showConfirm" class="modal-mask" @click.self="showConfirm = false">
      <div class="modal card">
        <h3>确认购买</h3>
        <p class="muted">商品：{{ item?.itemName }}</p>
        <p class="muted">成交价：¥ {{ Number(item?.price).toFixed(2) }}</p>
        <p class="muted">买家：{{ profile?.userName }}（{{ profile?.userId }}）</p>
        <div class="modal-actions">
          <button type="button" class="btn btn-ghost" @click="showConfirm = false">取消</button>
          <button type="button" class="btn btn-primary" :disabled="buying" @click="confirmBuy">
            {{ buying ? '提交中…' : '确认下单' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.detail-page {
  padding-bottom: 2rem;
}
.back {
  margin-bottom: 0.75rem;
}
.detail {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1.5rem;
  padding: 1.25rem;
  overflow: hidden;
}
@media (max-width: 768px) {
  .detail {
    grid-template-columns: 1fr;
  }
}
.gallery img {
  width: 100%;
  max-height: 420px;
  object-fit: cover;
  border-radius: 10px;
  border: 1px solid var(--border);
  background: #f3f4f6;
}
.info h1 {
  margin: 0 0 0.5rem;
  font-size: 1.35rem;
}
.price {
  font-size: 1.75rem;
  font-weight: 800;
  color: #e11d48;
  margin: 0 0 0.35rem;
}
.meta {
  font-size: 0.88rem;
  margin: 0 0 0.75rem;
}
.inner {
  padding: 1rem;
  margin: 1rem 0;
  background: #f9fafb;
}
.inner h3 {
  margin: 0 0 0.5rem;
  font-size: 0.95rem;
}
.inner p {
  margin: 0;
  line-height: 1.6;
  font-size: 0.9rem;
  color: var(--text-muted);
}
code {
  font-size: 0.85em;
  color: #0d9488;
}
.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  margin-top: 1rem;
}
.btn-lg {
  padding: 0.55rem 1.25rem;
}
.modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.35);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 100;
  padding: 1rem;
}
.modal {
  max-width: 420px;
  width: 100%;
  padding: 1.25rem;
}
.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 0.5rem;
  margin-top: 1rem;
}
</style>
