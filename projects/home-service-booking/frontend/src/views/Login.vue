<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { login } from '../api'
import { setSession } from '../store'

const router = useRouter()
const route = useRoute()
const form = reactive({ username: '', password: '' })
const loading = ref(false)
const error = ref('')

const adminTip = route.query.admin === '1'

function useAccount(username, password) {
  form.username = username
  form.password = password
}

async function submit() {
  error.value = ''
  if (!form.username.trim() || !form.password) {
    error.value = '请输入用户名和密码'
    return
  }
  loading.value = true
  try {
    const data = await login(form.username.trim(), form.password)
    setSession(data.token, data.user)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    if (redirect) {
      router.replace(redirect)
    } else {
      router.replace(data.user.role === 'ADMIN' ? '/admin/providers' : '/services')
    }
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section class="login-page">
    <div class="login-card">
      <p class="eyebrow">ACCOUNT LOGIN</p>
      <h2>登录惠家政</h2>
      <p class="login-tip" v-if="adminTip">该页面需要管理员账号，请使用 admin 登录。</p>
      <p class="login-tip" v-else>普通用户登录后可以提交预约并查看订单状态。</p>

      <form @submit.prevent="submit">
        <label class="field">
          <span>用户名</span>
          <input v-model="form.username" autocomplete="username" placeholder="请输入用户名" />
        </label>
        <label class="field">
          <span>密码</span>
          <input v-model="form.password" type="password" autocomplete="current-password" placeholder="请输入密码" />
        </label>

        <p v-if="error" class="alert alert-error">{{ error }}</p>

        <button type="submit" class="btn btn-primary btn-block" :disabled="loading">
          {{ loading ? '登录中…' : '登录' }}
        </button>
      </form>

      <div class="demo-accounts">
        <span>演示账号：</span>
        <button type="button" class="link" @click="useAccount('demo', '123456')">demo / 123456（普通用户）</button>
        <button type="button" class="link" @click="useAccount('admin', '123456')">admin / 123456（管理员）</button>
      </div>
    </div>
  </section>
</template>
