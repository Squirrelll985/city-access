import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'

const request = axios.create({
  baseURL: '/api',
  timeout: 15000
})

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('smv_token')
  if (token) {
    config.headers.Authorization = 'Bearer ' + token
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res.code === 200) {
      return res
    }
    if (res.code === 401) {
      localStorage.removeItem('smv_token')
      localStorage.removeItem('smv_user')
      ElMessage.error(res.message || '请重新登录')
      router.push('/login')
      return Promise.reject(res)
    }
    ElMessage.error(res.message || '请求失败')
    return Promise.reject(res)
  },
  (error) => {
    const msg = error.response ? '服务异常（' + error.response.status + '）' : '网络连接失败'
    ElMessage.error(msg)
    return Promise.reject(error)
  }
)

export default request
