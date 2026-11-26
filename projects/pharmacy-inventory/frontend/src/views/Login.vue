<template>
  <div class="login">
    <section class="visual">
      <div class="brand"><b>✚ 康邻药房</b><span>PHARMACY CLOUD</span></div>
      <div class="hero"><small>PHARMACY MANAGEMENT</small><h1>让每一份健康<br>都被妥善管理</h1><p>智慧库存 · 高效协作 · 安心服务</p></div>
      <footer>© 2026 康邻药房库存管理系统</footer>
    </section>
    <section class="panel">
      <div class="form">
        <div class="welcome">欢迎回来 ✦</div><h2>登录系统</h2>
        <p>使用您的工作账号进入药房管理平台</p>
        <el-form label-position="top" @submit.prevent="submit">
          <el-form-item label="账号"><el-input v-model.trim="form.username" :prefix-icon="User" size="large" autocomplete="username" /></el-form-item>
          <el-form-item label="密码"><el-input v-model="form.password" type="password" show-password :prefix-icon="Lock" size="large" autocomplete="current-password" @keyup.enter="submit" /></el-form-item>
          <el-button native-type="submit" type="primary" size="large" class="submit" :loading="loading">登 录　→</el-button>
        </el-form>
        <div class="demo-title">演示账号 <span>点击自动填入</span></div>
        <div class="demo-list">
          <button type="button" class="demo-account" @click="fill('admin','admin123')"><span class="role-icon admin">管</span><span><b>系统管理员</b><small>admin / admin123</small></span><el-tag size="small">管理员</el-tag></button>
          <button type="button" class="demo-account" @click="fill('operator','operator123')"><span class="role-icon operator">员</span><span><b>库存操作员</b><small>operator / operator123</small></span><el-tag size="small" type="success">操作员</el-tag></button>
        </div>
        <div class="hint">管理员可维护用户及药品资料；操作员可办理入库并查看业务资料。</div>
      </div>
    </section>
  </div>
</template>
<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import api from '../api'

const router = useRouter()
const loading = ref(false)
const form = reactive({ username: 'admin', password: 'admin123' })
function fill(username, password) { form.username = username; form.password = password }
async function submit() {
  if (loading.value) return
  if (!form.username || !form.password) { ElMessage.warning('请输入账号和密码'); return }
  loading.value = true
  try {
    const r = await api.post('/auth/login', form)
    if (!r?.token || !r?.user) throw new Error('登录接口返回数据不完整，请重启后端后重试')
    localStorage.setItem('campus_token', r.token)
    localStorage.setItem('campus_user', JSON.stringify(r.user))
    ElMessage.success(`欢迎，${r.user.real_name || r.user.realName || r.user.username}`)
    router.push('/dashboard')
  } catch (e) {
    const status = e.response?.status
    const message = e.response?.data?.message
    if (status === 401 || status === 403) ElMessage.error(message || '账号或密码错误，或账号已停用')
    else if (!e.response) ElMessage.error('无法连接药店后端，请确认后端已启动（端口 8083）且数据库连接正常')
    else ElMessage.error(message || e.message || '登录失败，请检查账号信息')
  } finally { loading.value = false }
}
</script>
<style scoped>
.login{min-height:100vh;display:grid;grid-template-columns:1.05fr .95fr;background:#fff}.visual{background:linear-gradient(145deg,#1749b7,#2669e8 54%,#59a1ff);color:#fff;padding:48px 9%;display:flex;flex-direction:column}.brand{font-size:20px;display:flex;align-items:center;gap:13px}.brand span{font-size:9px;letter-spacing:1.8px;opacity:.65}.hero{margin:auto 0}.hero small{letter-spacing:3px;opacity:.7}.hero h1{font-size:46px;line-height:1.38;letter-spacing:2px;margin:18px 0}.hero p{opacity:.8;letter-spacing:2px}.visual footer{font-size:11px;opacity:.55}.panel{display:grid;place-items:center;padding:40px}.form{width:min(400px,100%)}.welcome{color:#356df3;font-weight:600}.form h2{font-size:30px;margin:12px 0 7px}.form>p{color:#8b97a9;font-size:13px;margin:0 0 30px}.submit{width:100%;height:48px;border-radius:9px}.demo-title{margin:25px 0 10px;font-size:13px;font-weight:650;color:#33415b}.demo-title span{float:right;color:#a2adbd;font-size:11px;font-weight:400}.demo-list{display:grid;gap:9px}.demo-account{border:1px solid #edf0f6;background:#fff;border-radius:10px;padding:10px 12px;display:flex;align-items:center;gap:10px;text-align:left;cursor:pointer;transition:.18s}.demo-account:hover{border-color:#b9ccfb;background:#f8faff;transform:translateY(-1px)}.demo-account>span:nth-child(2){flex:1}.demo-account b,.demo-account small{display:block}.demo-account b{font-size:12px;color:#34425c}.demo-account small{font-size:11px;color:#98a3b4;margin-top:3px}.role-icon{width:34px;height:34px;border-radius:10px;display:grid;place-items:center;font-weight:700}.role-icon.admin{background:#eaf0ff;color:#356df3}.role-icon.operator{background:#e8faf3;color:#16aa7a}.hint{margin-top:14px;color:#8d99ac;font-size:11px;line-height:1.7}@media(max-width:800px){.login{grid-template-columns:1fr}.visual{display:none}.panel{min-height:100vh}}
</style>
