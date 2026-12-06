export function formatTime(time: string | undefined): string {
  if (!time) return ''
  return time.replace('T', ' ').substring(0, 16)
}

export function formatNumber(n: number): string {
  if (n >= 10000) return (n / 10000).toFixed(1) + 'w'
  if (n >= 1000) return (n / 1000).toFixed(1) + 'k'
  return String(n)
}

export const statusMap: Record<string, { label: string; type: string }> = {
  PENDING: { label: '待审核', type: 'warning' },
  APPROVED: { label: '已采纳', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' },
  PROCESSING: { label: '处理中', type: 'primary' },
  COMPLETED: { label: '已完成', type: 'info' },
}

export const priorityMap: Record<string, { label: string; type: string }> = {
  LOW: { label: '低', type: 'info' },
  NORMAL: { label: '普通', type: '' },
  HIGH: { label: '高', type: 'danger' },
}

export const roleMap: Record<string, string> = {
  ADMIN: '管理员',
  TEACHER: '教师',
  STUDENT: '学生',
}
