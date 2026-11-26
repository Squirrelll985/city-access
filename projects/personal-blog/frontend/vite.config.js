import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/uploads': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  },
  build: {
    outDir: 'dist',
    sourcemap: false,
    chunkSizeWarningLimit: 1200,
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (!id.includes('node_modules')) return
          const path = id.replace(/\\/g, '/')
          if (
            /node_modules\/(@wangeditor|slate|snabbdom|dom7|is-hotkey|lodash\.)/.test(
              path
            )
          ) {
            return 'editor'
          }
          if (/node_modules\/(echarts|zrender)/.test(path)) {
            return 'charts'
          }
          if (/node_modules\/(element-plus|@element-plus)/.test(path)) {
            return 'element-plus'
          }
          if (/node_modules\/(vue|@vue|vue-router|pinia|vue-demi|@vueuse)/.test(path)) {
            return 'vue-vendor'
          }
          return 'vendor'
        }
      }
    }
  }
})
