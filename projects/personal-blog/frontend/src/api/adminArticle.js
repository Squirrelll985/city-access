import request from './request'

/**
 * 文章后台接口（需要管理员权限）
 * GET    /admin/articles
 * POST   /admin/articles
 * PUT    /admin/articles/{id}
 * DELETE /admin/articles/{id}
 * PUT    /admin/articles/{id}/status?status=2
 * PUT    /admin/articles/{id}/top?isTop=1
 */

export function getAdminArticles(params = {}) {
  return request.get('/admin/articles', { params })
}

export function createArticle(data) {
  return request.post('/admin/articles', data)
}

export function updateArticle(id, data) {
  return request.put(`/admin/articles/${id}`, data)
}

export function deleteArticle(id) {
  return request.delete(`/admin/articles/${id}`)
}

export function updateArticleStatus(id, status) {
  return request.put(`/admin/articles/${id}/status`, null, { params: { status } })
}

export function updateArticleTop(id, isTop) {
  return request.put(`/admin/articles/${id}/top`, null, { params: { isTop } })
}
