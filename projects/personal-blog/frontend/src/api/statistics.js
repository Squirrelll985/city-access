import request from './request'

/**
 * 后台统计接口
 * GET /admin/statistics/overview
 * GET /admin/statistics/trend?days=7
 * GET /admin/statistics/hot?limit=10
 */

export function getOverview() {
  return request.get('/admin/statistics/overview')
}

export function getTrend(days = 7) {
  return request.get('/admin/statistics/trend', { params: { days } })
}

export function getHotArticles(limit = 10) {
  return request.get('/admin/statistics/hot', { params: { limit } })
}
