import request from './request'

// 耗材分页
export function getConsumables(params) {
  return request.get('/api/consumables', { params })
}

// 新增耗材（管理员）
export function createConsumable(data) {
  return request.post('/api/consumables', data)
}

// 修改耗材（管理员）
export function updateConsumable(id, data) {
  return request.put(`/api/consumables/${id}`, data)
}

// 删除耗材（管理员）
export function deleteConsumable(id) {
  return request.delete(`/api/consumables/${id}`)
}

// 出入库（管理员）{ type: 'IN' | 'OUT', quantity, remark }
export function stockConsumable(id, data) {
  return request.post(`/api/consumables/${id}/stock`, data)
}

// 学生领用申请 { consumableId, quantity, remark }
export function applyConsumable(data) {
  return request.post('/api/consumables/apply', data)
}

// 我的领用记录
export function getMyConsumableRecords(params) {
  return request.get('/api/consumable-records/my', { params })
}

// 管理员领用记录分页
export function getConsumableRecords(params) {
  return request.get('/api/consumable-records', { params })
}

// 审批（管理员）{ approve, reason }
export function auditConsumableRecord(id, data) {
  return request.put(`/api/consumable-records/${id}/audit`, data)
}
