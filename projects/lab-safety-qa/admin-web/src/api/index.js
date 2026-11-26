import http from './http'

export const authApi = {
  login: (data) => http.post('/auth/login', { ...data, role: 'ADMIN' }),
  logout: () => http.post('/auth/logout'),
  me: () => http.get('/auth/me')
}

export const dashboardApi = {
  get: () => http.get('/op/dashboard')
}

export const categoryApi = {
  tree: (keyword = '') => http.get('/category/tree', { params: { keyword } }),
  create: (data) => http.post('/category', data),
  update: (id, data) => http.put(`/category/${id}`, data),
  remove: (id) => http.delete(`/category/${id}`)
}

export const documentApi = {
  page: (params) => http.get('/doc/page', { params }),
  detail: (id) => http.get(`/doc/${id}`),
  create: (formData) => http.post('/doc', formData),
  update: (id, formData) => http.put(`/doc/${id}`, formData),
  remove: (id) => http.delete(`/doc/${id}`),
  toggle: (id) => http.post(`/doc/${id}/toggle`),
  resync: (id) => http.post(`/doc/${id}/resync`),
  logs: (id) => http.get(`/doc/${id}/sync-logs`)
}

export const opApi = {
  qaPage: (params) => http.get('/op/qa/page', { params }),
  userPage: (params) => http.get('/op/user/page', { params }),
  ragStatus: () => http.get('/op/rag/status'),
  rebuildRag: () => http.post('/op/rag/rebuild')
}
