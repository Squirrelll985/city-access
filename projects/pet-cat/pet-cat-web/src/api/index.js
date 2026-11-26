import axios from 'axios'
import { ElMessage } from 'element-plus'

const http = axios.create({
  baseURL: '/api',
  timeout: 15000
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('mq_token')
  if (token) {
    config.headers.token = token
  }
  return config
})

http.interceptors.response.use(
  (res) => {
    const body = res.data
    if (body.code === 200) {
      return body
    }
    if (body.code === 401) {
      localStorage.removeItem('mq_token')
      localStorage.removeItem('mq_user')
      ElMessage.warning(body.msg || '请先登录')
      if (!location.hash.includes('/login')) {
        location.hash = '#/login'
      }
      return Promise.reject(body)
    }
    ElMessage.error(body.msg || '操作失败')
    return Promise.reject(body)
  },
  (err) => {
    ElMessage.error('网络异常，请稍后重试')
    return Promise.reject(err)
  }
)

/* ---------------- 公共 ---------------- */
export const getHome = () => http.get('/home/index')
export const getNotices = (params) => http.get('/notice/list', { params })
export const getNoticeDetail = (id) => http.get(`/notice/detail/${id}`)

/* ---------------- 猫咪 ---------------- */
export const getBreeds = () => http.get('/cat/breed/list')
export const getCats = (params) => http.get('/cat/list', { params })
export const getCatDetail = (id) => http.get(`/cat/detail/${id}`)
export const applyAdoption = (data) => http.post('/adoption/apply', data)
export const getMyAdoptions = (params) => http.get('/adoption/my', { params })
export const cancelAdoption = (id) => http.put(`/adoption/${id}/cancel`)

/* ---------------- 商品 ---------------- */
export const getCategories = () => http.get('/product/category/list')
export const getProducts = (params) => http.get('/product/list', { params })
export const getProductDetail = (id) => http.get(`/product/detail/${id}`)

/* ---------------- 服务 ---------------- */
export const getServices = (params) => http.get('/service/list', { params })
export const getServiceDetail = (id) => http.get(`/service/detail/${id}`)
export const createAppointment = (data) => http.post('/appointment/create', data)
export const getMyAppointments = (params) => http.get('/appointment/my', { params })
export const cancelAppointment = (id) => http.put(`/appointment/${id}/cancel`)

/* ---------------- 社区 ---------------- */
export const getPosts = (params) => http.get('/post/list', { params })
export const getPostDetail = (id) => http.get(`/post/detail/${id}`)
export const addPost = (data) => http.post('/post/add', data)
export const getMyPosts = (params) => http.get('/post/my', { params })
export const deletePost = (id) => http.delete(`/post/${id}`)
export const likePost = (id) => http.post(`/post/like/${id}`)
export const commentPost = (data) => http.post('/post/comment', data)

/* ---------------- 用户 ---------------- */
export const login = (data) => http.post('/auth/login', data)
export const register = (data) => http.post('/auth/register', data)
export const getUserInfo = () => http.get('/user/info')
export const updateUserInfo = (data) => http.put('/user/info', data)
export const updatePassword = (data) => http.put('/user/password', data)
export const getAddressList = () => http.get('/user/address/list')
export const saveAddress = (data) => http.post('/user/address/save', data)
export const deleteAddress = (id) => http.delete(`/user/address/${id}`)
export const toggleCollect = (data) => http.post('/user/collect/toggle', data)
export const getCollectList = (targetType) => http.get('/user/collect/list', { params: { targetType } })
export const uploadImage = (formData) =>
  http.post('/upload/image', formData, { headers: { 'Content-Type': 'multipart/form-data' } })

/* ---------------- 购物车与订单 ---------------- */
export const getCart = () => http.get('/cart/list')
export const addCart = (data) => http.post('/cart/add', data)
export const updateCart = (id, quantity) => http.put(`/cart/${id}`, { quantity })
export const deleteCart = (id) => http.delete(`/cart/${id}`)
export const clearCart = () => http.delete('/cart/clear')
export const getCartCount = () => http.get('/cart/count')
export const createOrder = (data) => http.post('/order/create', data)
export const getOrders = (params) => http.get('/order/list', { params })
export const getOrderDetail = (id) => http.get(`/order/detail/${id}`)
export const payOrder = (id) => http.put(`/order/${id}/pay`)
export const cancelOrder = (id) => http.put(`/order/${id}/cancel`)
export const confirmOrder = (id) => http.put(`/order/${id}/confirm`)

export default http
