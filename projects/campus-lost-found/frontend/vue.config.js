const { defineConfig } = require('@vue/cli-service')

module.exports = defineConfig({
  transpileDependencies: true,
  lintOnSave: false,
  devServer: {
    port: 8081,
    open: false,
    proxy: {
      // 后端接口
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      // 上传的图片
      '/upload': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
})
