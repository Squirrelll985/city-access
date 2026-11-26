<template>
  <div class="login-page">
    <div class="login-card">
      <div class="brand">
        <el-icon :size="30" color="#409eff"><Reading /></el-icon>
        <h1>高考志愿填报系统</h1>
        <p>查院校 · 看位次 · 评风险 · 模拟填报</p>
      </div>

      <el-tabs v-model="tab" stretch>
        <el-tab-pane label="登录" name="login">
          <el-form ref="loginRef" :model="loginForm" :rules="loginRules" label-position="top">
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="loginForm.phone" placeholder="请输入手机号" maxlength="11" />
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input v-model="loginForm.password" type="password" show-password
                        placeholder="请输入密码" @keyup.enter="onLogin" />
            </el-form-item>
            <el-button type="primary" :loading="loading" style="width: 100%" @click="onLogin">
              登 录
            </el-button>
          </el-form>

          <div class="demo">
            <div class="demo-title">演示账号（密码均为 本地设置的密码）</div>
            <div class="demo-list">
              <el-tag v-for="d in demos" :key="d.phone" class="demo-tag" @click="fill(d)">
                {{ d.label }}
              </el-tag>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="注册" name="register">
          <el-form ref="regRef" :model="regForm" :rules="regRules" label-position="top">
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="regForm.phone" placeholder="11 位手机号" maxlength="11" />
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input v-model="regForm.password" type="password" show-password placeholder="6-20 位" />
            </el-form-item>
            <el-form-item label="姓名">
              <el-input v-model="regForm.realName" placeholder="选填" />
            </el-form-item>
            <el-form-item label="身份">
              <el-select v-model="regForm.role" style="width: 100%">
                <el-option label="高考考生" value="STUDENT" />
                <el-option label="考生家长" value="PARENT" />
                <el-option label="高中教师" value="TEACHER" />
              </el-select>
            </el-form-item>
            <el-form-item label="高考省份">
              <el-input v-model="regForm.province" placeholder="如：浙江" />
            </el-form-item>
            <el-button type="primary" :loading="loading" style="width: 100%" @click="onRegister">
              注 册
            </el-button>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { login, register } from '../api'
import { setAuth } from '../store/user'

const router = useRouter()
const route = useRoute()

const tab = ref('login')
const loading = ref(false)
const loginRef = ref()
const regRef = ref()

const loginForm = reactive({ phone: '', password: '' })
const regForm = reactive({ phone: '', password: '', realName: '', role: 'STUDENT', province: '' })

const demos = [
  { label: '管理员', phone: '13800000000' },
  { label: '教师', phone: '13800000001' },
  { label: '考生', phone: '13800000002' },
  { label: '家长', phone: '13800000003' }
]

const loginRules = {
  phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const regRules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度需为 6-20 位', trigger: 'blur' }
  ]
}

function fill(demo) {
  loginForm.phone = demo.phone
  loginForm.password = ''
}

async function onLogin() {
  const valid = await loginRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const res = await login({ ...loginForm })
    setAuth(res.data.token, res.data.user)
    ElMessage.success('登录成功')
    router.push(route.query.redirect || '/dashboard')
  } finally {
    loading.value = false
  }
}

async function onRegister() {
  const valid = await regRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await register({ ...regForm })
    ElMessage.success('注册成功，请登录')
    loginForm.phone = regForm.phone
    loginForm.password = regForm.password
    tab.value = 'login'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1f2d3d 0%, #3a5a86 100%);
}

.login-card {
  width: 420px;
  background: #fff;
  border-radius: 12px;
  padding: 28px 32px 32px;
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.25);
}

.brand {
  text-align: center;
  margin-bottom: 8px;
}

.brand h1 {
  font-size: 20px;
  margin: 8px 0 4px;
}

.brand p {
  margin: 0 0 12px;
  color: #909399;
  font-size: 12px;
}

.demo {
  margin-top: 18px;
  border-top: 1px dashed #e4e7ed;
  padding-top: 12px;
}

.demo-title {
  font-size: 12px;
  color: #909399;
  margin-bottom: 8px;
}

.demo-list {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.demo-tag {
  cursor: pointer;
}
</style>
