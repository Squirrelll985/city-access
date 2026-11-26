import axios from 'axios'

const http = axios.create({ timeout: 15000 })

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

function redirectLogin() {
  localStorage.removeItem('token')
  localStorage.removeItem('user')
  const path = window.location.pathname
  if (path === '/login' || path === '/admin/login') return
  window.location.replace(path.startsWith('/admin') ? '/admin/login' : '/login')
}

http.interceptors.response.use(
  (response) => {
    const data = response.data
    if (data && typeof data === 'object' && 'code' in data) {
      if (data.code === 200) return data.data
      if (data.code === 401) {
        redirectLogin()
        return Promise.reject(new Error(data.msg || '登录已过期'))
      }
      return Promise.reject(new Error(data.msg || '请求失败'))
    }
    return data
  },
  (error) => {
    if (error.response && error.response.status === 401) {
      redirectLogin()
      return Promise.reject(new Error('登录已过期'))
    }
    const msg = error.response?.data?.msg || error.message || '网络异常，请稍后重试'
    return Promise.reject(new Error(msg))
  }
)

export default http
