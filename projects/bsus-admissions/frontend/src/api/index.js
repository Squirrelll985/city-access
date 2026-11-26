import request from './request'

// ---------------- 认证 ----------------
export const login = (data) => request.post('/auth/login', data)
export const register = (data) => request.post('/auth/register', data)
export const getProfile = () => request.get('/auth/profile')
export const updateProfile = (data) => request.put('/auth/profile', data)
export const changePassword = (data) => request.put('/auth/password', data)

// ---------------- 首页 / 公共 ----------------
export const getSummary = () => request.get('/dashboard/summary')
export const listBanners = () => request.get('/banner/list')
export const allBanners = () => request.get('/banner/all')
export const createBanner = (data) => request.post('/banner', data)
export const updateBanner = (id, data) => request.put(`/banner/${id}`, data)
export const deleteBanner = (id) => request.delete(`/banner/${id}`)

// ---------------- 报考政策 ----------------
export const pagePolicy = (params) => request.get('/policy/page', { params })
export const getPolicy = (id) => request.get(`/policy/${id}`)
export const createPolicy = (data) => request.post('/policy', data)
export const updatePolicy = (id, data) => request.put(`/policy/${id}`, data)
export const deletePolicy = (id) => request.delete(`/policy/${id}`)
export const policyProvinces = () => request.get('/policy/provinces')

// ---------------- AI 助手 ----------------
export const aiChat = (question) => request.post('/ai/chat', { question }, { timeout: 60000 })
export const aiHotwords = () => request.get('/ai/hotwords')
export const clickHotword = (id) => request.post(`/ai/hotwords/${id}/click`)

// ---------------- 志愿填报 ----------------
export const generateVolunteer = (data) => request.post('/volunteer/generate', data)
export const listPlans = () => request.get('/volunteer/plans')
export const savePlan = (data) => request.post('/volunteer/plans', data)
export const savePlanItems = (id, items) => request.post(`/volunteer/plans/${id}/items`, items)
export const getPlanDetail = (id) => request.get(`/volunteer/plans/${id}`)
export const reorderPlan = (id, itemIds) => request.put(`/volunteer/plans/${id}/reorder`, itemIds)
export const deletePlan = (id) => request.delete(`/volunteer/plans/${id}`)
export const getPlanRisk = (id) => request.get(`/volunteer/plans/${id}/risk`)
export const planExportUrl = (id) => `/api/volunteer/plans/${id}/export`
export const exportCurrent = (data) =>
  request.post('/volunteer/export', data, { responseType: 'blob' })

// ---------------- 院校 ----------------
export const pageUniversity = (params) => request.get('/university/page', { params })
export const getUniversity = (id) => request.get(`/university/${id}`)
export const createUniversity = (data) => request.post('/university', data)
export const updateUniversity = (id, data) => request.put(`/university/${id}`, data)
export const deleteUniversity = (id) => request.delete(`/university/${id}`)
export const universityOptions = () => request.get('/university/options')
export const universityProvinces = () => request.get('/university/provinces')

// ---------------- 专业 ----------------
export const pageMajor = (params) => request.get('/major/page', { params })
export const createMajor = (data) => request.post('/major', data)
export const updateMajor = (id, data) => request.put(`/major/${id}`, data)
export const deleteMajor = (id) => request.delete(`/major/${id}`)

// ---------------- 分数线 ----------------
export const pageScore = (params) => request.get('/score/page', { params })
export const createScore = (data) => request.post('/score', data)
export const updateScore = (id, data) => request.put(`/score/${id}`, data)
export const deleteScore = (id) => request.delete(`/score/${id}`)
export const scoreTrend = (params) => request.get('/score/trend', { params })
export const scoreYears = () => request.get('/score/years')
export const scoreYearly = (params) => request.get('/score/yearly', { params })

// ---------------- 一分一档 ----------------
export const pageRank = (params) => request.get('/rank/page', { params })
export const rankLookup = (params) => request.get('/rank/lookup', { params })
export const rankChart = (params) => request.get('/rank/chart', { params })
export const rankOptions = () => request.get('/rank/options')
export const createRank = (data) => request.post('/rank', data)
export const updateRank = (id, data) => request.put(`/rank/${id}`, data)
export const deleteRank = (id) => request.delete(`/rank/${id}`)

// ---------------- 宿舍 ----------------
export const listDorm = (universityId) => request.get('/dorm/list', { params: { universityId } })
export const createDorm = (data) => request.post('/dorm', data)
export const updateDorm = (id, data) => request.put(`/dorm/${id}`, data)
export const deleteDorm = (id) => request.delete(`/dorm/${id}`)

// ---------------- 院校详情聚合 ----------------
export const universityProfile = (id) => request.get(`/university/${id}/profile`)

// ---------------- 资讯 ----------------
export const pageArticle = (params) => request.get('/article/page', { params })
export const getArticle = (id) => request.get(`/article/${id}`)
export const createArticle = (data) => request.post('/article', data)
export const updateArticle = (id, data) => request.put(`/article/${id}`, data)
export const deleteArticle = (id) => request.delete(`/article/${id}`)
export const latestArticles = (params) => request.get('/article/latest', { params })

// ---------------- 用户 ----------------
export const pageUser = (params) => request.get('/user/page', { params })
export const updateUserStatus = (id, status) => request.put(`/user/${id}/status`, null, { params: { status } })
export const updateUserRole = (id, role) => request.put(`/user/${id}/role`, null, { params: { role } })
export const resetUserPassword = (id, password) =>
  request.put(`/user/${id}/reset-password`, null, { params: { password } })

// ---------------- 系统配置 / 文件 ----------------
export const configAll = () => request.get('/config/all')
export const saveConfig = (key, value) => request.put(`/config/${key}`, { value })

// ---------------- 导入 / 监控 / 上传 ----------------
export const importUniversity = (formData) =>
  request.post('/admin/import/university', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
export const monitorStats = () => request.get('/monitor/stats')
export const monitorLogs = (params) => request.get('/monitor/logs', { params })
export const uploadImage = (formData, scene = 'common') =>
  request.post('/admin/upload/image', formData, {
    params: { scene },
    headers: { 'Content-Type': 'multipart/form-data' }
  })
