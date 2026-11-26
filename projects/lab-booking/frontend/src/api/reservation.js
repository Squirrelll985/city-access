import request from './request'

// 创建预约
export function createReservation(data) {
  return request.post('/api/reservations', data)
}

// 我的预约分页
export function getMyReservations(params) {
  return request.get('/api/reservations/my', { params })
}

// 管理员分页
export function getReservations(params) {
  return request.get('/api/reservations', { params })
}

// 预约详情
export function getReservation(id) {
  return request.get(`/api/reservations/${id}`)
}

// 取消
export function cancelReservation(id) {
  return request.put(`/api/reservations/${id}/cancel`)
}

// 签到
export function checkinReservation(id) {
  return request.put(`/api/reservations/${id}/checkin`)
}

// 归还
export function returnReservation(id) {
  return request.put(`/api/reservations/${id}/return`)
}

// 审批（管理员）
export function auditReservation(id, data) {
  return request.put(`/api/reservations/${id}/audit`, data)
}
