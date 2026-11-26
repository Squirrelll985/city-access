import http from './http'

export const authApi = {
  login: (data) => http.post('/api/auth/login', data),
  register: (data) => http.post('/api/auth/register', data),
  me: () => http.get('/api/auth/me'),
  updateProfile: (data) => http.put('/api/auth/profile', data),
  changePassword: (data) => http.put('/api/auth/password', data)
}

export const productApi = {
  page: (params) => http.get('/api/products', { params }),
  hot: (limit = 6) => http.get('/api/products/hot', { params: { limit } }),
  detail: (id) => http.get(`/api/products/${id}`),
  adminPage: (params) => http.get('/api/admin/products', { params }),
  save: (data) => http.post('/api/admin/products', data),
  update: (id, data) => http.put(`/api/admin/products/${id}`, data),
  changeStatus: (id, status) => http.put(`/api/admin/products/${id}/status`, null, { params: { status } }),
  remove: (id) => http.delete(`/api/admin/products/${id}`)
}

export const categoryApi = {
  tree: () => http.get('/api/categories'),
  adminTree: () => http.get('/api/admin/categories'),
  save: (data) => http.post('/api/admin/categories', data),
  update: (id, data) => http.put(`/api/admin/categories/${id}`, data),
  remove: (id) => http.delete(`/api/admin/categories/${id}`)
}

export const cartApi = {
  list: () => http.get('/api/cart'),
  count: () => http.get('/api/cart/count'),
  add: (data) => http.post('/api/cart', data),
  update: (id, data) => http.put(`/api/cart/${id}`, data),
  remove: (ids) => http.delete('/api/cart', { params: { ids: ids.join(',') } }),
  checkAll: (checked) => http.put('/api/cart/check-all', null, { params: { checked } })
}

export const addressApi = {
  list: () => http.get('/api/addresses'),
  save: (data) => http.post('/api/addresses', data),
  update: (id, data) => http.put(`/api/addresses/${id}`, data),
  remove: (id) => http.delete(`/api/addresses/${id}`),
  setDefault: (id) => http.put(`/api/addresses/${id}/default`)
}

export const orderApi = {
  create: (data) => http.post('/api/orders', data),
  my: (params) => http.get('/api/orders/my', { params }),
  detail: (id) => http.get(`/api/orders/${id}`),
  pay: (id) => http.put(`/api/orders/${id}/pay`),
  confirm: (id) => http.put(`/api/orders/${id}/confirm`),
  cancel: (id) => http.put(`/api/orders/${id}/cancel`),
  adminPage: (params) => http.get('/api/admin/orders', { params }),
  adminDetail: (id) => http.get(`/api/admin/orders/${id}`),
  ship: (id, trackingNo) => http.put(`/api/admin/orders/${id}/ship`, { trackingNo }),
  adminCancel: (id) => http.put(`/api/admin/orders/${id}/cancel`)
}

export const couponApi = {
  list: () => http.get('/api/coupons'),
  my: () => http.get('/api/coupons/my'),
  available: (total) => http.get('/api/coupons/available', { params: { total } }),
  receive: (id) => http.post(`/api/coupons/${id}/receive`),
  adminPage: (params) => http.get('/api/admin/coupons', { params }),
  save: (data) => http.post('/api/admin/coupons', data),
  update: (id, data) => http.put(`/api/admin/coupons/${id}`, data),
  remove: (id) => http.delete(`/api/admin/coupons/${id}`)
}

export const bannerApi = {
  list: () => http.get('/api/banners'),
  adminList: () => http.get('/api/admin/banners'),
  save: (data) => http.post('/api/admin/banners', data),
  update: (id, data) => http.put(`/api/admin/banners/${id}`, data),
  remove: (id) => http.delete(`/api/admin/banners/${id}`)
}

export const noticeApi = {
  list: () => http.get('/api/notices'),
  adminList: () => http.get('/api/admin/notices'),
  save: (data) => http.post('/api/admin/notices', data),
  update: (id, data) => http.put(`/api/admin/notices/${id}`, data),
  remove: (id) => http.delete(`/api/admin/notices/${id}`)
}

export const userApi = {
  page: (params) => http.get('/api/admin/users', { params }),
  setStatus: (id, status) => http.put(`/api/admin/users/${id}/status`, null, { params: { status } }),
  setRole: (id, role) => http.put(`/api/admin/users/${id}/role`, null, { params: { role } }),
  resetPassword: (id) => http.put(`/api/admin/users/${id}/reset-password`)
}

export const statsApi = {
  dashboard: () => http.get('/api/admin/stats/dashboard')
}

export const uploadApi = {
  upload: (file) => {
    const form = new FormData()
    form.append('file', file)
    return http.post('/api/upload', form)
  }
}
