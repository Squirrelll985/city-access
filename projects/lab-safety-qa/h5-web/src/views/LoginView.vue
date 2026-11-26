<template>
  <div class="auth-page">
    <div class="auth-hero">
      <button class="back" @click="$router.replace('/home')"><van-icon name="arrow-left" /></button>
      <div class="auth-logo">
        <svg viewBox="0 0 32 32" aria-hidden="true">
          <path d="M12 4h8v3h-2v6l6.2 10.1A3 3 0 0 1 21.6 28H10.4a3 3 0 0 1-2.6-4.9L14 13V7h-2V4z" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round" />
          <path d="M11 21h10" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
        </svg>
      </div>
      <div class="auth-kicker">LAB SAFETY ASSISTANT</div>
      <h1>欢迎回来</h1>
      <p>登录后查看完整规范、继续未完成的对话，并向 AI 提出安全相关问题。</p>
    </div>

    <div class="auth-card">
      <van-form @submit="submit">
        <van-cell-group inset>
          <van-field v-model="form.username" name="username" label="账号" placeholder="请输入用户名"
            :rules="[{ required: true, message: '请输入用户名' }]" autocomplete="username" clearable />
          <van-field v-model="form.password" type="password" name="password" label="密码" placeholder="请输入密码"
            :rules="[{ required: true, message: '请输入密码' }]" autocomplete="current-password" />
        </van-cell-group>

        <div class="form-help">
          <span>演示账号：student / Lab@1234</span>
          <button type="button" @click="fillDemo">一键填入</button>
        </div>

        <div class="submit-wrap">
          <van-button block round type="primary" native-type="submit" :loading="loading" loading-text="登录中...">
            登录
          </van-button>
        </div>
      </van-form>

      <div class="auth-switch">
        还没有账号？<button @click="goRegister">立即注册</button>
      </div>

      <div class="auth-note">
        <van-icon name="shield-o" />
        <span>账号仅用于校内实验室安全知识服务，请勿共享密码。</span>
      </div>
    </div>

    <div class="auth-footer">实验室与设备管理处 · 安全知识服务</div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showFailToast, showSuccessToast } from 'vant'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const loading = ref(false)
const form = reactive({ username: '', password: '' })

function fillDemo() {
  form.username = 'student'
  form.password = 'Lab@1234'
}

function goRegister() {
  router.push({ path: '/register', query: route.query })
}

async function submit() {
  loading.value = true
  try {
    await auth.login({ username: form.username.trim(), password: form.password })
    showSuccessToast('登录成功')
    const redirect = route.query.redirect || '/home'
    router.replace(redirect)
  } catch (error) {
    showFailToast(error.message || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page {
  position: relative;
  min-height: 100vh;
  padding-bottom: 28px;
  background: #f6f9f7;
}

.auth-hero {
  position: relative;
  min-height: 310px;
  padding: 20px 26px 40px;
  color: #effff8;
  background:
    radial-gradient(circle at 85% 20%, rgba(143, 218, 188, 0.23), transparent 32%),
    radial-gradient(circle at 5% 95%, rgba(83, 151, 131, 0.23), transparent 35%),
    linear-gradient(150deg, #123f3c 0%, #0c302e 65%, #092725 100%);
}

.auth-hero::after {
  position: absolute;
  right: -40px;
  bottom: -100px;
  width: 230px;
  height: 230px;
  content: "";
  border: 1px solid rgba(173, 231, 210, 0.12);
  border-radius: 50%;
  box-shadow: 0 0 0 38px rgba(173, 231, 210, 0.025), 0 0 0 78px rgba(173, 231, 210, 0.018);
}

.back {
  display: grid;
  width: 34px;
  height: 34px;
  margin-bottom: 26px;
  color: #c8ecdd;
  font-size: 17px;
  cursor: pointer;
  background: rgba(255, 255, 255, 0.07);
  border: 1px solid rgba(191, 238, 221, 0.14);
  border-radius: 10px;
  place-items: center;
}

.auth-logo {
  display: grid;
  width: 52px;
  height: 52px;
  color: #a6e1cb;
  border: 1px solid rgba(166, 225, 203, 0.36);
  border-radius: 15px;
  background: rgba(255, 255, 255, 0.05);
  place-items: center;
}

.auth-logo svg {
  width: 31px;
  height: 31px;
}

.auth-kicker {
  margin-top: 20px;
  color: #82c8ae;
  font-family: "Times New Roman", serif;
  font-size: 8px;
  letter-spacing: 2px;
}

.auth-hero h1 {
  margin: 9px 0 8px;
  font-size: 31px;
  font-weight: 600;
  letter-spacing: 1px;
}

.auth-hero p {
  max-width: 315px;
  margin: 0;
  color: #a5c9bb;
  font-size: 11px;
  line-height: 1.8;
}

.auth-card {
  position: relative;
  z-index: 2;
  margin: -24px 16px 0;
  padding: 20px 0 18px;
  background: #fff;
  border: 1px solid #e6eee9;
  border-radius: 16px;
  box-shadow: 0 20px 45px rgba(14, 45, 35, 0.1);
}

:deep(.van-cell-group--inset) {
  margin: 0 16px;
  overflow: hidden;
  border: 1px solid #e7eee9;
  border-radius: 11px;
}

:deep(.van-field__label) {
  width: 46px;
  color: #596e64;
  font-size: 12px;
}

:deep(.van-field__control) {
  font-size: 13px;
}

.form-help {
  display: flex;
  justify-content: space-between;
  padding: 10px 20px 0;
  color: #97a59e;
  font-size: 9px;
}

.form-help button {
  color: #2b7a67;
  font-size: 9px;
  cursor: pointer;
  background: transparent;
  border: 0;
}

.submit-wrap {
  padding: 20px 18px 0;
}

:deep(.van-button--primary) {
  height: 45px;
  font-size: 14px;
  letter-spacing: 1px;
  background: linear-gradient(100deg, #1f6f5f, #2d816d);
  border: 0;
}

.auth-switch {
  margin-top: 20px;
  color: #87968f;
  font-size: 11px;
  text-align: center;
}

.auth-switch button {
  color: #2b7a67;
  font-size: 11px;
  font-weight: 600;
  cursor: pointer;
  background: transparent;
  border: 0;
}

.auth-note {
  display: flex;
  gap: 6px;
  align-items: flex-start;
  margin: 18px 24px 0;
  padding-top: 14px;
  color: #9eaaa4;
  font-size: 8px;
  line-height: 1.6;
  border-top: 1px solid #f0f4f2;
}

.auth-note .van-icon {
  margin-top: 1px;
  color: #749586;
}

.auth-footer {
  margin-top: 26px;
  color: #a3afa9;
  font-size: 8px;
  text-align: center;
  letter-spacing: 0.3px;
}
</style>
