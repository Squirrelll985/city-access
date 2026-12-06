import axios from 'axios'
import { useAuth } from './auth.js'

const client = axios.create({
  baseURL: '/api',
  timeout: 20000,
})

client.interceptors.request.use((config) => {
  const { token } = useAuth()
  if (token.value) {
    config.headers.Authorization = `Bearer ${token.value}`
  }
  return config
})

export async function login(payload) {
  const { data } = await client.post('/auth/login', payload)
  return data
}

export async function logout() {
  await client.post('/auth/logout')
}

export async function me() {
  const { data } = await client.get('/auth/me')
  return data
}

export async function getUsers() {
  const { data } = await client.get('/users')
  return data
}

export async function getItem(itemId) {
  const { data } = await client.get(`/items/${encodeURIComponent(itemId)}`)
  return data
}

export async function getItems() {
  const { data } = await client.get('/items')
  return data
}

export async function getMyOrders() {
  const { data } = await client.get('/orders/my')
  return data
}

export async function getOrders() {
  const { data } = await client.get('/orders')
  return data
}

export async function getAnnouncements() {
  const { data } = await client.get('/announcements')
  return data
}

export async function merchantDashboard(params) {
  const { data } = await client.get('/merchant/dashboard', { params })
  return data
}

export async function merchantItems(params) {
  const { data } = await client.get('/merchant/my-items', { params })
  return data
}

export async function merchantSales(params) {
  const { data } = await client.get('/merchant/my-sales', { params })
  return data
}

export async function adminDashboard() {
  const { data } = await client.get('/admin/dashboard')
  return data
}

export async function adminBulletins() {
  const { data } = await client.get('/admin/bulletins')
  return data
}

export async function adminAddBulletin(payload) {
  const { data } = await client.post('/admin/bulletins', payload)
  return data
}

export async function adminDeleteBulletin(id) {
  await client.delete(`/admin/bulletins/${encodeURIComponent(id)}`)
}

export async function uploadMerchantItemImage(itemId, file) {
  const form = new FormData()
  form.append('file', file)
  const { data } = await client.post(`/merchant/items/${encodeURIComponent(itemId)}/image`, form)
  return data
}

export async function removeMerchantItemImage(itemId) {
  const { data } = await client.delete(`/merchant/items/${encodeURIComponent(itemId)}/image`)
  return data
}

export async function uploadItemImage(itemId, file) {
  const form = new FormData()
  form.append('file', file)
  // 勿手动设置 Content-Type，否则缺少 boundary，后端收不到文件
  const { data } = await client.post(`/admin/items/${encodeURIComponent(itemId)}/image`, form)
  return data
}

export async function removeItemImage(itemId) {
  const { data } = await client.delete(`/admin/items/${encodeURIComponent(itemId)}/image`)
  return data
}

export async function createItem(payload) {
  const { data } = await client.post('/items', payload)
  return data
}

export async function updateItemPrice(itemId, value) {
  const { data } = await client.patch(`/items/${encodeURIComponent(itemId)}/price`, null, {
    params: { value },
  })
  return data
}

export async function deleteItem(itemId) {
  await client.delete(`/items/${encodeURIComponent(itemId)}`)
}

export async function getQuery(path) {
  const { data } = await client.get(path)
  return data
}

export async function purchase(payload) {
  const { data } = await client.post('/purchase', payload)
  return data
}

export function formatErr(e) {
  return e?.response?.data?.error || e?.message || '请求失败'
}
