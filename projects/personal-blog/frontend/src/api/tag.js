import request from './request'

/**
 * 标签接口
 * GET    /tags
 * POST   /admin/tags
 * PUT    /admin/tags/{id}
 * DELETE /admin/tags/{id}
 */

export function getTags(config = {}) {
  return request.get('/tags', config)
}

export function createTag(data) {
  return request.post('/admin/tags', data)
}

export function updateTag(id, data) {
  return request.put(`/admin/tags/${id}`, data)
}

export function deleteTag(id) {
  return request.delete(`/admin/tags/${id}`)
}
