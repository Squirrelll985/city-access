import axios from 'axios'
import { ElMessage } from 'element-plus'

const http = axios.create({
  baseURL: '/api',
  timeout: 20000
})

/** 清除本地登录信息并回到登录页 */
function clearLogin() {
  localStorage.removeItem('mq_admin_token')
  localStorage.removeItem('mq_admin')
  if (!location.hash.includes('/login')) {
    location.hash = '#/login'
  }
}

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('mq_admin_token')
  if (token) {
    config.headers.token = token
  }
  return config
})

http.interceptors.response.use(
  (res) => {
    const body = res.data
    if (body && body.code === 200) {
      return body
    }
    if (body && body.code === 401) {
      clearLogin()
      ElMessage.warning(body.msg || '登录状态已失效，请重新登录')
      return Promise.reject(body)
    }
    ElMessage.error((body && body.msg) || '操作失败')
    return Promise.reject(body)
  },
  (err) => {
    if (err.response && err.response.status === 401) {
      clearLogin()
      ElMessage.warning('登录状态已失效，请重新登录')
    } else {
      ElMessage.error('网络异常，请稍后重试')
    }
    return Promise.reject(err)
  }
)

/* ---------------- 认证 ---------------- */
export const adminLogin = (data) => http.post('/auth/admin/login', data)

/* ---------------- 数据看板 ---------------- */
export const getOverview = () => http.get('/admin/stat/overview')

/* ---------------- 猫咪档案 ---------------- */
export const getCats = (params) => http.get('/admin/cat/list', { params })
export const saveCat = (data) => http.post('/admin/cat/save', data)
export const deleteCat = (id) => http.delete(`/admin/cat/${id}`)
export const setCatStatus = (id, status) =>
  http.put(`/admin/cat/${id}/status`, null, { params: { status } })

/* ---------------- 猫咪品种 ---------------- */
export const getBreeds = () => http.get('/admin/breed/list')
export const saveBreed = (data) => http.post('/admin/breed/save', data)
export const deleteBreed = (id) => http.delete(`/admin/breed/${id}`)

/* ---------------- 领养申请 ---------------- */
export const getAdoptions = (params) => http.get('/admin/adoption/list', { params })
export const auditAdoption = (id, data) => http.put(`/admin/adoption/${id}/audit`, data)

/* ---------------- 商品分类 ---------------- */
export const getCategories = () => http.get('/admin/category/list')
export const saveCategory = (data) => http.post('/admin/category/save', data)
export const deleteCategory = (id) => http.delete(`/admin/category/${id}`)

/* ---------------- 商品 ---------------- */
export const getProducts = (params) => http.get('/admin/product/list', { params })
export const saveProduct = (data) => http.post('/admin/product/save', data)
export const deleteProduct = (id) => http.delete(`/admin/product/${id}`)
export const setProductStatus = (id, status) =>
  http.put(`/admin/product/${id}/status`, null, { params: { status } })

/* ---------------- 订单 ---------------- */
export const getOrders = (params) => http.get('/admin/order/list', { params })
export const getOrderDetail = (id) => http.get(`/admin/order/detail/${id}`)
export const shipOrder = (id) => http.put(`/admin/order/${id}/ship`)

/* ---------------- 服务项目 ---------------- */
export const getServices = (params) => http.get('/admin/service/list', { params })
export const saveService = (data) => http.post('/admin/service/save', data)
export const deleteService = (id) => http.delete(`/admin/service/${id}`)

/* ---------------- 服务预约 ---------------- */
export const getAppointments = (params) => http.get('/admin/appointment/list', { params })
export const handleAppointment = (id, status) =>
  http.put(`/admin/appointment/${id}/status`, null, { params: { status } })

/* ---------------- 社区动态 ---------------- */
export const getPosts = (params) => http.get('/admin/post/list', { params })
export const setPostStatus = (id, status) =>
  http.put(`/admin/post/${id}/status`, null, { params: { status } })
export const deletePost = (id) => http.delete(`/admin/post/${id}`)
export const getPostComments = (id) => http.get(`/admin/post/${id}/comments`)
export const deleteComment = (id) => http.delete(`/admin/comment/${id}`)

/* ---------------- 平台用户 ---------------- */
export const getUsers = (params) => http.get('/admin/user/list', { params })
export const setUserStatus = (id, status) =>
  http.put(`/admin/user/${id}/status`, null, { params: { status } })

/* ---------------- 轮播图 ---------------- */
export const getBanners = () => http.get('/admin/banner/list')
export const saveBanner = (data) => http.post('/admin/banner/save', data)
export const deleteBanner = (id) => http.delete(`/admin/banner/${id}`)

/* ---------------- 公告 ---------------- */
export const getNotices = () => http.get('/admin/notice/list')
export const saveNotice = (data) => http.post('/admin/notice/save', data)
export const deleteNotice = (id) => http.delete(`/admin/notice/${id}`)

/* ---------------- 留言反馈 ---------------- */
export const getFeedbacks = () => http.get('/admin/feedback/list')
export const replyFeedback = (id, data) => http.put(`/admin/feedback/${id}/reply`, data)

/* ---------------- 管理员账号 ---------------- */
export const getProfile = () => http.get('/admin/profile')
export const changeAdminPassword = (data) => http.put('/admin/profile/password', data)

/* ---------------- 图片上传 ---------------- */
export const uploadImage = (formData) =>
  http.post('/upload/image', formData, { headers: { 'Content-Type': 'multipart/form-data' } })

export default http
