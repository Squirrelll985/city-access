import axios from 'axios'
import { session, clearSession } from './store'

const api = axios.create({
  baseURL: '/api',
  timeout: 15000,
})

api.interceptors.request.use((config) => {
  if (session.token) {
    config.headers.Authorization = `Bearer ${session.token}`
  }
  return config
})

api.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code !== 0) {
        const error = new Error(body.message || '请求失败')
        error.code = body.code
        return Promise.reject(error)
      }
      return body.data
    }
    return body
  },
  (error) => {
    const status = error.response && error.response.status
    const body = error.response && error.response.data
    if (status === 401) {
      clearSession()
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
      return Promise.reject(new Error('登录状态已失效，请重新登录'))
    }
    const message = (body && body.message)
      || (status === 403 ? '没有操作权限' : '网络异常，请稍后再试')
    return Promise.reject(new Error(message))
  }
)

export const login = (username, password) => api.post('/auth/login', { username, password })
export const register = (username, password, phone) => api.post('/auth/register', { username, password, phone })
export const getProfile = () => api.get('/auth/profile')

export const getServices = () => api.get('/services')
export const recommendProviders = (category, area) => api.get('/providers/recommend', { params: { category, area } })

export const getOrders = (status) => api.get('/orders', { params: { status: status || undefined } })
export const getOrder = (id) => api.get(`/orders/${id}`)
export const createOrder = (order) => api.post('/orders', order)
export const cancelOrder = (id) => api.post(`/orders/${id}/cancel`)
export const updateOrderStatus = (id, status) => api.put(`/orders/${id}/status`, null, { params: { status } })
export const createReview = (review) => api.post('/reviews', review)
export const getReview = (orderId) => api.get(`/reviews/order/${orderId}`)

export const adminListProviders = (params) => api.get('/admin/providers', { params })
export const adminCreateProvider = (provider) => api.post('/admin/providers', provider)
export const adminUpdateProvider = (id, provider) => api.put(`/admin/providers/${id}`, provider)
export const adminToggleProvider = (id, available) => api.patch(`/admin/providers/${id}/availability`, null, { params: { available } })
export const adminDeleteProvider = (id) => api.delete(`/admin/providers/${id}`)

export const adminListOrders = (params) => api.get('/admin/orders', { params })
export const adminUpdateOrderStatus = (id, status) => api.put(`/admin/orders/${id}/status`, null, { params: { status } })

export default api
