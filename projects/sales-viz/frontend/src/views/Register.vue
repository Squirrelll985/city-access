<template>
  <div class="reg-page">
    <div class="card">
      <div class="head">
        <div class="logo-mark">惠</div>
        <div>
          <div class="title">会员注册</div>
          <div class="sub">注册即成为普通会员，消费可累积积分并升级</div>
        </div>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px" size="large">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="4-20 位字母或数字" clearable />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" placeholder="6-20 位" show-password />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirm">
          <el-input v-model="form.confirm" type="password" placeholder="请再次输入密码" show-password />
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="form.realName" placeholder="用于收货与积分查询" clearable />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="11 位手机号" maxlength="11" clearable />
        </el-form-item>
        <el-button type="primary" class="btn" :loading="loading" @click="submit">立即注册</el-button>
        <div class="foot">
          已有账号？<span class="link" @click="$router.push('/login')">返回登录</span>
        </div>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register } from '../api'

const router = useRouter()
const formRef = ref()
const loading = ref(false)
const form = ref({ username: '', password: '', confirm: '', realName: '', phone: '' })

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 4, max: 20, message: '长度为 4-20 位', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '长度为 6-20 位', trigger: 'blur' }
  ],
  confirm: [
    {
      validator: (rule, value, callback) => {
        if (value !== form.value.password) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [{ pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }]
}

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    await register({
      username: form.value.username,
      password: form.value.password,
      realName: form.value.realName,
      phone: form.value.phone
    })
    ElMessage.success('注册成功，请登录')
    router.push('/login')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.reg-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(140deg, #eef6f0, #f4f6f8 60%, #e8f0f7);
}

.card {
  width: 520px;
  background: #fff;
  border-radius: 16px;
  padding: 34px 40px 28px;
  box-shadow: 0 18px 48px rgba(15, 23, 42, 0.1);
}

.head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 26px;
}

.logo-mark {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  background: linear-gradient(135deg, #2f9e44, #69c36b);
  color: #fff;
  font-size: 24px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}

.title {
  font-size: 21px;
  font-weight: 600;
  color: #14532d;
}

.sub {
  font-size: 13px;
  color: #94a3b8;
  margin-top: 4px;
}

.btn {
  width: 100%;
  height: 46px;
  background: #2f9e44;
  border-color: #2f9e44;
  letter-spacing: 2px;
}

.foot {
  text-align: center;
  margin-top: 16px;
  font-size: 13px;
  color: #94a3b8;
}

.link {
  color: #2f9e44;
  cursor: pointer;
}
</style>
