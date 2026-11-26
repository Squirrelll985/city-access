// 数据字典：与后端枚举严格一致，所有页面统一从此处取中文与标签颜色

export const ROLE_MAP = {
  STUDENT: { label: '学生', type: 'primary' },
  ADMIN: { label: '管理员', type: 'danger' }
}

export const DEVICE_STATUS_MAP = {
  AVAILABLE: { label: '可预约', type: 'success' },
  MAINTENANCE: { label: '维修中', type: 'warning' },
  DISABLED: { label: '已停用', type: 'info' }
}

export const RESERVATION_STATUS_MAP = {
  PENDING: { label: '待审批', type: 'warning' },
  APPROVED: { label: '已通过', type: 'primary' },
  REJECTED: { label: '已驳回', type: 'danger' },
  CANCELLED: { label: '已取消', type: 'info' },
  USING: { label: '使用中', type: 'success' },
  RETURNED: { label: '已归还', type: 'success', className: 'tag-cyan' },
  OVERDUE: { label: '已逾期', type: 'danger' }
}

export const RECORD_TYPE_MAP = {
  IN: { label: '入库', type: 'success' },
  OUT: { label: '出库', type: 'warning' }
}

export const RECORD_STATUS_MAP = {
  PENDING: { label: '待审批', type: 'warning' },
  APPROVED: { label: '已通过', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' }
}

export const NOTICE_TYPE_MAP = {
  SYSTEM: { label: '系统通知', type: 'primary', icon: 'Bell' },
  AUDIT: { label: '审批通知', type: 'warning', icon: 'Tickets' },
  REMIND: { label: '提醒', type: 'success', icon: 'AlarmClock' }
}

export const USER_STATUS_MAP = {
  1: { label: '启用', type: 'success' },
  0: { label: '禁用', type: 'info' }
}

// 下拉选项
export const ROLE_OPTIONS = Object.entries(ROLE_MAP).map(([value, item]) => ({
  value,
  label: item.label
}))

export const DEVICE_STATUS_OPTIONS = Object.entries(DEVICE_STATUS_MAP).map(([value, item]) => ({
  value,
  label: item.label
}))

export const RESERVATION_STATUS_OPTIONS = Object.entries(RESERVATION_STATUS_MAP).map(
  ([value, item]) => ({ value, label: item.label })
)

export const RECORD_STATUS_OPTIONS = Object.entries(RECORD_STATUS_MAP).map(([value, item]) => ({
  value,
  label: item.label
}))

// 通用取值
export function getDict(map, value) {
  if (value === null || value === undefined || value === '') {
    return { label: '-', type: 'info' }
  }
  return map[value] || { label: String(value), type: 'info' }
}

export function roleLabel(value) {
  return getDict(ROLE_MAP, value).label
}

export function deviceStatusLabel(value) {
  return getDict(DEVICE_STATUS_MAP, value).label
}

export function reservationStatusLabel(value) {
  return getDict(RESERVATION_STATUS_MAP, value).label
}

export function noticeTypeLabel(value) {
  return getDict(NOTICE_TYPE_MAP, value).label
}
