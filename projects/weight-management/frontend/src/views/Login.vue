<template>
  <main class="login-screen">
    <section class="login-story">
      <div class="login-logo"><i>✿</i>轻盈计划 <span class="muted">/ HEALTH JOURNAL</span></div>
      <div class="login-kicker">A GENTLER WAY TO GET HEALTHIER</div>
      <h1>把健康目标，<br><em>过成日常习惯。</em></h1>
      <p>记录每一次选择，见证身体慢慢改变。用清晰的数据陪伴你的减脂旅程，把关注放回规律、营养与长期健康。</p>
      <div class="login-values"><span>✦ 体重趋势</span><span>✦ 饮食与运动</span><span>✦ 个性化计划</span></div>
      <div class="login-illustration"><span class="orb"></span><span class="leaf-shape">❧</span></div>
    </section>
    <section class="login-card">
      <div class="eyebrow">WELCOME BACK</div><h2>{{ registering ? '创建健康档案' : '登录你的账号' }}</h2>
      <p>{{ registering ? '先创建账号，开始记录自己的健康数据。' : '每一次记录，都让目标更清晰一些。' }}</p>
      <el-form label-position="top" @submit.prevent="submit">
        <el-form-item label="账号"><el-input v-model.trim="form.username" size="large" autocomplete="username" placeholder="请输入账号" :prefix-icon="User" /></el-form-item>
        <el-form-item label="密码"><el-input v-model="form.password" size="large" type="password" show-password autocomplete="current-password" placeholder="请输入密码" :prefix-icon="Lock" @keyup.enter="submit" /></el-form-item>
        <el-form-item v-if="registering" label="称呼"><el-input v-model.trim="form.realName" size="large" placeholder="怎么称呼你" /></el-form-item>
        <el-button native-type="submit" class="login-submit" type="primary" :loading="loading">{{ registering ? '注册并进入' : '登录系统' }}　→</el-button>
      </el-form>
      <div v-if="!registering" class="demo-row"><button type="button" @click="fill('user','user123')">体验用户　user / user123</button><button type="button" @click="fill('admin','admin123')">管理员　admin / admin123</button></div>
      <div class="switch-row">{{ registering ? '已有账号？' : '还没有账号？' }} <a @click="toggle">{{ registering ? '返回登录' : '免费注册' }}</a></div>
    </section>
  </main>
</template>
<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import api, { messageOf } from '../api'
const router = useRouter(), loading = ref(false), registering = ref(false)
const form = reactive({ username: '', password: '', realName: '' })
function fill(username, password) { form.username = username; form.password = password }
function toggle() { registering.value = !registering.value; form.password = '' }
async function submit() {
  if (loading.value) return
  if (!form.username || !form.password) { ElMessage.warning('请输入账号和密码'); return }
  loading.value = true
  try {
    if (registering.value) {
      await api.post('/auth/register', form)
      ElMessage.success('注册成功，请登录')
      registering.value = false; form.password = ''
      return
    }
    const result = await api.post('/auth/login', form)
    if (!result?.token || !result?.user) throw new Error('登录接口返回数据不完整，请确认后端版本')
    localStorage.setItem('campus_token', result.token)
    localStorage.setItem('campus_user', JSON.stringify(result.user))
    ElMessage.success(`欢迎回来，${result.user.realName || result.user.real_name || result.user.username}`)
    await router.push('/dashboard')
  } catch (e) { ElMessage.error(messageOf(e, '登录失败，请检查后端连接和数据库配置')) }
  finally { loading.value = false }
}
</script>
