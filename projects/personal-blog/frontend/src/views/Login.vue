<template>
  <div class="auth-page">
    <div class="auth-card">
      <aside class="auth-aside">
        <router-link to="/" class="auth-aside__brand">
          <span class="brand-mark">博</span>
          <strong>个人博客</strong>
        </router-link>
        <div class="auth-aside__body">
          <h2>欢迎回来，<br />继续记录你的思考</h2>
          <p>
            登录后可以参与文章评论，管理员还能进入后台管理文章、评论与站点数据。
          </p>
          <ul class="auth-points">
            <li><el-icon><CircleCheck /></el-icon>参与文章评论与回复</li>
            <li><el-icon><CircleCheck /></el-icon>管理员专属数据看板</li>
            <li><el-icon><CircleCheck /></el-icon>内容、分类与标签统一管理</li>
          </ul>
        </div>
        <div class="auth-aside__footer">© {{ year }} 个人博客 · Vue 3 + Vite</div>
      </aside>

      <div class="auth-form">
        <router-link to="/" class="auth-mobile-brand">
          <span class="brand-mark">博</span>个人博客
        </router-link>

        <div class="auth-form__head">
          <h1>登录账号</h1>
          <p>请输入你的用户名与密码，继续阅读与交流。</p>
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
              placeholder="请输入用户名"
              autocomplete="username"
              @keyup.enter="submit"
            >
              <template #prefix>
                <el-icon><User /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              size="large"
              show-password
              placeholder="请输入密码"
              autocomplete="current-password"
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
            :loading="userStore.loggingIn"
            @click="submit"
          >
            登录
          </el-button>
        </el-form>

        <div class="auth-extra">
          <span>
            还没有账号？<router-link :to="registerLink">立即注册</router-link>
          </span>
          <router-link to="/">返回首页</router-link>
        </div>

        <div class="auth-tip">
          <el-icon><InfoFilled /></el-icon>
          <span>管理员账号登录后自动进入后台管理，普通用户登录后返回博客首页。</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const formRef = ref(null)
const year = new Date().getFullYear()

const form = reactive({
  username: typeof route.query.username === 'string' ? route.query.username : '',
  password: ''
})

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度为 3 - 20 个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于 6 个字符', trigger: 'blur' }
  ]
}

const registerLink = computed(() => {
  const redirect = route.query.redirect
  return typeof redirect === 'string'
    ? { path: '/register', query: { redirect } }
    : '/register'
})

function safeRedirect() {
  const raw = route.query.redirect
  if (typeof raw !== 'string') return ''
  if (!raw.startsWith('/') || raw.startsWith('//')) return ''
  if (raw === '/login' || raw === '/register') return ''
  if (raw.startsWith('/admin') && !userStore.isAdmin) return ''
  return raw
}

async function submit() {
  if (userStore.loggingIn) return
  try {
    await formRef.value.validate()
  } catch (error) {
    return
  }
  try {
    await userStore.login({
      username: form.username.trim(),
      password: form.password
    })
    ElMessage.success('登录成功')
    const target = safeRedirect() || (userStore.isAdmin ? '/admin/dashboard' : '/')
    router.replace(target)
  } catch (error) {
    // 登录失败提示由请求拦截器统一处理
  }
}
</script>
