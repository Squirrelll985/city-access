import http from './http'

export const authApi = {
  login: (data) => http.post('/auth/login', data),
  register: (data) => http.post('/auth/register', data),
  me: () => http.get('/auth/me'),
  changePassword: (data) => http.post('/auth/password', data),
  updateProfile: (data) => http.put('/auth/profile', data),
  logout: () => http.post('/auth/logout')
}

export const dashboardApi = {
  overview: () => http.get('/dashboard/overview')
}

export const studentApi = {
  page: (params) => http.get('/students', { params }),
  detail: (id) => http.get(`/students/${id}`),
  create: (data) => http.post('/students', data),
  update: (id, data) => http.put(`/students/${id}`, data),
  remove: (id) => http.delete(`/students/${id}`),
  batchDelete: (ids) => http.post('/students/batch-delete', { ids }),
  majors: () => http.get('/students/majors'),
  exportExcel: (params) => http.get('/students/export', { params, responseType: 'blob' }),
  template: () => http.get('/students/template', { responseType: 'blob' }),
  importExcel: (file) => {
    const form = new FormData()
    form.append('file', file)
    return http.post('/students/import', form, { headers: { 'Content-Type': 'multipart/form-data' } })
  }
}

export const classApi = {
  list: (keyword = '') => http.get('/classes', { params: { keyword } }),
  detail: (id) => http.get(`/classes/${id}`),
  create: (data) => http.post('/classes', data),
  update: (id, data) => http.put(`/classes/${id}`, data),
  remove: (id) => http.delete(`/classes/${id}`)
}

export const courseApi = {
  list: (params = {}) => http.get('/courses', { params }),
  semesters: () => http.get('/courses/semesters'),
  detail: (id) => http.get(`/courses/${id}`),
  create: (data) => http.post('/courses', data),
  update: (id, data) => http.put(`/courses/${id}`, data),
  remove: (id) => http.delete(`/courses/${id}`)
}

export const scoreApi = {
  page: (params) => http.get('/scores', { params }),
  save: (data) => http.post('/scores', data),
  update: (id, data) => http.put(`/scores/${id}`, data),
  remove: (id) => http.delete(`/scores/${id}`),
  batchDelete: (ids) => http.post('/scores/batch-delete', { ids }),
  stats: (courseId) => http.get('/scores/stats', { params: { courseId } }),
  ranking: (params) => http.get('/scores/ranking', { params }),
  exportExcel: (params) => http.get('/scores/export', { params, responseType: 'blob' })
}

export const logApi = {
  page: (params) => http.get('/logs', { params }),
  modules: () => http.get('/logs/modules'),
  remove: (id) => http.delete(`/logs/${id}`),
  clear: () => http.delete('/logs')
}
