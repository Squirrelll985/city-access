import axios from 'axios'
import { ElMessage } from 'element-plus'
import { clearAuth, token } from '../store/user'

const service = axios.create({
  baseURL: '/api',
  timeout: 15000
})

service.interceptors.request.use((config) => {
  if (token.value) {
    config.headers.Authorization = `Bearer ${token.value}`
  }
  return config
})

/** 登录失效：清空本地状态并回到登录页 */
function handleUnauthorized(message) {
  clearAuth()
  ElMessage.error(message || '登录已失效，请重新登录')
  import('../router').then((m) => m.default.push('/login'))
}

service.interceptors.response.use(
  (response) => {
    // 文件下载（Word / Excel）直接返回二进制
    if (response.config?.responseType === 'blob') {
      return response.data
    }
    const res = response.data
    if (res.code === 200) {
      return res
    }
    if (res.code === 401) {
      handleUnauthorized(res.message)
    } else {
      ElMessage.error(res.message || '请求失败')
    }
    return Promise.reject(new Error(res.message || '请求失败'))
  },
  (error) => {
    const status = error.response?.status
    const message = error.response?.data?.message
    if (status === 401) {
      handleUnauthorized(message)
    } else if (status === 403) {
      ElMessage.error(message || '当前账号没有该操作权限')
    } else if (error.code === 'ECONNABORTED') {
      ElMessage.error('请求超时，请检查后端服务是否启动')
    } else {
      ElMessage.error(message || '系统暂时繁忙，请稍后重试')
    }
    return Promise.reject(error)
  }
)

export default service
