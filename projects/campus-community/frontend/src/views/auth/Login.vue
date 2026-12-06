<template>
  <div class="login-page min-h-screen flex items-center justify-center relative overflow-hidden">
    <div class="absolute inset-0 bg-cover bg-center" :style="{ backgroundImage: `url(${loginBg})` }" />
    <div class="absolute inset-0 bg-black/30" />

    <div
      v-motion
      :initial="{ opacity: 0, y: 40 }"
      :enter="{ opacity: 1, y: 0, transition: { duration: 600 } }"
      class="login-card glass-card relative z-10 w-full max-w-md mx-4 p-8 shadow-2xl"
    >
      <div class="text-center mb-8">
        <div class="text-5xl mb-3">🎓</div>
        <h1 class="text-2xl font-bold gradient-text">高校智慧互动社区</h1>
        <p class="text-gray-500 dark:text-gray-400 mt-2 text-sm">欢迎回来，请登录您的账号</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" size="large" @submit.prevent="handleLogin">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名" :prefix-icon="User" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码" :prefix-icon="Lock" show-password @keyup.enter="handleLogin" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" class="w-full !h-11 !rounded-xl" :loading="loading" @click="handleLogin">
            登 录
          </el-button>
        </el-form-item>
      </el-form>

      <div class="text-center text-sm text-gray-500">
        还没有账号？
        <router-link to="/register" class="text-indigo-500 hover:text-indigo-600 font-medium">立即注册</router-link>
      </div>

      <div
        v-motion
        :initial="{ opacity: 0 }"
        :enter="{ opacity: 1, transition: { delay: 300, duration: 500 } }"
        class="mt-6 p-4 rounded-xl bg-indigo-50/80 dark:bg-indigo-900/20 border border-indigo-100 dark:border-indigo-800"
      >
        <p class="text-xs text-indigo-600 dark:text-indigo-300 font-medium mb-2">演示账号（密码均为 123456）</p>
        <div class="flex flex-wrap gap-2">
          <el-tag
            v-for="acc in demoAccounts"
            :key="acc.username"
            class="cursor-pointer hover:opacity-80 transition-opacity"
            effect="plain"
            @click="fillDemo(acc.username)"
          >
            {{ acc.label }}
          </el-tag>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { User, Lock } from '@element-plus/icons-vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import loginBg from '@/assets/login-campus-bg.png'

const router = useRouter()
const authStore = useAuthStore()

const formRef = ref<FormInstance>()
const loading = ref(false)

const form = reactive({
  username: '',
  password: '',
})

const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

const demoAccounts = [
  { username: 'admin', label: '管理员 admin' },
  { username: 'teacher', label: '教师 teacher' },
  { username: 'student', label: '学生 student' },
]

function fillDemo(username: string) {
  form.username = username
  form.password = '123456'
}

async function handleLogin() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await authStore.login(form.username, form.password)
    ElMessage.success('登录成功')
    router.push('/dashboard')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  background: #f0f4ff;
}

.login-card {
  background: rgba(255, 255, 255, 0.85);
}

.blob {
  position: absolute;
  border-radius: 50%;
  filter: blur(80px);
  animation: float 8s ease-in-out infinite;
}

.blob-1 {
  width: 400px;
  height: 400px;
  background: #818cf8;
  top: -100px;
  left: -100px;
}

.blob-2 {
  width: 300px;
  height: 300px;
  background: #f472b6;
  bottom: -50px;
  right: -50px;
  animation-delay: -3s;
}

.blob-3 {
  width: 250px;
  height: 250px;
  background: #a78bfa;
  top: 50%;
  left: 50%;
  animation-delay: -5s;
}

@keyframes float {
  0%, 100% { transform: translate(0, 0) scale(1); }
  50% { transform: translate(30px, -30px) scale(1.05); }
}
</style>
