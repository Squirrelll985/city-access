<template>
  <div class="login-page">
    <section class="brand-side">
      <div class="grid-glow"></div>
      <div class="brand-top">
        <div class="logo">
          <svg viewBox="0 0 32 32" aria-hidden="true">
            <path d="M12 4h8v3h-2v6l6.2 10.1A3 3 0 0 1 21.6 28H10.4a3 3 0 0 1-2.6-4.9L14 13V7h-2V4z" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round" />
            <path d="M11 21h10" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
            <circle cx="14.5" cy="18" r="1.2" fill="currentColor" />
            <circle cx="18" cy="23" r="0.9" fill="currentColor" />
          </svg>
        </div>
        <div>
          <div class="brand-name">Lab Safety Knowledge</div>
          <div class="brand-sub">实验室安全规范智能问答系统</div>
        </div>
      </div>

      <div class="hero">
        <div class="eyebrow">KNOWLEDGE · RETRIEVAL · ASSISTANT</div>
        <h1>让每一条安全规范<br />都能被快速找到</h1>
        <p>统一维护实验室制度、危化品手册、设备 SOP 与应急预案，文档变更后自动同步本地向量索引，为师生提供可追溯的智能问答。</p>
        <div class="feature-row">
          <div class="feature">
            <el-icon><Collection /></el-icon>
            <span>知识库统一管理</span>
          </div>
          <div class="feature">
            <el-icon><Cpu /></el-icon>
            <span>RAG 语义检索</span>
          </div>
          <div class="feature">
            <el-icon><CircleCheck /></el-icon>
            <span>回答引用溯源</span>
          </div>
        </div>
      </div>

      <div class="brand-visual" aria-hidden="true">
        <div class="orbit orbit-one"></div>
        <div class="orbit orbit-two"></div>
        <div class="flask">
          <svg viewBox="0 0 220 240">
            <path d="M85 26h50v22h-12v50l51 84c10 17-2 38-22 38H68c-20 0-32-21-22-38l51-84V48H85z" fill="rgba(255,255,255,.06)" stroke="rgba(181,233,214,.7)" stroke-width="3" />
            <path d="M70 166h80l21 35c4 7-1 15-9 15H58c-8 0-13-8-9-15z" fill="rgba(129,214,184,.28)" />
            <path d="M82 136c20-12 38 10 58-4" fill="none" stroke="rgba(181,233,214,.55)" stroke-width="3" stroke-linecap="round" />
            <circle cx="98" cy="180" r="5" fill="rgba(196,244,226,.8)" />
            <circle cx="122" cy="198" r="3" fill="rgba(196,244,226,.8)" />
            <circle cx="139" cy="177" r="4" fill="rgba(196,244,226,.65)" />
          </svg>
        </div>
        <div class="molecule m1"><i></i><i></i><i></i></div>
        <div class="molecule m2"><i></i><i></i></div>
      </div>

      <div class="brand-foot">实验室与设备管理处 · 安全知识服务</div>
    </section>

    <section class="form-side">
      <div class="form-card">
        <div class="form-head">
          <div class="form-badge">ADMIN CONSOLE</div>
          <h2>管理员登录</h2>
          <p>请使用实验室安全管理员账号进入后台</p>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large" @submit.prevent>
          <el-form-item label="管理员账号" prop="username">
            <el-input v-model="form.username" placeholder="请输入管理员账号" clearable>
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item label="登录密码" prop="password">
            <el-input v-model="form.password" type="password" show-password placeholder="请输入登录密码"
              @keyup.enter="submit">
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>

          <div class="form-row">
            <el-checkbox v-model="remember">记住账号</el-checkbox>
            <span class="help" @click="forgot">忘记密码？</span>
          </div>

          <el-button class="submit" type="primary" :loading="loading" @click="submit">
            进入管理后台
            <el-icon class="right"><Right /></el-icon>
          </el-button>
        </el-form>

        <div class="demo-hint">
          <el-icon><InfoFilled /></el-icon>
          <div>
            <strong>演示账号</strong>
            <span>admin / 本地设置的密码</span>
          </div>
          <el-button link type="primary" @click="fillDemo">一键填入</el-button>
        </div>

        <div class="form-foot">
          <span>© 2026 实验室安全知识库</span>
          <span>仅限授权管理员访问</span>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const formRef = ref()
const loading = ref(false)
const remember = ref(true)
const form = reactive({
  username: localStorage.getItem('lab_admin_remember') || 'admin',
  password: ''
})
const rules = {
  username: [
    { required: true, message: '请输入管理员账号', trigger: 'blur' },
    { min: 4, max: 32, message: '账号长度应为4~32位', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入登录密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度应为6~32位', trigger: 'blur' }
  ]
}

onMounted(() => {
  if (!form.password) form.password = ''
})

function fillDemo() {
  form.username = 'admin'
  form.password = ''
}

async function submit() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (error) {
    return
  }
  loading.value = true
  try {
    await auth.login({ username: form.username.trim(), password: form.password })
    if (remember.value) {
      localStorage.setItem('lab_admin_remember', form.username.trim())
    } else {
      localStorage.removeItem('lab_admin_remember')
    }
    ElMessage.success('登录成功')
    const redirect = route.query.redirect || '/dashboard'
    router.replace(redirect)
  } catch (error) {
    ElMessage.error(error.message || '登录失败')
  } finally {
    loading.value = false
  }
}

function forgot() {
  ElMessage.info('请联系系统管理员重置密码')
}
</script>

<style scoped>
.login-page {
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(420px, 0.85fr);
  min-height: 100vh;
  background: #f7faf8;
}

.brand-side {
  position: relative;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding: 38px 52px 28px;
  color: #eaf8f2;
  background:
    radial-gradient(circle at 78% 24%, rgba(118, 206, 173, 0.22), transparent 32%),
    radial-gradient(circle at 12% 82%, rgba(78, 153, 132, 0.18), transparent 34%),
    linear-gradient(152deg, #123f3c 0%, #0d2f2e 62%, #082524 100%);
}

.grid-glow {
  position: absolute;
  inset: 0;
  opacity: 0.3;
  background-image:
    linear-gradient(rgba(168, 224, 203, 0.1) 1px, transparent 1px),
    linear-gradient(90deg, rgba(168, 224, 203, 0.1) 1px, transparent 1px);
  background-size: 54px 54px;
  mask-image: linear-gradient(135deg, #000 10%, transparent 72%);
}

.brand-top {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  gap: 13px;
}

.logo {
  display: grid;
  width: 46px;
  height: 46px;
  color: #a8e2ce;
  border: 1px solid rgba(168, 226, 206, 0.38);
  border-radius: 13px;
  background: rgba(255, 255, 255, 0.06);
  place-items: center;
}

.logo svg {
  width: 29px;
  height: 29px;
}

.brand-name {
  font-family: Georgia, "Times New Roman", serif;
  font-size: 16px;
  letter-spacing: 1.4px;
}

.brand-sub {
  margin-top: 4px;
  color: #9fc7b8;
  font-size: 12px;
  letter-spacing: 0.5px;
}

.hero {
  position: relative;
  z-index: 2;
  max-width: 590px;
  margin: auto 0;
  padding: 50px 0 120px;
}

.eyebrow {
  margin-bottom: 20px;
  color: #8ed4bb;
  font-family: "Times New Roman", serif;
  font-size: 11px;
  letter-spacing: 2.4px;
}

.hero h1 {
  margin: 0;
  font-size: clamp(34px, 3.5vw, 54px);
  font-weight: 600;
  line-height: 1.3;
  letter-spacing: 1px;
}

.hero p {
  max-width: 520px;
  margin: 22px 0 0;
  color: #aacbc0;
  font-size: 14px;
  line-height: 2;
}

.feature-row {
  display: flex;
  flex-wrap: wrap;
  gap: 18px;
  margin-top: 34px;
}

.feature {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #cbe6dc;
  font-size: 12px;
}

.feature .el-icon {
  color: #8ed4bb;
}

.brand-visual {
  position: absolute;
  right: 5%;
  bottom: 10%;
  width: 330px;
  height: 330px;
  opacity: 0.9;
}

.flask {
  position: absolute;
  inset: 55px 60px;
  z-index: 2;
}

.flask svg {
  width: 100%;
  height: 100%;
}

.orbit {
  position: absolute;
  border: 1px solid rgba(151, 220, 198, 0.18);
  border-radius: 50%;
}

.orbit-one {
  inset: 10px;
}

.orbit-two {
  inset: 42px;
  border-style: dashed;
}

.molecule {
  position: absolute;
  display: flex;
  align-items: center;
}

.molecule i {
  display: block;
  width: 9px;
  height: 9px;
  margin-right: 20px;
  background: #7fd0b1;
  border-radius: 50%;
  box-shadow: 0 0 16px rgba(127, 208, 177, 0.7);
}

.molecule i::after {
  position: absolute;
  width: 20px;
  height: 1px;
  content: "";
  background: rgba(127, 208, 177, 0.45);
  transform: translate(9px, 4px);
}

.molecule i:last-child::after {
  display: none;
}

.m1 {
  top: 20px;
  left: 22px;
}

.m2 {
  right: 12px;
  bottom: 88px;
}

.brand-foot {
  position: relative;
  z-index: 2;
  color: #73998b;
  font-size: 11px;
  letter-spacing: 0.6px;
}

.form-side {
  display: grid;
  padding: 32px;
  background:
    radial-gradient(circle at 100% 0%, #eaf4ef 0%, transparent 36%),
    #f7faf8;
  place-items: center;
}

.form-card {
  width: min(420px, 100%);
  padding: 36px 36px 24px;
  background: #fff;
  border: 1px solid #e2ebe6;
  border-radius: 18px;
  box-shadow: 0 30px 80px rgba(20, 55, 44, 0.09);
}

.form-badge {
  display: inline-flex;
  padding: 5px 9px;
  color: #2b7a67;
  font-family: "Times New Roman", serif;
  font-size: 9px;
  letter-spacing: 1.6px;
  background: #edf7f2;
  border-radius: 5px;
}

.form-head h2 {
  margin: 16px 0 7px;
  font-size: 27px;
  font-weight: 650;
  letter-spacing: -0.5px;
}

.form-head p {
  margin: 0 0 28px;
  color: #84938c;
  font-size: 13px;
}

.form-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: -2px 0 22px;
}

.help {
  color: #2b7a67;
  font-size: 12px;
  cursor: pointer;
}

.submit {
  width: 100%;
  height: 46px;
  font-size: 14px;
  letter-spacing: 0.5px;
  background: linear-gradient(100deg, #1f6f5f, #2a8370);
  border: none;
}

.right {
  margin-left: 6px;
}

.demo-hint {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 23px;
  padding: 12px 13px;
  color: #62766e;
  background: #f4f9f6;
  border: 1px dashed #cfe1d9;
  border-radius: 9px;
}

.demo-hint .el-icon {
  color: #3f8b76;
}

.demo-hint div {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 3px;
}

.demo-hint strong {
  font-size: 11px;
  font-weight: 600;
}

.demo-hint span {
  font-family: "Times New Roman", monospace;
  font-size: 12px;
  letter-spacing: 0.5px;
}

.form-foot {
  display: flex;
  justify-content: space-between;
  margin-top: 30px;
  padding-top: 17px;
  color: #a0ada7;
  font-size: 10px;
  border-top: 1px solid #eef3f0;
}

@media (max-width: 980px) {
  .login-page {
    grid-template-columns: 1fr;
  }

  .brand-side {
    min-height: 320px;
    padding: 28px;
  }

  .hero {
    padding: 42px 0 0;
  }

  .hero h1 {
    font-size: 34px;
  }

  .hero p,
  .brand-visual,
  .brand-foot {
    display: none;
  }

  .form-side {
    padding: 28px 16px 48px;
  }
}
</style>
