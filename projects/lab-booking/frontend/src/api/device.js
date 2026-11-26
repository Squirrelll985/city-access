import request from './request'

// 设备分页
export function getDevices(params) {
  return request.get('/api/devices', { params })
}

// 设备详情
export function getDevice(id) {
  return request.get(`/api/devices/${id}`)
}

// 新增设备（管理员）
export function createDevice(data) {
  return request.post('/api/devices', data)
}

// 修改设备（管理员）
export function updateDevice(id, data) {
  return request.put(`/api/devices/${id}`, data)
}

// 删除设备（管理员）
export function deleteDevice(id) {
  return request.delete(`/api/devices/${id}`)
}

// 某日时段占用与可预约时段
export function getDeviceSlots(id, date) {
  return request.get(`/api/devices/${id}/slots`, { params: { date } })
}
