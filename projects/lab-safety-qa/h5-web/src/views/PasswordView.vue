<template>
  <div class="page-plain password-page">
    <header class="sub-head">
      <button class="back" @click="$router.back()"><van-icon name="arrow-left" /></button>
      <div>
        <span>ACCOUNT SECURITY</span>
        <h1>修改密码</h1>
      </div>
    </header>

    <div class="password-card">
      <div class="lock-orb"><van-icon name="lock" /></div>
      <h2>设置新的登录密码</h2>
      <p>修改成功后需要重新登录。新密码须为 6~32 位，并同时包含字母和数字。</p>

      <van-form @submit="submit">
        <van-cell-group inset>
          <van-field v-model="form.oldPassword" type="password" label="原密码" placeholder="请输入当前密码"
            :rules="[{ required: true, message: '请输入原密码' }]" />
          <van-field v-model="form.newPassword" type="password" label="新密码" placeholder="6~32位，含字母和数字"
            :rules="[{ required: true, message: '请输入新密码' }, { pattern: /^(?=.*[A-Za-z])(?=.*\d).{6,32}$/, message: '密码须为6~32位并同时包含字母和数字' }]" />
          <van-field v-model="form.confirmPassword" type="password" label="确认密码" placeholder="请再次输入新密码"
            :rules="[{ required: true, message: '请再次输入新密码' }, { validator: samePassword, message: '两次输入的新密码不一致' }]" />
        </van-cell-group>

        <div class="submit-wrap">
          <van-button block round type="primary" native-type="submit" :loading="loading">确认修改</van-button>
        </div>
      </van-form>

      <div class="security-tip">
        <van-icon name="shield-o" />
        <span>请勿使用生日、手机号或与用户名相同的弱密码。</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showFailToast, showSuccessToast } from 'vant'
import { authApi } from '../api'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const loading = ref(false)
const form = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

function samePassword(value) {
  return value === form.newPassword
}

async function submit() {
  loading.value = true
  try {
    await authApi.changePassword({
      oldPassword: form.oldPassword,
      newPassword: form.newPassword
    })
    showSuccessToast('密码已修改，请重新登录')
    await auth.logout()
    router.replace('/login')
  } catch (error) {
    showFailToast(error.message || '修改失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.password-page {
  min-height: 100vh;
  background: #f4f7f4;
}

.sub-head {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 20px 16px;
  color: #eafff7;
  background:
    radial-gradient(circle at 87% 12%, rgba(135, 212, 183, 0.22), transparent 32%),
    linear-gradient(145deg, #123f3c, #0a2d2b);
}

.back {
  display: grid;
  flex: 0 0 35px;
  width: 35px;
  height: 35px;
  color: #d5f2e7;
  font-size: 16px;
  cursor: pointer;
  background: rgba(255, 255, 255, 0.07);
  border: 1px solid rgba(193, 238, 222, 0.15);
  border-radius: 10px;
  place-items: center;
}

.sub-head span {
  color: #7fc5ac;
  font-family: "Times New Roman", serif;
  font-size: 7px;
  letter-spacing: 1.5px;
}

.sub-head h1 {
  margin: 5px 0 0;
  font-size: 20px;
  font-weight: 600;
}

.password-card {
  margin: 20px 16px;
  padding: 24px 0 20px;
  background: #fff;
  border: 1px solid #e4ece8;
  border-radius: 14px;
}

.lock-orb {
  display: grid;
  width: 52px;
  height: 52px;
  margin: 0 auto 13px;
  color: #387d69;
  font-size: 23px;
  background: #eaf5ef;
  border-radius: 15px;
  place-items: center;
}

.password-card > h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 650;
  text-align: center;
}

.password-card > p {
  max-width: 290px;
  margin: 8px auto 22px;
  color: #8b9a92;
  font-size: 9px;
  line-height: 1.8;
  text-align: center;
}

:deep(.van-cell-group--inset) {
  margin: 0 16px;
  overflow: hidden;
  border: 1px solid #e7eee9;
  border-radius: 10px;
}

:deep(.van-field__label) {
  width: 65px;
  color: #5a6f65;
  font-size: 11px;
}

.submit-wrap {
  padding: 22px 18px 0;
}

:deep(.van-button--primary) {
  height: 43px;
  background: #1f6f5f;
  border: 0;
}

.security-tip {
  display: flex;
  gap: 6px;
  align-items: flex-start;
  margin: 18px 24px 0;
  padding-top: 14px;
  color: #9ba8a1;
  font-size: 8px;
  line-height: 1.6;
  border-top: 1px solid #f0f4f2;
}

.security-tip .van-icon {
  margin-top: 1px;
  color: #769587;
}
</style>
