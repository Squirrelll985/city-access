<template>
  <div class="login-page">
    <div class="login-box">
      <h2>校园失物招领管理系统</h2>
      <p class="sub">Campus Lost &amp; Found Management System</p>
      <el-form ref="form" :model="form" :rules="rules" @submit.native.prevent>
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" prefix-icon="el-icon-user"/>
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="请输入密码"
                    prefix-icon="el-icon-lock" show-password @keyup.enter.native="submit"/>
        </el-form-item>
        <el-button type="primary" :loading="loading" class="login-btn" @click="submit">登 录</el-button>
        <div class="extra">
          <span>还没有账号？</span>
          <el-link type="primary" :underline="false" @click="$router.push('/register')">立即注册</el-link>
        </div>
      </el-form>
      <p class="tip">测试账号：admin / 123456（管理员），zhangsan / 123456（普通用户）</p>
    </div>
  </div>
</template>

<script>
import { login } from '../api'

export default {
  name: 'Login',
  data() {
    return {
      loading: false,
      form: { username: '', password: '' },
      rules: {
        username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
        password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
      }
    }
  },
  methods: {
    submit() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        this.loading = true
        login(this.form).then(res => {
          localStorage.setItem('token', res.data.token)
          localStorage.setItem('user', JSON.stringify(res.data.user))
          this.$message.success('登录成功')
          this.$router.push('/')
        }).finally(() => {
          this.loading = false
        })
      })
    }
  }
}
</script>

<style scoped>
.login-page {
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1f6feb 0%, #4aa3ff 100%);
}

.login-box {
  width: 400px;
  padding: 36px 32px 24px;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.18);
  text-align: center;
}

.login-box h2 {
  margin: 0 0 6px;
  font-size: 22px;
  color: #1f2d3d;
}

.sub {
  margin: 0 0 24px;
  color: #909399;
  font-size: 12px;
}

.login-btn {
  width: 100%;
  margin-top: 4px;
}

.extra {
  margin-top: 14px;
  font-size: 13px;
  color: #606266;
}

.tip {
  margin-top: 18px;
  font-size: 12px;
  color: #a8abb2;
  line-height: 1.6;
}
</style>
