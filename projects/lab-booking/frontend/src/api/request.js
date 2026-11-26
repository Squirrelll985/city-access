import axios from 'axios'
import { ElMessage } from 'element-plus'

const service = axios.create({
  baseURL: '/',
  timeout: 20000
})

// 请求拦截器：注入 token
service.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

let redirecting = false

async function handleUnauthorized() {
  if (redirecting) return
  redirecting = true
  localStorage.removeItem('token')
  localStorage.removeItem('lab_user')
  localStorage.removeItem('lab_menus')
  ElMessage.error('登录状态已失效，请重新登录')
  try {
    const [{ default: router, resetRouter }, { useUserStore }] = await Promise.all([
      import('@/router'),
      import('@/stores/user')
    ])
    // 同步清理 Pinia 中的登录态，避免守卫再次跳回首页
    useUserStore().resetState()
    resetRouter()
    if (router.currentRoute.value.path !== '/login') {
      await router.replace('/login')
    }
  } catch (e) {
    window.location.href = '/login'
  } finally {
    setTimeout(() => {
      redirecting = false
    }, 800)
  }
}

// 响应拦截器：统一解包 { code, message, data }
service.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res instanceof Blob) return res
    // 非标准响应体直接返回
    if (!res || typeof res !== 'object' || !('code' in res)) {
      return res
    }
    if (res.code === 200) {
      return res.data
    }
    if (res.code === 401) {
      handleUnauthorized()
      return Promise.reject(new Error(res.message || '登录已失效'))
    }
    if (!response.config?.silent) {
      ElMessage.error(res.message || '请求失败')
    }
    return Promise.reject(new Error(res.message || '请求失败'))
  },
  (error) => {
    const status = error.response?.status
    const message = error.response?.data?.message
    if (status === 401) {
      handleUnauthorized()
      return Promise.reject(error)
    }
    if (error.config?.silent) {
      return Promise.reject(error)
    }
    if (status === 403) {
      ElMessage.error(message || '没有操作权限')
    } else if (status === 404) {
      ElMessage.error(message || '接口不存在，请确认后端服务已启动')
    } else if (error.code === 'ECONNABORTED') {
      ElMessage.error('请求超时，请稍后重试')
    } else if (!error.response) {
      ElMessage.error('网络异常，无法连接后端服务（http://localhost:8080）')
    } else {
      ElMessage.error(message || '服务异常，请稍后重试')
    }
    return Promise.reject(error)
  }
)

function salientErrorShown() {
  return false
}

export default service
