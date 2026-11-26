import request from './request'

// 概览统计
export function getOverview() {
  return request.get('/api/stats/overview')
}

// 预约趋势
export function getTrend(days = 7) {
  return request.get('/api/stats/trend', { params: { days } })
}

// 设备使用排行
export function getDeviceUsage(limit = 5) {
  return request.get('/api/stats/device-usage', { params: { limit } })
}

// 预约状态分布
export function getStatusDistribution() {
  return request.get('/api/stats/status-distribution')
}

// 分类占比
export function getCategoryStats() {
  return request.get('/api/stats/category')
}
