import request from './request'

/**
 * 分类接口
 * GET    /categories
 * POST   /admin/categories
 * PUT    /admin/categories/{id}
 * DELETE /admin/categories/{id}
 */

export function getCategories(config = {}) {
  return request.get('/categories', config)
}

export function createCategory(data) {
  return request.post('/admin/categories', data)
}

export function updateCategory(id, data) {
  return request.put(`/admin/categories/${id}`, data)
}

export function deleteCategory(id) {
  return request.delete(`/admin/categories/${id}`)
}
