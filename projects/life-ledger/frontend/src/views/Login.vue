<template>
  <div class="login-page">
    <el-card class="login-card">
      <h2>生活记账助手</h2>
      <el-tabs v-model="mode">
        <el-tab-pane label="登录" name="login" />
        <el-tab-pane label="注册" name="register" />
      </el-tabs>
      <el-form :model="form" label-position="top">
        <el-form-item label="用户名"><el-input v-model="form.username" /></el-form-item>
        <el-form-item label="密码"><el-input v-model="form.password" show-password /></el-form-item>
        <el-form-item v-if="mode === 'register'" label="昵称"><el-input v-model="form.nickname" /></el-form-item>
        <el-form-item v-if="mode === 'register'" label="邮箱"><el-input v-model="form.email" /></el-form-item>
        <el-button type="primary" class="full" @click="submit">{{ mode === 'login' ? '登录' : '注册' }}</el-button>
      </el-form>
    </el-card>
  </div>
</template>

<script>
import { login, register } from '../api/user'

export default {
  data() {
    return { mode: 'login', form: { username: '', password: '', nickname: '', email: '' } }
  },
  methods: {
    async submit() {
      const result = this.mode === 'login' ? await login(this.form) : await register(this.form)
      localStorage.setItem('token', result.token)
      this.$router.push('/dashboard')
    }
  }
}
</script>
