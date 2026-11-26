<template>
  <div class="auth-page">
    <div class="auth-shell">
      <!-- 品牌区 -->
      <aside class="auth-brand">
        <div class="brand-top">
          <div class="brand-badge"><i></i><i></i></div>
          <div>
            <div class="logo-text">智约</div>
            <div class="logo-sub">LAB BOOKING PLATFORM</div>
          </div>
        </div>

        <div class="brand-copy">
          <h1>实验室设备<br />预约管理平台</h1>
          <p>
            面向高校实验室的一站式服务平台，设备预约、审批流转、耗材领用与数据统计全部线上完成，
            让有限的实验资源高效运转。
          </p>
        </div>

        <ul class="brand-features">
          <li>
            <span class="feat-icon"><el-icon><Monitor /></el-icon></span>
            <div>
              <b>设备在线预约</b>
              <small>按日期与 2 小时时段自助预约，实时查看占用情况</small>
            </div>
          </li>
          <li>
            <span class="feat-icon"><el-icon><Calendar /></el-icon></span>
            <div>
              <b>审批与使用闭环</b>
              <small>待审批、使用中、已归还全流程跟踪，逾期自动提醒</small>
            </div>
          </li>
          <li>
            <span class="feat-icon"><el-icon><DataAnalysis /></el-icon></span>
            <div>
              <b>数据可视化</b>
              <small>预约趋势、设备使用排行、分类占比一目了然</small>
            </div>
          </li>
        </ul>

        <div class="brand-foot">© 2026 智约 · 实验室管理中心 · 开放时间 08:00 - 20:00</div>
      </aside>

      <!-- 表单区 -->
      <section class="auth-panel">
        <div class="panel-head">
          <h2>欢迎回来</h2>
          <p>请使用学号 / 工号账号登录，开启你的实验室预约</p>
        </div>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          class="auth-form"
          @keyup.enter="submit"
        >
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="请输入用户名" clearable maxlength="30">
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入登录密码"
              show-password
              maxlength="30"
            >
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>

          <el-form-item style="margin-bottom: 14px">
            <div class="login-options">
              <el-checkbox v-model="remember">记住用户名</el-checkbox>
              <span class="text-muted">如忘记密码请联系实验室管理员</span>
            </div>
          </el-form-item>

          <el-button
            type="primary"
            class="auth-submit"
            :loading="loading"
            @click="submit"
          >
            {{ loading ? '登录中...' : '登 录' }}
          </el-button>
        </el-form>

        <div class="demo-box">
          <div class="demo-title">演示账号（点击自动填充）</div>
          <div class="demo-list">
            <button type="button" class="demo-item" @click="fillDemo('admin')">
              管理员 <b>admin / 123456</b>
            </button>
            <button type="button" class="demo-item" @click="fillDemo('student')">
              学生 <b>student / 123456</b>
            </button>
          </div>
        </div>

        <div class="panel-foot">
          还没有账号？<router-link to="/register">立即注册</router-link>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref(null)
const loading = ref(false)
const remember = ref(true)

const REMEMBER_KEY = 'lab_remember_username'

const form = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 30, message: '用户名长度为 3 - 30 个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 30, message: '密码长度为 6 - 30 个字符', trigger: 'blur' }
  ]
}

function fillDemo(type) {
  if (type === 'admin') {
    form.username = 'admin'
    form.password = ''
  } else {
    form.username = 'student'
    form.password = ''
  }
  formRef.value?.clearValidate()
  ElMessage.success(`已填充${type === 'admin' ? '管理员' : '学生'}演示账号`)
}

async function submit() {
  if (!formRef.value || loading.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  loading.value = true
  try {
    await userStore.login({
      username: form.username.trim(),
      password: form.password
    })
    if (remember.value) {
      localStorage.setItem(REMEMBER_KEY, form.username.trim())
    } else {
      localStorage.removeItem(REMEMBER_KEY)
    }
    ElMessage.success('登录成功，欢迎回来')
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    const target = redirect && redirect.startsWith('/') ? redirect : '/dashboard'
    await router.replace(target)
  } catch (e) {
    // 错误提示由 axios 拦截器统一处理
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  const saved = localStorage.getItem(REMEMBER_KEY)
  if (saved) form.username = saved
})
</script>

<style scoped>
.login-options {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  flex-wrap: wrap;
}

.login-options .text-muted {
  font-size: 11px;
}
</style>
