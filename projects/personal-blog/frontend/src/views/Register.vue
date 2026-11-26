<template>
  <div class="auth-page">
    <div class="auth-card">
      <aside class="auth-aside">
        <router-link to="/" class="auth-aside__brand">
          <span class="brand-mark">博</span>
          <strong>个人博客</strong>
        </router-link>
        <div class="auth-aside__body">
          <h2>创建账号，<br />加入这场长期记录</h2>
          <p>
            注册后即可在文章下方发表评论、回复其他读者，与作者一起把话题聊得再深入一点。
          </p>
          <ul class="auth-points">
            <li><el-icon><CircleCheck /></el-icon>发表评论与回复</li>
            <li><el-icon><CircleCheck /></el-icon>参与文章讨论</li>
            <li><el-icon><CircleCheck /></el-icon>登录状态自动保存</li>
          </ul>
        </div>
        <div class="auth-aside__footer">© {{ year }} 个人博客 · Vue 3 + Vite</div>
      </aside>

      <div class="auth-form">
        <router-link to="/" class="auth-mobile-brand">
          <span class="brand-mark">博</span>个人博客
        </router-link>

        <div class="auth-form__head">
          <h1>创建账号</h1>
          <p>填写以下信息完成注册，随后即可登录。</p>
        </div>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          @submit.prevent="submit"
        >
          <el-form-item label="用户名" prop="username">
            <el-input
              v-model.trim="form.username"
              size="large"
              placeholder="3 - 20 个字符，建议使用字母或数字"
              autocomplete="username"
            >
              <template #prefix>
                <el-icon><User /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item label="昵称" prop="nickname">
            <el-input
              v-model.trim="form.nickname"
              size="large"
              placeholder="展示在评论区的名字"
              autocomplete="nickname"
            >
              <template #prefix>
                <el-icon><Avatar /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item label="邮箱" prop="email">
            <el-input
              v-model.trim="form.email"
              size="large"
              placeholder="用于接收通知（不会公开展示）"
              autocomplete="email"
            >
              <template #prefix>
                <el-icon><Message /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              size="large"
              show-password
              placeholder="至少 6 个字符"
              autocomplete="new-password"
            >
              <template #prefix>
                <el-icon><Lock /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input
              v-model="form.confirmPassword"
              type="password"
              size="large"
              show-password
              placeholder="请再次输入密码"
              autocomplete="new-password"
              @keyup.enter="submit"
            >
              <template #prefix>
                <el-icon><Lock /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-button
            class="auth-submit"
            type="primary"
            size="large"
            :loading="loading"
            @click="submit"
          >
            注册账号
          </el-button>
        </el-form>

        <div class="auth-extra">
          <span>
            已有账号？<router-link :to="loginLink">去登录</router-link>
          </span>
          <router-link to="/">返回首页</router-link>
        </div>

        <div class="auth-tip">
          <el-icon><InfoFilled /></el-icon>
          <span>注册成功后需要重新登录，登录时将自动使用刚刚注册的账号。</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register } from '@/api/auth'

const route = useRoute()
const router = useRouter()

const formRef = ref(null)
const loading = ref(false)
const year = new Date().getFullYear()

const form = reactive({
  username: '',
  nickname: '',
  email: '',
  password: '',
  confirmPassword: ''
})

function validateConfirm(rule, value, callback) {
  if (!value) {
    callback(new Error('请再次输入密码'))
  } else if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度为 3 - 20 个字符', trigger: 'blur' },
    {
      pattern: /^[a-zA-Z0-9_]+$/,
      message: '用户名只能包含字母、数字与下划线',
      trigger: 'blur'
    }
  ],
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { min: 2, max: 20, message: '昵称长度为 2 - 20 个字符', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度为 6 - 32 个字符', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, validator: validateConfirm, trigger: 'blur' }
  ]
}

const loginLink = computed(() => {
  const query = {}
  if (form.username) query.username = form.username
  if (typeof route.query.redirect === 'string') query.redirect = route.query.redirect
  return Object.keys(query).length ? { path: '/login', query } : '/login'
})

async function submit() {
  if (loading.value) return
  try {
    await formRef.value.validate()
  } catch (error) {
    return
  }
  loading.value = true
  try {
    await register({
      username: form.username.trim(),
      password: form.password,
      nickname: form.nickname.trim(),
      email: form.email.trim()
    })
    ElMessage.success('注册成功，请使用新账号登录')
    const query = { username: form.username.trim() }
    if (typeof route.query.redirect === 'string') {
      query.redirect = route.query.redirect
    }
    router.replace({ path: '/login', query })
  } catch (error) {
    // 错误提示由请求拦截器统一处理
  } finally {
    loading.value = false
  }
}
</script>
