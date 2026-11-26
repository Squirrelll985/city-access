import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 后端地址，默认 8080；如端口被占用，可通过环境变量 VITE_API_TARGET 覆盖
// 例如：set VITE_API_TARGET=http://localhost:8081 && npm run dev
const target = process.env.VITE_API_TARGET || 'http://localhost:8080'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target,
        changeOrigin: true
      },
      // 后端上传的图片（宿舍实景等）
      '/uploads': {
        target,
        changeOrigin: true
      }
    }
  }
})
