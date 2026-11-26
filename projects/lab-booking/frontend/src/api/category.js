import request from './request'

// 全部列表（按 sort 升序）
export function getCategories() {
  return request.get('/api/categories')
}

// 新增分类（管理员）
export function createCategory(data) {
  return request.post('/api/categories', data)
}

// 修改分类（管理员）
export function updateCategory(id, data) {
  return request.put(`/api/categories/${id}`, data)
}

// 删除分类（管理员）
export function deleteCategory(id) {
  return request.delete(`/api/categories/${id}`)
}
