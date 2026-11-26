import request from './request'

/**
 * 后台上传接口
 * POST /admin/upload  multipart/form-data，字段名 file
 * 响应：{ url, name, size }
 */
export function uploadFile(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/admin/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 30000
  })
}
