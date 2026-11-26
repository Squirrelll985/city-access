<template>
  <div class="login-page">
    <section class="brand-pane">
      <div class="brand-bg" :style="{ backgroundImage: `url(${bannerBg})` }"></div>
      <div class="brand-mask"></div>
      <div class="brand-inner">
        <div class="brand-logo">
          <span class="paw">🐾</span>
          <span class="logo-text">喵趣</span>
          <span class="logo-sub">ADMIN</span>
        </div>

        <div class="brand-copy">
          <span class="eyebrow">PET CAT PLATFORM</span>
          <h1>喵趣 · 让领养代替购买</h1>
          <p>打理猫咪档案、审核领养申请、维护商城与社区，把每一次相遇交到合适的人手里。</p>
        </div>

        <div class="brand-foot">
          <div class="foot-item">
            <strong>领养审核</strong>
            <span>档案与申请一并管理</span>
          </div>
          <div class="foot-item">
            <strong>商城运营</strong>
            <span>商品、订单与发货</span>
          </div>
          <div class="foot-item">
            <strong>社区维护</strong>
            <span>动态与留言处理</span>
          </div>
        </div>
      </div>
    </section>

    <section class="form-pane">
      <div class="form-box">
        <div class="form-head">
          <h2>管理后台登录</h2>
          <p>请使用平台分配的管理员账号登录</p>
        </div>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          size="large"
          class="login-form"
          @submit.prevent
        >
          <el-form-item label="账号" prop="username">
            <el-input
              v-model="form.username"
              placeholder="请输入管理员账号"
              :prefix-icon="User"
              clearable
              @keyup.enter="submit"
            />
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入登录密码"
              :prefix-icon="Lock"
              show-password
              @keyup.enter="submit"
            />
          </el-form-item>

          <el-button type="primary" class="login-btn" :loading="loading" @click="submit">登录</el-button>
        </el-form>

        <div class="demo-tip">
          <span class="tip-label">演示账号</span>
          <code>admin / 本地设置的密码</code>
        </div>

        <p class="copyright">喵趣宠物猫综合服务平台 · 运营管理端</p>
      </div>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { adminLogin } from '../api'
import { useAdminStore } from '../store/admin'

defineOptions({ name: 'AdminLogin' })

const route = useRoute()
const router = useRouter()
const store = useAdminStore()

const formRef = ref(null)
const loading = ref(false)
const bannerBg = '/upload/banner/2.jpg'
const form = reactive({ username: '', password: '' })

const rules = {
  username: [{ required: true, message: '请输入管理员账号', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入登录密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于 6 位', trigger: 'blur' }
  ]
}

async function submit() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  loading.value = true
  try {
    const res = await adminLogin({ username: form.username.trim(), password: form.password })
    store.setLogin(res.data || {})
    ElMessage.success('登录成功')
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    router.replace(redirect && redirect !== '/login' ? redirect : '/dashboard')
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  display: flex;
  min-height: 100vh;
  background: #fff;
}

/* ---------------- 左侧品牌区 ---------------- */
.brand-pane {
  position: relative;
  flex: 0 0 44%;
  min-width: 430px;
  overflow: hidden;
  background: #201d19;
}

.brand-bg {
  position: absolute;
  inset: 0;
  background-position: center;
  background-size: cover;
  background-repeat: no-repeat;
}

.brand-mask {
  position: absolute;
  inset: 0;
  background:
    linear-gradient(150deg, rgba(28, 24, 20, 0.94) 8%, rgba(32, 29, 25, 0.82) 46%, rgba(58, 36, 22, 0.72) 100%);
}

.brand-inner {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  height: 100%;
  padding: 46px 52px 44px;
  color: #f6f1e9;
}

.brand-logo {
  display: flex;
  align-items: center;
  gap: 9px;
}

.paw {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 11px;
  background: rgba(232, 112, 58, 0.18);
  font-size: 18px;
}

.logo-text {
  font-size: 19px;
  font-weight: 700;
  letter-spacing: 3px;
}

.logo-sub {
  padding-left: 9px;
  margin-left: 3px;
  border-left: 1px solid rgba(255, 255, 255, 0.18);
  color: rgba(255, 255, 255, 0.42);
  font-size: 10px;
  letter-spacing: 2.4px;
}

.brand-copy {
  max-width: 420px;
  margin-top: 40px;
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.eyebrow {
  color: rgba(255, 255, 255, 0.42);
  font-size: 10.5px;
  letter-spacing: 3px;
}

.brand-copy h1 {
  margin: 16px 0 18px;
  font-size: 34px;
  font-weight: 700;
  line-height: 1.42;
  letter-spacing: 1px;
  color: #fbf7f0;
}

.brand-copy p {
  margin: 0;
  max-width: 360px;
  color: rgba(255, 255, 255, 0.62);
  font-size: 13.5px;
  line-height: 1.95;
}

.brand-foot {
  display: flex;
  gap: 30px;
  padding-top: 22px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.foot-item {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.foot-item strong {
  color: rgba(255, 255, 255, 0.9);
  font-size: 13px;
  font-weight: 600;
}

.foot-item span {
  color: rgba(255, 255, 255, 0.34);
  font-size: 11px;
}

/* ---------------- 右侧表单区 ---------------- */
.form-pane {
  display: flex;
  flex: 1;
  align-items: center;
  justify-content: center;
  padding: 40px 24px;
  background: #fff;
}

.form-box {
  width: 100%;
  max-width: 366px;
}

.form-head h2 {
  margin: 0 0 8px;
  color: var(--ink);
  font-size: 23px;
  font-weight: 700;
  letter-spacing: 0.6px;
}

.form-head p {
  margin: 0 0 30px;
  color: var(--ink-3);
  font-size: 12.5px;
}

.login-form :deep(.el-form-item) {
  margin-bottom: 22px;
}

.login-form :deep(.el-form-item__label) {
  padding-bottom: 7px;
  color: var(--ink-2);
  font-size: 12.5px;
  font-weight: 600;
}

.login-form :deep(.el-input__wrapper) {
  padding: 4px 13px;
  border-radius: 10px;
  background: #faf7f2;
  box-shadow: 0 0 0 1px var(--line) inset;
  transition: box-shadow 0.18s;
}

.login-form :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px #ddd2c2 inset;
}

.login-form :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1px var(--orange) inset;
}

.login-form :deep(.el-input__inner) {
  height: 38px;
  font-size: 14px;
  color: var(--ink);
}

.login-btn {
  width: 100%;
  height: 46px;
  margin-top: 6px;
  border-radius: 10px;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 4px;
}

.demo-tip {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 24px;
  padding: 11px 14px;
  border: 1px dashed var(--line);
  border-radius: 10px;
  background: #fdfaf5;
}

.tip-label {
  color: var(--ink-3);
  font-size: 12px;
}

.demo-tip code {
  color: var(--orange-d);
  font-family: "Times New Roman", Georgia, serif;
  font-size: 13px;
  letter-spacing: 1px;
}

.copyright {
  margin: 34px 0 0;
  color: var(--ink-4);
  font-size: 11px;
  letter-spacing: 0.4px;
}

@media (max-width: 900px) {
  .brand-pane {
    display: none;
  }
}
</style>
