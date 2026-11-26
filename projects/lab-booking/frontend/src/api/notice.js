import request from './request'

// 通知分页
export function getNotices(params) {
  return request.get('/api/notices', { params })
}

// 未读数（轮询场景，静默失败不弹提示）
export function getUnreadCount() {
  return request.get('/api/notices/unread-count', { silent: true })
}

// 标记已读
export function readNotice(id) {
  return request.put(`/api/notices/${id}/read`)
}

// 全部已读
export function readAllNotices() {
  return request.put('/api/notices/read-all')
}
