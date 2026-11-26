<template>
  <div class="auth-page">
    <div class="auth-decoration">
      <div class="brand-mark">S</div>
      <h1>学生信息管理系统</h1>
      <p>让学生数据管理更清晰、更高效</p>
      <div class="feature-list"><span>✓ 统一维护学生档案</span><span>✓ 支持快速查询与编辑</span><span>✓ 数据操作反馈明确</span></div>
    </div>
    <el-card class="auth-card" shadow="never">
      <div class="auth-title"><span>{{ registerMode ? '创建账号' : '欢迎回来' }}</span><small>{{ registerMode ? '注册后即可进入系统' : '使用账号登录管理平台' }}</small></div>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="submit">
        <el-form-item v-if="registerMode" label="显示名称" prop="displayName"><el-input v-model="form.displayName" placeholder="请输入显示名称" /></el-form-item>
        <el-form-item label="用户名" prop="username"><el-input v-model="form.username" placeholder="请输入用户名" /></el-form-item>
        <el-form-item label="密码" prop="password"><el-input v-model="form.password" type="password" show-password placeholder="请输入密码" /></el-form-item>
        <el-button class="submit-btn" type="primary" :loading="loading" @click="submit">{{ registerMode ? '注册' : '登录' }}</el-button>
      </el-form>
      <div class="auth-switch">{{ registerMode ? '已有账号？' : '还没有账号？' }}<el-link type="primary" :underline="false" @click="toggleMode">{{ registerMode ? '返回登录' : '立即注册' }}</el-link></div>
      <div v-if="!registerMode" class="demo-tip">演示账号：admin 或 demo　密码：123456</div>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'
const emit = defineEmits(['success'])
const registerMode = ref(false), loading = ref(false), formRef = ref()
const form = reactive({ username: '', password: '', displayName: '' })
const rules = { username: [{ required: true, message: '请输入用户名', trigger: 'blur' }], password: [{ required: true, min: 6, message: '密码至少6位', trigger: 'blur' }], displayName: [{ required: true, message: '请输入显示名称', trigger: 'blur' }] }
function toggleMode() { registerMode.value = !registerMode.value; formRef.value?.resetFields() }
async function submit() { if (!(await formRef.value.validate().catch(() => false))) return; loading.value = true; try { const result = await http.post(registerMode.value ? '/auth/register' : '/auth/login', form); ElMessage.success(result.message); if (!registerMode.value) emit('success', result.data); else { registerMode.value = false; form.password = '' } } finally { loading.value = false } }
</script>
