import axios from 'axios'
import { ElMessage } from 'element-plus'
import { clearAuthStorage, getToken } from '@/utils/storage'

const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE || '/api/v1',
  timeout: 15000
})

let handlingUnauthorized = false
let unauthorizedHandler = null

/**
 * 由 main.js 注册：收到 401 后跳转登录页（保留当前地址作为 redirect）
 */
export function setUnauthorizedHandler(handler) {
  unauthorizedHandler = typeof handler === 'function' ? handler : null
}

function isAuthEntry(url = '') {
  return /\/auth\/(login|register)/.test(url)
}

async function handleUnauthorized(message) {
  if (!handlingUnauthorized) {
    ElMessage.warning(message || '登录状态已失效，请重新登录')
  }
  clearAuthStorage()
  window.dispatchEvent(new CustomEvent('auth-expired'))
  if (handlingUnauthorized) return

  handlingUnauthorized = true
  try {
    if (unauthorizedHandler) {
      await unauthorizedHandler()
    } else {
      window.location.href = '/login'
    }
  } catch (error) {
    window.location.href = '/login'
  } finally {
    window.setTimeout(() => {
      handlingUnauthorized = false
    }, 800)
  }
}

service.interceptors.request.use(
  (config) => {
    const token = getToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

service.interceptors.response.use(
  (response) => {
    const { config } = response
    const payload = response.data

    if (config.responseType === 'blob' || config.responseType === 'arraybuffer') {
      return payload
    }

    // 统一响应结构：{ code, message, data, timestamp }
    if (payload && typeof payload === 'object' && Object.prototype.hasOwnProperty.call(payload, 'code')) {
      if (payload.code === 200) {
        return payload.data
      }
      const message = payload.message || '请求失败'
      if (payload.code === 401 && !isAuthEntry(config.url)) {
        handleUnauthorized(message)
      } else if (!config.silent) {
        ElMessage.error(message)
      }
      const error = new Error(message)
      error.code = payload.code
      return Promise.reject(error)
    }

    return payload
  },
  (error) => {
    const { response, config } = error

    if (response) {
      const status = response.status
      const data = response.data || {}
      if (status === 401 && !isAuthEntry(config?.url)) {
        handleUnauthorized(data.message)
        return Promise.reject(error)
      }
      let message = data.message
      if (!message) {
        if (status === 401) message = '用户名或密码错误'
        else if (status === 403) message = '没有权限执行该操作'
        else if (status === 404) message = '请求的资源不存在'
        else if (status === 500) message = '服务器开小差了，请稍后重试'
        else message = `请求失败（${status}）`
      }
      if (!config?.silent) ElMessage.error(message)
      return Promise.reject(error)
    }

    let message = '网络异常，请稍后重试'
    if (error.code === 'ECONNABORTED') {
      message = '请求超时，请稍后重试'
    } else if (error.message === 'Network Error') {
      message = '无法连接服务器，请确认后端服务已启动'
    }
    if (!config?.silent) ElMessage.error(message)
    return Promise.reject(error)
  }
)

export default service
