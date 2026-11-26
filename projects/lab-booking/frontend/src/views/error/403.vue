<template>
  <div class="error-page">
    <div class="error-card">
      <div class="lock-badge">
        <el-icon><Lock /></el-icon>
      </div>
      <div class="code">403</div>
      <h1>无权访问该页面</h1>
      <p>当前账号没有访问此页面的权限。管理员功能仅对管理员账号开放，如需授权请联系实验室管理员。</p>
      <div class="error-actions">
        <el-button type="primary" @click="router.replace('/dashboard')">
          <el-icon><HomeFilled /></el-icon>返回首页
        </el-button>
        <el-button @click="goBack">返回上一页</el-button>
      </div>
      <div class="error-foot">智约 · 实验室设备预约平台</div>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()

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
  background: radial-gradient(circle at 18% 22%, #fff2e4 0%, transparent 44%),
    radial-gradient(circle at 80% 76%, #eaf1ff 0%, transparent 46%), #f5f7fa;
}

.error-card {
  width: min(520px, 100%);
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 16px;
  box-shadow: 0 24px 60px rgba(23, 45, 85, 0.12);
  padding: 40px 40px 30px;
  text-align: center;
}

.lock-badge {
  width: 68px;
  height: 68px;
  margin: 0 auto;
  border-radius: 18px;
  background: linear-gradient(135deg, #fff1e0, #ffe3c4);
  color: #e6912c;
  font-size: 30px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 10px 22px rgba(230, 145, 44, 0.2);
}

.code {
  margin-top: 16px;
  font-size: 54px;
  font-weight: 800;
  letter-spacing: 4px;
  line-height: 1;
  background: linear-gradient(135deg, #f0a23a, #f6c56a);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

h1 {
  margin-top: 12px;
  font-size: 21px;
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
  margin-top: 28px;
  font-size: 11px;
  color: var(--text-muted);
  letter-spacing: 1px;
}
</style>
