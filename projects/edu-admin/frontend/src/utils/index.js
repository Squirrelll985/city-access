/** 把 axios 的 blob 响应保存为文件，优先使用后端 Content-Disposition 中的文件名。 */
export function saveBlobResponse(response, fallbackName = 'download.xlsx') {
  const disposition = response.headers?.['content-disposition'] || ''
  let filename = fallbackName
  const utf8 = /filename\*=UTF-8''([^;]+)/i.exec(disposition)
  if (utf8 && utf8[1]) {
    try {
      filename = decodeURIComponent(utf8[1])
    } catch {
      /* ignore */
    }
  }
  const blob = response.data instanceof Blob ? response.data : new Blob([response.data])
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
}

export function formatDateTime(value) {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value).replace('T', ' ')
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

export function formatDate(value) {
  if (!value) return '-'
  return String(value).slice(0, 10)
}

export function gradeClass(score) {
  const value = Number(score)
  if (Number.isNaN(value)) return ''
  if (value >= 90) return 'a'
  if (value >= 80) return 'b'
  if (value >= 60) return 'c'
  return 'd'
}
