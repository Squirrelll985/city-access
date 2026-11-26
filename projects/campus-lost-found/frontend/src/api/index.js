import request from '../utils/request'

/* ---------------- 用户 ---------------- */
export const login = data => request.post('/user/login', data)
export const register = data => request.post('/user/register', data)
export const getUserInfo = () => request.get('/user/info')
export const updateProfile = data => request.put('/user/profile', data)
export const updatePassword = data => request.put('/user/password', data)

/* ---------------- 失物信息 ---------------- */
export const listLost = params => request.get('/lost', { params })
export const getLost = id => request.get(`/lost/${id}`)
export const addLost = data => request.post('/lost', data)
export const updateLost = (id, data) => request.put(`/lost/${id}`, data)
export const deleteLost = id => request.delete(`/lost/${id}`)
export const myLost = () => request.get('/lost/mine')

/* ---------------- 招领信息 ---------------- */
export const listFound = params => request.get('/found', { params })
export const getFound = id => request.get(`/found/${id}`)
export const addFound = data => request.post('/found', data)
export const updateFound = (id, data) => request.put(`/found/${id}`, data)
export const deleteFound = id => request.delete(`/found/${id}`)
export const myFound = () => request.get('/found/mine')

/* ---------------- 认领 ---------------- */
export const applyClaim = data => request.post('/claim', data)
export const myClaims = () => request.get('/claim/mine')
export const auditClaims = () => request.get('/claim/audit')
export const auditClaim = (id, pass) => request.put(`/claim/${id}`, null, { params: { pass } })

/* ---------------- 留言 ---------------- */
export const listMessages = params => request.get('/message', { params })
export const addMessage = data => request.post('/message', data)
export const deleteMessage = id => request.delete(`/message/${id}`)

/* ---------------- 公告 ---------------- */
export const listNotices = params => request.get('/notice', { params })
export const getNotice = id => request.get(`/notice/${id}`)
export const addNotice = data => request.post('/notice', data)
export const updateNotice = (id, data) => request.put(`/notice/${id}`, data)
export const deleteNotice = id => request.delete(`/notice/${id}`)

/* ---------------- 后台管理 ---------------- */
export const adminUsers = params => request.get('/admin/users', { params })
export const disableUser = (id, disabled) => request.put(`/admin/user/${id}`, null, { params: { disabled } })
export const adminDeleteUser = id => request.delete(`/admin/user/${id}`)
export const updateLostStatus = (id, status) => request.put(`/admin/lost/${id}/status`, null, { params: { status } })
export const updateFoundStatus = (id, status) => request.put(`/admin/found/${id}/status`, null, { params: { status } })
export const getStat = () => request.get('/admin/stat')
