import http from './http'

export const portalApi = {
  home: () => http.get('/portal/home'),
  categoryDocs: (id, page = 1, size = 10) => http.get(`/portal/categories/${id}/documents`, { params: { page, size } }),
  search: (keyword, page = 1, size = 10) => http.get('/portal/search', { params: { keyword, page, size } }),
  document: (id) => http.get(`/portal/documents/${id}`)
}

export const authApi = {
  login: (data) => http.post('/auth/login', { ...data, role: 'USER' }),
  register: (data) => http.post('/auth/register', data),
  logout: () => http.post('/auth/logout'),
  profile: () => http.get('/me'),
  changePassword: (data) => http.put('/auth/password', data)
}

export const chatApi = {
  createSession: () => http.post('/chat/session'),
  sessions: () => http.get('/chat/session'),
  deleteSession: (id) => http.delete(`/chat/session/${id}`),
  messages: (id) => http.get(`/chat/session/${id}/messages`),
  feedback: (data) => http.post('/feedback', data)
}
