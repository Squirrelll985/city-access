/**
 * 通用格式化工具
 */

export function parseDate(value) {
  if (!value) return null
  if (value instanceof Date) return Number.isNaN(value.getTime()) ? null : value
  if (typeof value === 'number') {
    const date = new Date(value)
    return Number.isNaN(date.getTime()) ? null : date
  }
  const normalized = String(value).replace(/-/g, '/').replace('T', ' ').replace(/\.\d+Z?$/, '')
  const date = new Date(normalized)
  return Number.isNaN(date.getTime()) ? null : date
}

const pad = (num) => String(num).padStart(2, '0')

export function formatDate(value) {
  const date = parseDate(value)
  if (!date) return '—'
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

export function formatDateTime(value) {
  const date = parseDate(value)
  if (!date) return '—'
  return `${formatDate(date)} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

export function formatMonthDay(value) {
  const date = parseDate(value)
  if (!date) return '—'
  return `${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

export function timeAgo(value) {
  const date = parseDate(value)
  if (!date) return '—'
  const diff = Date.now() - date.getTime()
  if (diff < 0) return formatDate(date)
  const minute = 60 * 1000
  const hour = 60 * minute
  const day = 24 * hour
  if (diff < minute) return '刚刚'
  if (diff < hour) return `${Math.floor(diff / minute)} 分钟前`
  if (diff < day) return `${Math.floor(diff / hour)} 小时前`
  if (diff < 7 * day) return `${Math.floor(diff / day)} 天前`
  return formatDate(date)
}

export function formatNumber(value) {
  const num = Number(value)
  if (!Number.isFinite(num)) return '0'
  if (num >= 10000) {
    return `${(num / 10000).toFixed(1).replace(/\.0$/, '')} 万`
  }
  return String(num)
}

export function stripHtml(html) {
  if (!html) return ''
  return String(html)
    .replace(/<style[\s\S]*?<\/style>/gi, '')
    .replace(/<script[\s\S]*?<\/script>/gi, '')
    .replace(/<[^>]+>/g, ' ')
    .replace(/&nbsp;/gi, ' ')
    .replace(/&amp;/gi, '&')
    .replace(/&lt;/gi, '<')
    .replace(/&gt;/gi, '>')
    .replace(/&quot;/gi, '"')
    .replace(/\s+/g, ' ')
    .trim()
}

export function truncate(text, max = 120) {
  const source = String(text || '').trim()
  if (source.length <= max) return source
  return `${source.slice(0, max)}…`
}

export function readingMinutes(content) {
  const words = stripHtml(content).length
  return Math.max(1, Math.ceil(words / 300))
}

export function statusMeta(status) {
  const map = {
    0: { text: '草稿', type: 'info' },
    1: { text: '待审核', type: 'warning' },
    2: { text: '已发布', type: 'success' },
    3: { text: '已下架', type: 'danger' }
  }
  return map[Number(status)] || { text: '未知', type: 'info' }
}

export function commentStatusMeta(status) {
  const map = {
    0: { text: '待审核', type: 'warning' },
    1: { text: '已通过', type: 'success' },
    2: { text: '已拒绝', type: 'danger' }
  }
  return map[Number(status)] || { text: '未知', type: 'info' }
}
