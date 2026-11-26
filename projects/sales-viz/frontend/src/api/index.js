import request from './request'

// ============ 认证 ============
export const login = (data) => request.post('/auth/login', data)
export const register = (data) => request.post('/auth/register', data)

// ============ 用户端 ============
export const getHome = () => request.get('/portal/home/index')
export const getCategories = () => request.get('/portal/category/list')
export const getProductPage = (params) => request.get('/portal/product/page', { params })
export const getProductDetail = (id) => request.get('/portal/product/' + id)
export const getRecommend = (limit = 6) => request.get('/portal/product/recommend', { params: { limit } })
export const getNotices = () => request.get('/portal/notice/list')

export const getCartList = () => request.get('/portal/cart/list')
export const addCart = (data) => request.post('/portal/cart/add', data)
export const updateCart = (data) => request.put('/portal/cart/update', data)
export const removeCart = (id) => request.delete('/portal/cart/' + id)
export const clearCart = () => request.delete('/portal/cart/clear')
export const getCartCount = () => request.get('/portal/cart/count')

export const createOrder = (data) => request.post('/portal/order/create', data)
export const getMyOrders = (params) => request.get('/portal/order/page', { params })
export const getOrderDetail = (id) => request.get('/portal/order/' + id)
export const payOrder = (id, payType) =>
  request.post('/portal/order/pay/' + id, null, { params: { payType } })
export const cancelOrder = (id) => request.post('/portal/order/cancel/' + id)
export const confirmOrder = (id) => request.post('/portal/order/confirm/' + id)
export const getOrderCount = () => request.get('/portal/order/count')

export const getUserInfo = () => request.get('/portal/user/info')
export const updateUserInfo = (data) => request.put('/portal/user/info', data)
export const changePassword = (data) => request.put('/portal/user/password', data)

// ============ 管理员端 ============
export const getDashboard = () => request.get('/admin/stats/dashboard')
export const getOverview = () => request.get('/admin/stats/overview')
export const getSalesTrend = (days = 30) => request.get('/admin/stats/salesTrend', { params: { days } })
export const getCategorySales = () => request.get('/admin/stats/categorySales')
export const getTopProducts = (limit = 8) => request.get('/admin/stats/topProducts', { params: { limit } })
export const getOrderStatus = () => request.get('/admin/stats/orderStatus')
export const getPayType = () => request.get('/admin/stats/payType')
export const getHourly = () => request.get('/admin/stats/hourly')
export const getMemberGrowth = (months = 6) => request.get('/admin/stats/memberGrowth', { params: { months } })
export const getStockWarn = (limit = 8) => request.get('/admin/stats/stockWarn', { params: { limit } })

export const getMemberPage = (params) => request.get('/admin/user/page', { params })
export const saveMember = (data) => request.post('/admin/user/save', data)
export const setMemberStatus = (id, status) =>
  request.put('/admin/user/status/' + id, null, { params: { status } })
export const resetMemberPassword = (id, password = '123456') =>
  request.put('/admin/user/reset/' + id, null, { params: { password } })
export const deleteMember = (id) => request.delete('/admin/user/' + id)

export const getCategoryList = () => request.get('/admin/category/list')
export const saveCategory = (data) => request.post('/admin/category/save', data)
export const deleteCategory = (id) => request.delete('/admin/category/' + id)

export const getAdminProductPage = (params) => request.get('/admin/product/page', { params })
export const saveProduct = (data) => request.post('/admin/product/save', data)
export const setProductStatus = (id, status) =>
  request.put('/admin/product/status/' + id, null, { params: { status } })
export const adjustStock = (id, quantity, type, remark) =>
  request.put('/admin/product/stock/' + id, null, { params: { quantity, type, remark } })

export const getAdminOrderPage = (params) => request.get('/admin/order/page', { params })
export const getAdminOrderDetail = (id) => request.get('/admin/order/' + id)
export const deliverOrder = (id) => request.put('/admin/order/deliver/' + id)
export const adminCancelOrder = (id, reason) =>
  request.put('/admin/order/cancel/' + id, null, { params: { reason } })

export const getNoticePage = (params) => request.get('/admin/notice/page', { params })
export const saveNotice = (data) => request.post('/admin/notice/save', data)
export const publishNotice = (id) => request.put('/admin/notice/publish/' + id)
export const deleteNotice = (id) => request.delete('/admin/notice/' + id)

export const getStockLogPage = (params) => request.get('/admin/stock/log/page', { params })
