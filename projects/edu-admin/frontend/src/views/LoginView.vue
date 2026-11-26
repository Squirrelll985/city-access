<template>
  <div class="auth-page">
    <section class="auth-hero">
      <div class="hero-brand">
        <div class="hero-logo">教</div>
        <div>
          <strong>高校教务综合管理系统</strong>
          <small>ACADEMIC AFFAIRS PLATFORM</small>
        </div>
      </div>

      <div class="hero-main">
        <span class="hero-eyebrow">● 2026 课程设计 · 教务管理平台</span>
        <h1>让每一份<br /><em>学生数据</em>都有迹可循</h1>
        <p>
          覆盖学生档案、班级、课程、成绩与统计分析的一体化教务平台。
          从录入到分析，用清晰的数据洞察支撑每一次教学决策。
        </p>
        <div class="hero-features">
          <div class="hero-feature">
            <el-icon><UserFilled /></el-icon>
            <div>
              <b>学生档案中心</b>
              <span>多条件检索、批量导入导出、完整成绩单</span>
            </div>
          </div>
          <div class="hero-feature">
            <el-icon><Reading /></el-icon>
            <div>
              <b>课程与班级</b>
              <span>班级归属、课程学分、开课学期统一维护</span>
            </div>
          </div>
          <div class="hero-feature">
            <el-icon><TrendCharts /></el-icon>
            <div>
              <b>成绩统计分析</b>
              <span>分数段分布、及格率、GPA 与班级排名</span>
            </div>
          </div>
          <div class="hero-feature">
            <el-icon><Lock /></el-icon>
            <div>
              <b>安全与审计</b>
              <span>角色权限控制、密码加密、操作日志留痕</span>
            </div>
          </div>
        </div>
      </div>

      <div class="hero-foot">
        <div><b>8</b>核心业务模块</div>
        <div><b>33</b>示例学生数据</div>
        <div><b>100%</b>操作可追溯</div>
      </div>
    </section>

    <section class="auth-panel">
      <div class="auth-card fade-up">
        <div class="auth-tabs">
          <button class="auth-tab" :class="{ active: mode === 'login' }" @click="switchMode('login')">
            账号登录
          </button>
          <button class="auth-tab" :class="{ active: mode === 'register' }" @click="switchMode('register')">
            注册账号
          </button>
        </div>

        <h2>{{ mode === 'login' ? '欢迎回来' : '创建教师账号' }}</h2>
        <p class="auth-sub">
          {{ mode === 'login' ? '使用教务账号登录，进入管理后台' : '注册后默认为教师角色，可维护教务数据' }}
        </p>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="submit">
          <el-form-item v-if="mode === 'register'" label="显示名称" prop="displayName">
            <el-input v-model="form.displayName" placeholder="例如：王老师" />
          </el-form-item>
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="请输入用户名" autocomplete="username" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              show-password
              placeholder="请输入密码"
              autocomplete="current-password"
            />
          </el-form-item>
          <el-button class="auth-submit" type="primary" :loading="loading" @click="submit">
            {{ mode === 'login' ? '登 录' : '注 册' }}
          </el-button>
        </el-form>

        <div class="demo-block">
          <div class="demo-title">演示账号（点击自动填充，密码均为 本地设置的密码）</div>
          <div class="demo-accounts">
            <div class="demo-account" @click="fillDemo('admin')">
              <b>admin</b>
              <span>系统管理员 · 全部权限</span>
            </div>
            <div class="demo-account" @click="fillDemo('teacher')">
              <b>teacher</b>
              <span>教师 · 教务操作</span>
            </div>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from '../api'
import { setAuth } from '../store/auth'

const router = useRouter()
const route = useRoute()
const formRef = ref(null)
const loading = ref(false)
const mode = ref('login')

const form = reactive({ username: '', password: '', displayName: '' })

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少 6 位', trigger: 'blur' }
  ],
  displayName: [{ required: true, message: '请输入显示名称', trigger: 'blur' }]
}

function switchMode(next) {
  mode.value = next
  formRef.value?.clearValidate()
}

function fillDemo(username) {
  mode.value = 'login'
  form.username = username
  form.password = ''
}

async function submit() {
  if (!(await formRef.value.validate().catch(() => false))) return
  loading.value = true
  try {
    if (mode.value === 'login') {
      const result = await authApi.login({ username: form.username.trim(), password: form.password })
      setAuth(result.data)
      ElMessage.success(`欢迎回来，${result.data.user.displayName || result.data.user.username}`)
      const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/dashboard'
      router.replace(redirect)
    } else {
      await authApi.register({
        username: form.username.trim(),
        password: form.password,
        displayName: form.displayName.trim()
      })
      ElMessage.success('注册成功，请使用新账号登录')
      mode.value = 'login'
      form.password = ''
    }
  } finally {
    loading.value = false
  }
}
</script>
