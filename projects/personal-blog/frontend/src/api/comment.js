import request from './request'

/**
 * 评论接口
 * GET    /articles/{id}/comments
 * POST   /comments
 * GET    /admin/comments
 * PUT    /admin/comments/{id}/audit
 * DELETE /admin/comments/{id}
 */

export function getArticleComments(articleId) {
  return request.get(`/articles/${articleId}/comments`)
}

export function createComment(data) {
  return request.post('/comments', data)
}

export function getAdminComments(params = {}) {
  return request.get('/admin/comments', { params })
}

export function auditComment(id, status) {
  return request.put(`/admin/comments/${id}/audit`, { status })
}

export function deleteComment(id) {
  return request.delete(`/admin/comments/${id}`)
}
