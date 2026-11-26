<template>
  <div class="admin-login">
    <div class="login-card">
      <div class="brand">
        <span class="brand-mark">云</span>
        <span>云选商城 · 管理后台</span>
      </div>
      <div class="sub">商品 · 库存 · 订单 · 会员 · 营销 · 数据看板</div>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="submit">
        <el-form-item label="账号" prop="username">
          <el-input v-model="form.username" placeholder="请输入后台账号" clearable />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" show-password placeholder="请输入密码" />
        </el-form-item>
        <el-button type="primary" class="submit" :loading="loading" @click="submit">登 录 后 台</el-button>
      </el-form>

      <div class="hint">
        演示账号：admin / 123456（管理员） · seller / 123456（商家）
      </div>
      <el-button link type="primary" class="back" @click="$router.push('/')">返回商城前台</el-button>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../../stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const loading = ref(false)
const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    const data = await userStore.login(form)
    if (data.user.role < 1) {
      userStore.logout()
      ElMessage.error('该账号不是商家或管理员，无法进入后台')
      return
    }
    ElMessage.success('登录成功')
    router.replace(route.query.redirect || '/admin/dashboard')
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.admin-login {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1f2d3d 0%, #2c3e50 55%, #34495e 100%);
  padding: 24px;
}

.login-card {
  width: 400px;
  background: #fff;
  border-radius: 16px;
  padding: 36px 38px 28px;
  box-shadow: 0 24px 60px rgba(0, 0, 0, 0.3);
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 21px;
  font-weight: 800;
  color: #1f2d3d;
}

.brand-mark {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: linear-gradient(135deg, #ff6a3d, #e4393c);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 19px;
}

.sub {
  color: #909399;
  font-size: 12px;
  margin: 10px 0 22px;
}

.submit {
  width: 100%;
  height: 42px;
  margin-top: 4px;
}

.hint {
  margin-top: 16px;
  font-size: 12px;
  color: #a8abb2;
  line-height: 1.7;
}

.back {
  margin-top: 8px;
}
</style>
