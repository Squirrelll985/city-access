import request from './request'

// 文件上传（multipart/form-data，字段 file）
// 注意：浏览器会自动为 FormData 生成带 boundary 的 Content-Type，这里不要手动指定
export function uploadFile(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/api/files/upload', formData)
}
