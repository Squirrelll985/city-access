<template>
  <div class="error-page">
    <div class="error-card">
      <div class="error-illustration">
        <span class="ghost">404</span>
        <div class="magnifier">
          <el-icon><Search /></el-icon>
        </div>
      </div>
      <h1>页面走丢了</h1>
      <p>抱歉，你访问的页面不存在或已被移除，请检查地址是否正确。</p>
      <div class="error-actions">
        <el-button type="primary" @click="goHome">
          <el-icon><HomeFilled /></el-icon>返回首页
        </el-button>
        <el-button @click="goBack">
          <el-icon><Back /></el-icon>返回上一页
        </el-button>
      </div>
      <div class="error-foot">智约 · 实验室设备预约平台</div>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()

function goHome() {
  router.replace('/dashboard')
}

function goBack() {
  if (window.history.length > 1) {
    router.back()
  } else {
    router.replace('/dashboard')
  }
}
</script>

<style scoped>
.error-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: radial-gradient(circle at 20% 20%, #e8f0ff 0%, transparent 46%),
    radial-gradient(circle at 82% 78%, #e6f9f4 0%, transparent 42%), #f5f7fa;
}

.error-card {
  width: min(520px, 100%);
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 16px;
  box-shadow: 0 24px 60px rgba(23, 45, 85, 0.12);
  padding: 44px 40px 30px;
  text-align: center;
}

.error-illustration {
  position: relative;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.ghost {
  font-size: 96px;
  font-weight: 800;
  letter-spacing: 6px;
  line-height: 1;
  background: linear-gradient(135deg, #2f6bff, #8fb4ff);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.magnifier {
  position: absolute;
  right: -22px;
  bottom: -6px;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: #fff;
  border: 3px solid #dbe7fb;
  color: var(--brand);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  box-shadow: 0 8px 18px rgba(47, 107, 255, 0.16);
  transform: rotate(-12deg);
}

h1 {
  margin-top: 26px;
  font-size: 22px;
  font-weight: 700;
  color: #17253d;
}

p {
  margin-top: 10px;
  font-size: 13px;
  line-height: 1.9;
  color: var(--text-sub);
}

.error-actions {
  margin-top: 26px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  flex-wrap: wrap;
}

.error-foot {
  margin-top: 30px;
  font-size: 11px;
  color: var(--text-muted);
  letter-spacing: 1px;
}
</style>
