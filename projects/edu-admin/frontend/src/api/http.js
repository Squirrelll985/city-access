import axios from 'axios'
import { ElMessage } from 'element-plus'
import { clearAuth, getToken } from '../store/auth'

const http = axios.create({
  baseURL: '/api',
  timeout: 15000
})

http.interceptors.request.use((config) => {
  const token = getToken()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

http.interceptors.response.use(
  (response) => {
    if (response.config.responseType === 'blob') return response
    const body = response.data
    if (body && body.success === false) {
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return body
  },
  (error) => {
    const status = error.response?.status
    const message = error.response?.data?.message
    if (status === 401) {
      clearAuth()
      if (!window.location.pathname.endsWith('/login')) {
        window.location.href = '/login'
      }
    }
    ElMessage.error(message || (status ? `请求失败（${status}）` : '无法连接服务，请确认后端已启动'))
    return Promise.reject(error)
  }
)

export default http
