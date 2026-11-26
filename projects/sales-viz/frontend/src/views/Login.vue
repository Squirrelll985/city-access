<template>
  <div class="login-page">
    <div class="left">
      <div class="left-inner">
        <div class="logo-row">
          <div class="logo-mark">惠</div>
          <span>惠邻生活超市</span>
        </div>
        <h1>让每一笔销售<br />都看得见</h1>
        <p class="desc">
          门店经营数据实时汇聚，销售趋势、品类结构、会员增长一屏掌握，
          为采购计划与促销决策提供依据。
        </p>
        <div class="stat-row">
          <div class="stat">
            <div class="num">80<span>+</span></div>
            <div class="label">在售商品</div>
          </div>
          <div class="stat">
            <div class="num">12<span>个月</span></div>
            <div class="label">销售流水</div>
          </div>
          <div class="stat">
            <div class="num">8<span>类</span></div>
            <div class="label">经营品类</div>
          </div>
        </div>
      </div>
      <div class="left-bg"></div>
    </div>

    <div class="right">
      <div class="form-box">
        <h2>账号登录</h2>
        <p class="sub">会员与管理员共用此入口，登录后自动进入对应界面</p>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="submit">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" size="large" placeholder="请输入用户名" :prefix-icon="User" clearable />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              size="large"
              placeholder="请输入密码"
              :prefix-icon="Lock"
              show-password
            />
          </el-form-item>
          <div class="row">
            <el-checkbox v-model="remember">记住用户名</el-checkbox>
            <span class="link" @click="$router.push('/register')">还没有账号？去注册</span>
          </div>
          <el-button type="primary" size="large" class="submit" :loading="loading" @click="submit">
            登 录
          </el-button>
        </el-form>

        <div class="demo">
          <div class="demo-title">体验账号</div>
          <div class="demo-item" @click="fill('admin')">
            <el-tag size="small" effect="dark" type="danger">管理端</el-tag>
            <span>admin / 123456</span>
          </div>
          <div class="demo-item" @click="fill('user')">
            <el-tag size="small" effect="dark" type="success">用户端</el-tag>
            <span>user01 / 123456</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { login } from '../api'
import { useUserStore } from '../stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref()
const loading = ref(false)
const remember = ref(true)
const form = ref({ username: 'admin', password: '123456' })

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

function fill(type) {
  if (type === 'admin') {
    form.value = { username: 'admin', password: '123456' }
  } else {
    form.value = { username: 'user01', password: '123456' }
  }
}

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    const res = await login(form.value)
    userStore.setLogin(res.data)
    ElMessage.success('欢迎回来，' + (res.data.realName || res.data.username))
    if (remember.value) {
      localStorage.setItem('smv_last_user', form.value.username)
    }
    const redirect = route.query.redirect
    if (redirect) {
      router.push(String(redirect))
    } else if (res.data.role === 'admin') {
      router.push('/admin/dashboard')
    } else {
      router.push('/')
    }
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  const last = localStorage.getItem('smv_last_user')
  if (last) {
    form.value.username = last
    form.value.password = ''
  }
})
</script>

<style scoped>
.login-page {
  display: flex;
  height: 100vh;
  background: #fff;
}

.left {
  flex: 1.15;
  position: relative;
  background: linear-gradient(145deg, #0f2417 0%, #17452c 55%, #1f6b3d 100%);
  color: #fff;
  display: flex;
  align-items: center;
  overflow: hidden;
}

.left-bg {
  position: absolute;
  right: -120px;
  bottom: -120px;
  width: 420px;
  height: 420px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.05);
}

.left-bg::after {
  content: "";
  position: absolute;
  left: -220px;
  top: -260px;
  width: 300px;
  height: 300px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.04);
}

.left-inner {
  position: relative;
  z-index: 2;
  padding: 0 8%;
}

.logo-row {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 18px;
  letter-spacing: 2px;
}

.logo-mark {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.15);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  font-weight: 700;
}

.left h1 {
  font-size: 44px;
  line-height: 1.35;
  margin: 46px 0 20px;
  font-weight: 600;
  letter-spacing: 2px;
}

.desc {
  width: 78%;
  font-size: 15px;
  line-height: 2;
  color: rgba(255, 255, 255, 0.72);
}

.stat-row {
  display: flex;
  gap: 56px;
  margin-top: 56px;
}

.stat .num {
  font-size: 32px;
  font-weight: 600;
}

.stat .num span {
  font-size: 14px;
  margin-left: 3px;
  font-weight: 400;
}

.stat .label {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.6);
  margin-top: 4px;
}

.right {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fff;
}

.form-box {
  width: 400px;
}

.form-box h2 {
  font-size: 26px;
  margin: 0 0 8px;
  color: #14532d;
}

.sub {
  color: #94a3b8;
  font-size: 13px;
  margin: 0 0 26px;
}

.row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.link {
  color: #2f9e44;
  font-size: 13px;
  cursor: pointer;
}

.submit {
  width: 100%;
  height: 46px;
  font-size: 16px;
  letter-spacing: 4px;
  background: #2f9e44;
  border-color: #2f9e44;
}

.demo {
  margin-top: 34px;
  border-top: 1px dashed #e2e8f0;
  padding-top: 18px;
}

.demo-title {
  font-size: 13px;
  color: #94a3b8;
  margin-bottom: 10px;
}

.demo-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  border-radius: 8px;
  background: #f8fafc;
  margin-bottom: 8px;
  cursor: pointer;
  font-size: 13px;
  color: #475569;
}

.demo-item:hover {
  background: #eef6f0;
}
</style>
