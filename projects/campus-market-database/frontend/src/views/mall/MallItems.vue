<script setup>
import { onMounted, ref, watch, computed, nextTick } from 'vue'
import { useRoute, useRouter, RouterLink } from 'vue-router'
import * as api from '../../api.js'
import { useAuth } from '../../auth.js'
import { categoryLabel, statusLabel } from '../../utils.js'
import { itemImageSrc, onItemImageError } from '../../utils/itemImage.js'

const route = useRoute()
const router = useRouter()
const { profile, isLoggedIn } = useAuth()

const items = ref([])
const err = ref('')
const msg = ref('')
const buyItem = ref(null)
const loading = ref(true)
const buying = ref(false)

const filtered = computed(() => {
  let list = items.value
  const q = (route.query.q || '').toString().toLowerCase()
  const cat = (route.query.cat || '').toString()
  if (cat) list = list.filter((i) => i.category === cat)
  if (q) list = list.filter((i) => i.itemName.toLowerCase().includes(q) || i.itemId.toLowerCase().includes(q))
  return list
})

async function load() {
  loading.value = true
  try {
    items.value = await api.getItems()
    await nextTick()
    scrollToFocus()
  } catch (e) {
    err.value = api.formatErr(e)
  } finally {
    loading.value = false
  }
}

function scrollToFocus() {
  const focus = route.query.focus
  if (!focus) return
  const el = document.getElementById(`item-${focus}`)
  if (el) {
    el.scrollIntoView({ behavior: 'smooth', block: 'center' })
    el.classList.add('highlight')
    setTimeout(() => el.classList.remove('highlight'), 2500)
  }
}

onMounted(load)
watch(() => route.query.focus, () => nextTick(scrollToFocus))

function imgUrl(it) {
  return itemImageSrc(it, 400, 260)
}

function goDetail(it) {
  router.push(`/mall/items/${it.itemId}`)
}

function openBuy(it, e) {
  e?.stopPropagation()
  err.value = ''
  msg.value = ''
  if (!isLoggedIn.value) {
    router.push({ path: '/login', query: { redirect: `/mall/items/${it.itemId}` } })
    return
  }
  if (profile.value?.role === 'MERCHANT') {
    err.value = '商家账号不能购买，请使用用户 u003 登录'
    return
  }
  if (profile.value?.role !== 'USER' && profile.value?.role !== 'ADMIN') {
    err.value = '请使用普通用户身份登录后再购买'
    return
  }
  buyItem.value = it
}

async function doBuy(it) {
  buying.value = true
  err.value = ''
  try {
    const order = await api.purchase({ itemId: it.itemId })
    buyItem.value = null
    router.push({ path: '/mall/orders', query: { highlight: order.orderId } })
  } catch (e) {
    err.value = api.formatErr(e)
  } finally {
    buying.value = false
  }
}
</script>

<template>
  <div class="mall-items">
    <h2 class="title">商品列表</h2>
    <p v-if="msg" class="ok-msg">{{ msg }}</p>
    <p v-if="err" class="err">{{ err }}</p>
    <div v-if="loading" class="muted">加载中…</div>
    <div v-else-if="!filtered.length" class="empty card">
      <p>没有找到匹配的商品</p>
      <RouterLink to="/mall/items" class="btn btn-primary btn-sm">查看全部</RouterLink>
    </div>
    <div v-else class="grid">
      <div
        v-for="it in filtered"
        :key="it.itemId"
        class="pcard card clickable"
        :id="'item-' + it.itemId"
        @click="goDetail(it)"
      >
        <div class="ph">
          <img :src="imgUrl(it)" :alt="it.itemName" loading="lazy" @error="onItemImageError($event, it, 400, 260)" />
          <span class="price">¥ {{ Number(it.price).toFixed(0) }}</span>
        </div>
        <div class="pb">
          <div class="t">{{ it.itemName }}</div>
          <div class="muted s">{{ categoryLabel(it.category) }} · {{ it.sellerName }}</div>
          <span :class="it.status === 1 ? 'badge badge-warn' : 'badge badge-ok'">{{ statusLabel(it.status) }}</span>
          <div class="actions" @click.stop>
            <button
              v-if="it.status === 0"
              type="button"
              class="btn btn-primary btn-sm"
              @click="openBuy(it, $event)"
            >
              立即购买
            </button>
            <button type="button" class="btn btn-ghost btn-sm" @click="goDetail(it)">查看详情</button>
          </div>
        </div>
      </div>
    </div>

    <div v-if="buyItem" class="modal-mask" @click.self="buyItem = null">
      <div class="modal card">
        <h3>确认购买</h3>
        <p class="muted">商品：{{ buyItem.itemName }}，价格 ¥{{ Number(buyItem.price).toFixed(2) }}</p>
        <p class="muted">买家：{{ profile?.userName }}（{{ profile?.userId }}）</p>
        <div class="modal-actions">
          <button type="button" class="btn btn-ghost" @click="buyItem = null">取消</button>
          <button type="button" class="btn btn-primary" :disabled="buying" @click="doBuy(buyItem)">
            {{ buying ? '提交中…' : '确认' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.title {
  margin: 0 0 1rem;
  font-size: 1.15rem;
}
.empty {
  text-align: center;
  padding: 2rem;
}
.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 1rem;
}
.pcard {
  padding: 0;
  overflow: hidden;
}
.clickable {
  cursor: pointer;
  transition: transform 0.15s ease, box-shadow 0.15s ease;
}
.clickable:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 28px rgba(15, 23, 42, 0.1);
}
.pcard.highlight {
  box-shadow: 0 0 0 2px #0d9488;
}
.ph {
  position: relative;
}
.ph img {
  width: 100%;
  height: 150px;
  object-fit: cover;
}
.price {
  position: absolute;
  top: 8px;
  right: 8px;
  background: #e11d48;
  color: #fff;
  font-size: 0.78rem;
  font-weight: 700;
  padding: 0.2rem 0.45rem;
  border-radius: 6px;
}
.pb {
  padding: 0.65rem 0.75rem 0.85rem;
}
.t {
  font-weight: 600;
}
.s {
  font-size: 0.8rem;
  margin: 0.3rem 0 0.45rem;
}
.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.35rem;
  margin-top: 0.5rem;
}
.btn-sm {
  font-size: 0.78rem;
  padding: 0.35rem 0.65rem;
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
  max-width: 400px;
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
