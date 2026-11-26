import axios from 'axios'
import { ElMessage } from 'element-plus'
const api = axios.create({ baseURL: '/api', timeout: 15000 })
api.interceptors.request.use(config => { const token = localStorage.getItem('campus_token'); if (token) config.headers.Authorization = `Bearer ${token}`; return config })
api.interceptors.response.use(response => { const body = response.data; if (body && body.code !== 0) return Promise.reject(new Error(body.message || '请求失败')); return body?.data }, error => { if (error.response?.status === 401) { localStorage.removeItem('campus_token'); localStorage.removeItem('campus_user'); if (location.pathname !== '/login') location.href = '/login' } ElMessage.error(error.response?.data?.message || error.message || '网络请求失败'); return Promise.reject(error) })
export default api
