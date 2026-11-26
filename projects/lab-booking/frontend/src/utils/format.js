// 日期 / 文本格式化工具

export function pad(n) {
  return n < 10 ? `0${n}` : String(n)
}

export function toDate(value) {
  if (!value) return null
  if (value instanceof Date) return value
  if (typeof value === 'string') {
    // 兼容 YYYY-MM-DD 与 YYYY-MM-DD HH:mm:ss
    const str = value.replace(/-/g, '/')
    const d = new Date(str)
    return Number.isNaN(d.getTime()) ? null : d
  }
  const d = new Date(value)
  return Number.isNaN(d.getTime()) ? null : d
}

/** YYYY-MM-DD */
export function formatDate(value) {
  const d = toDate(value)
  if (!d) return '-'
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

/** YYYY-MM-DD HH:mm */
export function formatDateTime(value) {
  const d = toDate(value)
  if (!d) return '-'
  return `${formatDate(d)} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/** YYYY-MM-DD HH:mm:ss */
export function formatDateTimeFull(value) {
  const d = toDate(value)
  if (!d) return '-'
  return `${formatDate(d)} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

/** 表格中使用的紧凑时间：MM-DD HH:mm */
export function formatShortTime(value) {
  const d = toDate(value)
  if (!d) return '-'
  return `${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/** 只显示月日：MM-DD */
export function formatMonthDay(value) {
  const d = toDate(value)
  if (!d) return '-'
  return `${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

/** 只取 HH:mm */
export function formatTime(value) {
  if (!value) return '-'
  if (typeof value === 'string' && /^\d{1,2}:\d{2}/.test(value)) {
    return value.slice(0, 5)
  }
  const d = toDate(value)
  if (!d) return '-'
  return `${pad(d.getHours())}:${pad(d.getMinutes())}`
}

export function todayStr() {
  return formatDate(new Date())
}

export function addDays(date, days) {
  const d = new Date(date)
  d.setDate(d.getDate() + days)
  return d
}

/** 禁用今天之前的日期（用于 el-date-picker disabled-date） */
export function disabledPastDate(date) {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  return date.getTime() < today.getTime()
}

/** 将 /upload 相对路径补全为可访问地址 */
export function resolveFileUrl(path) {
  if (!path) return ''
  if (/^(https?:)?\/\//.test(path) || path.startsWith('data:')) return path
  if (path.startsWith('/')) return path
  return `/${path}`
}

export function formatFileSize(size) {
  if (!size && size !== 0) return '-'
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / 1024 / 1024).toFixed(2)} MB`
}

/** 数字千分位 */
export function formatNumber(value) {
  if (value === null || value === undefined || value === '') return '0'
  const num = Number(value)
  if (Number.isNaN(num)) return String(value)
  return num.toLocaleString('zh-CN')
}

export function isEmpty(value) {
  return value === null || value === undefined || value === ''
}

/** 头像文字：取姓名最后一个字 */
export function avatarText(name) {
  if (!name) return '智'
  return String(name).trim().slice(-1)
}
