import axios from 'axios'

const api = axios.create({ baseURL: '/api', timeout: 15000 })
api.interceptors.request.use(config => {
  const token = localStorage.getItem('campus_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})
api.interceptors.response.use(response => response.data?.data ?? response.data, error => {
  if (error.response?.status === 401) {
    localStorage.removeItem('campus_token')
    localStorage.removeItem('campus_user')
    if (location.pathname !== '/login') location.href = '/login'
  }
  return Promise.reject(error)
})

export const rowsOf = result => Array.isArray(result) ? result : (result?.records || result?.items || result?.content || [])
export const messageOf = (error, fallback = '操作失败，请稍后重试') => error?.response?.data?.message || error?.message || fallback
export const today = () => new Date().toISOString().slice(0, 10)
export default api
