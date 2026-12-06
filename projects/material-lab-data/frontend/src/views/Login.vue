<template>
  <div class="login-page">
    <div class="login-bg" aria-hidden="true" />
    <div class="login-hero">
      <p class="eyebrow">Material Lab · Digital</p>
      <h1>材料实验数据<br /><span class="accent">记录与分析平台</span></h1>
      <p class="lead">全生命周期：项目建档 → 数据录入 → 可视化分析 → 报告编制 → 在线审核与归档</p>
      <ul class="bullets">
        <li>Spring Boot + Vue 前后端分离</li>
        <li>多角色协同与 RBAC</li>
        <li>ECharts 多维度分析</li>
      </ul>
    </div>
    <div class="login-panel">
      <el-card class="glass-card" shadow="never">
        <h2 class="card-title">欢迎登录</h2>
        <p class="card-sub">使用学校统一分配的账号进入系统</p>
        <el-form class="form" @submit.prevent="onSubmit" size="large">
          <el-form-item>
            <el-input v-model="form.username" placeholder="用户名" :prefix-icon="User" clearable />
          </el-form-item>
          <el-form-item>
            <el-input
              v-model="form.password"
              type="password"
              placeholder="密码"
              show-password
              :prefix-icon="Lock"
            />
          </el-form-item>
          <el-button class="submit" type="primary" native-type="submit" :loading="loading" size="large">
            进入系统
          </el-button>
        </el-form>
        <div class="hint">
          <el-icon><InfoFilled /></el-icon>
          <span>演示：admin / exp / audit，密码 <strong>123456</strong>。密码错误请先<strong>重启后端</strong>同步。</span>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import { User, Lock, InfoFilled } from '@element-plus/icons-vue'

const router = useRouter()
const store = useUserStore()
const loading = ref(false)
const form = reactive({ username: '', password: '' })

async function onSubmit() {
  loading.value = true
  try {
    await store.login(form.username, form.password)
    ElMessage.success('登录成功')
    router.push('/dashboard')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 1fr minmax(380px, 440px);
  position: relative;
  overflow: hidden;
}

@media (max-width: 900px) {
  .login-page {
    grid-template-columns: 1fr;
  }
  .login-hero {
    padding: 32px 24px 8px !important;
  }
  .login-hero h1 {
    font-size: 1.75rem !important;
  }
}

.login-bg {
  position: absolute;
  inset: 0;
  z-index: 0;
  background:
    radial-gradient(ellipse 80% 60% at 20% 40%, rgba(94, 234, 212, 0.25), transparent),
    radial-gradient(ellipse 60% 50% at 80% 20%, rgba(59, 130, 246, 0.2), transparent),
    linear-gradient(145deg, #0f172a 0%, #134e4a 45%, #0e7490 100%);
}

.login-hero {
  position: relative;
  z-index: 1;
  padding: 64px 48px 48px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  color: #e2e8f0;
  max-width: 520px;
  margin: 0 auto;
}

.eyebrow {
  font-size: 12px;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  color: #5eead4;
  margin: 0 0 16px;
}

.login-hero h1 {
  font-size: 2.25rem;
  font-weight: 700;
  line-height: 1.25;
  margin: 0 0 20px;
  color: #f8fafc;
}

.accent {
  background: linear-gradient(90deg, #5eead4, #7dd3fc);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.lead {
  font-size: 15px;
  line-height: 1.65;
  color: rgba(226, 232, 240, 0.85);
  margin: 0 0 24px;
}

.bullets {
  margin: 0;
  padding-left: 20px;
  color: rgba(148, 163, 184, 0.95);
  font-size: 14px;
  line-height: 1.9;
}

.login-panel {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 32px;
  background: rgba(15, 23, 42, 0.35);
  backdrop-filter: blur(8px);
}

.glass-card {
  width: 100%;
  max-width: 400px;
  background: rgba(255, 255, 255, 0.96) !important;
  border: 1px solid rgba(255, 255, 255, 0.6) !important;
  border-radius: 16px !important;
  box-shadow: 0 24px 64px rgba(15, 23, 42, 0.28) !important;
}

.card-title {
  margin: 8px 0 8px;
  font-size: 1.5rem;
  font-weight: 700;
  color: #0f172a;
  text-align: center;
}

.card-sub {
  margin: 0 0 28px;
  text-align: center;
  font-size: 13px;
  color: #64748b;
}

.form {
  margin-top: 8px;
}

.submit {
  width: 100%;
  margin-top: 8px;
  height: 44px;
  font-weight: 600;
  border-radius: 10px;
}

.hint {
  margin-top: 24px;
  padding: 12px 14px;
  border-radius: 10px;
  background: rgba(13, 148, 136, 0.08);
  border: 1px solid rgba(13, 148, 136, 0.2);
  font-size: 12px;
  color: #475569;
  line-height: 1.55;
  display: flex;
  gap: 10px;
  align-items: flex-start;
}

.hint .el-icon {
  color: #0d9488;
  margin-top: 2px;
  flex-shrink: 0;
}
</style>
