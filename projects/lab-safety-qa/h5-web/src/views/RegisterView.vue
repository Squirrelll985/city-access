<template>
  <div class="register-page">
    <header class="register-head">
      <button class="back" @click="$router.replace('/home')"><van-icon name="arrow-left" /></button>
      <div class="kicker">JOIN THE KNOWLEDGE BASE</div>
      <h1>创建账号</h1>
      <p>注册后即可查阅完整规范、保存问答记录，并在下次登录时继续未完成的对话。</p>
    </header>

    <div class="register-card">
      <van-form @submit="submit">
        <van-cell-group inset>
          <van-field v-model="form.username" label="用户名" placeholder="4~20位字母、数字或下划线"
            :rules="[{ required: true, message: '请输入用户名' }, { pattern: /^[A-Za-z0-9_]{4,20}$/, message: '用户名为4~20位字母、数字或下划线' }]"
            clearable />
          <van-field v-model="form.nickname" label="昵称" placeholder="2~20个字符"
            :rules="[{ required: true, message: '请输入昵称' }, { validator: (v) => v.trim().length >= 2 && v.trim().length <= 20, message: '昵称长度应为2~20个字符' }]"
            clearable />
          <van-field v-model="form.password" type="password" label="密码" placeholder="6~32位，须含字母和数字"
            :rules="[{ required: true, message: '请输入密码' }, { pattern: /^(?=.*[A-Za-z])(?=.*\d).{6,32}$/, message: '密码须为6~32位并同时包含字母和数字' }]" />
          <van-field v-model="form.confirmPassword" type="password" label="确认密码" placeholder="请再次输入密码"
            :rules="[{ required: true, message: '请再次输入密码' }, { validator: samePassword, message: '两次输入的密码不一致' }]" />
        </van-cell-group>

        <div class="agreement">
          <van-checkbox v-model="agreed" icon-size="14px" checked-color="#1f6f5f">
            我已阅读并同意实验室安全知识库使用规范
          </van-checkbox>
        </div>

        <div class="submit-wrap">
          <van-button block round type="primary" native-type="submit" :loading="loading" loading-text="注册中...">
            注册并登录
          </van-button>
        </div>
      </van-form>

      <div class="switch-line">已有账号？<button @click="goLogin">直接登录</button></div>
    </div>

    <div class="register-foot">
      <van-icon name="shield-o" />
      <span>账号信息仅用于校内安全知识服务</span>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showFailToast, showSuccessToast } from 'vant'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const loading = ref(false)
const agreed = ref(true)
const form = reactive({
  username: '',
  nickname: '',
  password: '',
  confirmPassword: ''
})

function samePassword(value) {
  return value === form.password
}

function goLogin() {
  router.push({ path: '/login', query: route.query })
}

async function submit() {
  if (!agreed.value) {
    showFailToast('请先阅读并同意使用规范')
    return
  }
  loading.value = true
  try {
    await auth.register({
      username: form.username.trim(),
      nickname: form.nickname.trim(),
      password: form.password,
      confirmPassword: form.confirmPassword
    })
    showSuccessToast('注册成功')
    const redirect = route.query.redirect || '/home'
    router.replace(redirect)
  } catch (error) {
    showFailToast(error.message || '注册失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.register-page {
  min-height: 100vh;
  padding-bottom: 30px;
  background: #f6f9f7;
}

.register-head {
  position: relative;
  padding: 20px 26px 38px;
  color: #effff8;
  background:
    radial-gradient(circle at 88% 12%, rgba(131, 212, 180, 0.23), transparent 34%),
    linear-gradient(150deg, #123f3c 0%, #0b2f2d 66%, #092524 100%);
}

.register-head::after {
  position: absolute;
  top: 24px;
  right: -48px;
  width: 180px;
  height: 180px;
  content: "";
  border: 1px solid rgba(181, 235, 215, 0.11);
  border-radius: 50%;
  box-shadow: 0 0 0 32px rgba(181, 235, 215, 0.022);
}

.back {
  display: grid;
  width: 34px;
  height: 34px;
  margin-bottom: 28px;
  color: #c8ecdd;
  font-size: 17px;
  cursor: pointer;
  background: rgba(255, 255, 255, 0.07);
  border: 1px solid rgba(191, 238, 221, 0.14);
  border-radius: 10px;
  place-items: center;
}

.kicker {
  color: #82c8ae;
  font-family: "Times New Roman", serif;
  font-size: 8px;
  letter-spacing: 2px;
}

h1 {
  margin: 9px 0 8px;
  font-size: 30px;
  font-weight: 600;
  letter-spacing: 1px;
}

.register-head p {
  max-width: 320px;
  margin: 0;
  color: #a5c9bb;
  font-size: 11px;
  line-height: 1.8;
}

.register-card {
  position: relative;
  z-index: 2;
  margin: -22px 16px 0;
  padding: 20px 0 17px;
  background: #fff;
  border: 1px solid #e6eee9;
  border-radius: 16px;
  box-shadow: 0 20px 45px rgba(14, 45, 35, 0.09);
}

:deep(.van-cell-group--inset) {
  margin: 0 16px;
  overflow: hidden;
  border: 1px solid #e7eee9;
  border-radius: 11px;
}

:deep(.van-field__label) {
  width: 67px;
  color: #596e64;
  font-size: 11px;
}

:deep(.van-field__control) {
  font-size: 12px;
}

.agreement {
  padding: 16px 20px 0;
  font-size: 10px;
}

:deep(.van-checkbox__label) {
  color: #81938a;
  font-size: 10px;
}

.submit-wrap {
  padding: 19px 18px 0;
}

:deep(.van-button--primary) {
  height: 45px;
  font-size: 14px;
  letter-spacing: 1px;
  background: linear-gradient(100deg, #1f6f5f, #2d816d);
  border: 0;
}

.switch-line {
  margin-top: 18px;
  color: #87968f;
  font-size: 11px;
  text-align: center;
}

.switch-line button {
  color: #2b7a67;
  font-size: 11px;
  font-weight: 600;
  cursor: pointer;
  background: transparent;
  border: 0;
}

.register-foot {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  margin-top: 24px;
  color: #a3afa9;
  font-size: 8px;
}
</style>
