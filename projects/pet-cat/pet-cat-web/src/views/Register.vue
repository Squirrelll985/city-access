<template>
  <div class="auth-page">
    <div class="wrap">
      <div class="auth-card">
        <section class="brand-panel">
          <img class="bp-img" :src="bannerImage" alt="猫咪日常" />
          <div class="bp-mask"></div>
          <div class="bp-content">
            <div class="bp-brand">
              <span class="paw">🐾</span>
              <span>喵趣 MIAOQU</span>
            </div>
            <h2 class="bp-title display">先认识一下，<br />再把它接回家。</h2>
            <p class="bp-desc">
              注册只需要一分钟。之后可以提交领养申请、预约洗护，也能在社区里认识其他铲屎官。
            </p>
            <ul class="bp-list">
              <li><span>01</span> 领养申请在线提交，进度可查</li>
              <li><span>02</span> 洗护寄养按时间段预约</li>
              <li><span>03</span> 商城下单满 99 元包邮</li>
            </ul>
            <div class="bp-foot">
              <span class="dot"></span>
              我们不会把手机号用于任何推广
            </div>
          </div>
        </section>

        <section class="form-panel">
          <div class="form-head">
            <p class="kicker">CREATE ACCOUNT</p>
            <h1 class="display">注册账号</h1>
            <p class="sub">账号用来登录，昵称会显示在社区和预约记录里。</p>
          </div>

          <div class="form-cols">
            <label class="field">
              <span>账号</span>
              <input
                v-model="form.username"
                class="input"
                placeholder="至少 3 位，建议用拼音"
                autocomplete="username"
              />
            </label>
            <label class="field">
              <span>昵称</span>
              <input v-model="form.nickname" class="input" maxlength="20" placeholder="例如 陈小鱼" />
            </label>
            <label class="field">
              <span>密码</span>
              <input
                v-model="form.password"
                class="input"
                type="password"
                placeholder="至少 6 位"
                autocomplete="new-password"
              />
            </label>
            <label class="field">
              <span>确认密码</span>
              <input
                v-model="form.confirmPassword"
                class="input"
                type="password"
                placeholder="再输入一次"
                autocomplete="new-password"
                @keyup.enter="submit"
              />
            </label>
            <label class="field field-2">
              <span>手机号</span>
              <input
                v-model="form.phone"
                class="input"
                maxlength="11"
                placeholder="11 位手机号，用于预约确认和回访"
              />
            </label>
          </div>

          <p class="agree">注册即表示同意平台的服务条款，领养需要年满 18 岁并接受回访。</p>

          <button class="btn submit" :disabled="loading" @click="submit">
            {{ loading ? '注册中…' : '注册并登录' }}
          </button>

          <p class="switch">
            已经有账号了？
            <router-link :to="{ path: '/login', query: route.query }">直接登录 →</router-link>
          </p>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register } from '../api'
import { useUserStore } from '../store/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const form = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  nickname: '',
  phone: ''
})
const loading = ref(false)
const bannerImage = '/upload/banner/4.jpg'

async function submit() {
  const username = form.username.trim()
  const nickname = form.nickname.trim()
  const phone = form.phone.trim()

  if (username.length < 3) {
    ElMessage.warning('账号至少 3 位')
    return
  }
  if (form.password.length < 6) {
    ElMessage.warning('密码至少 6 位')
    return
  }
  if (form.password !== form.confirmPassword) {
    ElMessage.warning('两次输入的密码不一致')
    return
  }
  if (!nickname) {
    ElMessage.warning('请填写昵称')
    return
  }
  if (!/^1\d{10}$/.test(phone)) {
    ElMessage.warning('请填写正确的 11 位手机号')
    return
  }

  loading.value = true
  try {
    const res = await register({
      username,
      password: form.password,
      nickname,
      phone
    })
    store.setLogin(res.data)
    ElMessage.success('注册成功，欢迎加入喵趣')
    const redirect = String(route.query.redirect || '')
    router.push(redirect && redirect.startsWith('/') ? redirect : '/')
  } catch (e) {
    /* 注册失败的原因由请求拦截器提示 */
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page {
  padding: 48px 0 80px;
  background: linear-gradient(180deg, #fbf7f1 0%, var(--cream) 60%);
  min-height: 70vh;
}

.auth-card {
  display: grid;
  grid-template-columns: 1.02fr 0.98fr;
  border-radius: 26px;
  overflow: hidden;
  background: #fff;
  box-shadow: var(--shadow-lg);
  border: 1px solid var(--line);
  min-height: 600px;
}

.brand-panel {
  position: relative;
  overflow: hidden;
  background: var(--ink);
  color: #fff;
}

.bp-img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  opacity: 0.62;
  transform: scale(1.02);
}

.bp-mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(28, 23, 19, 0.5) 0%, rgba(28, 23, 19, 0.82) 62%, rgba(28, 23, 19, 0.94) 100%);
}

.bp-content {
  position: relative;
  z-index: 1;
  height: 100%;
  display: flex;
  flex-direction: column;
  padding: 44px 46px 36px;
}

.bp-brand {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  letter-spacing: 2.6px;
  color: rgba(255, 255, 255, 0.78);
}

.bp-brand .paw {
  font-size: 15px;
}

.bp-title {
  color: #fff;
  font-size: 37px;
  line-height: 1.45;
  letter-spacing: 2px;
  margin-top: auto;
  padding-top: 60px;
}

.bp-desc {
  font-size: 13px;
  line-height: 1.95;
  color: rgba(255, 255, 255, 0.66);
  max-width: 340px;
  margin-top: 14px;
}

.bp-list {
  margin-top: 26px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.bp-list li {
  font-size: 12.5px;
  color: rgba(255, 255, 255, 0.72);
  display: flex;
  align-items: center;
  gap: 10px;
}

.bp-list li span {
  font-family: "Times New Roman", Georgia, serif;
  font-size: 11px;
  color: #ffb98f;
  letter-spacing: 1px;
}

.bp-foot {
  margin-top: 30px;
  padding-top: 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.14);
  font-size: 11px;
  color: rgba(255, 255, 255, 0.42);
  display: flex;
  align-items: center;
  gap: 8px;
}

.bp-foot .dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--orange);
}

.form-panel {
  padding: 46px 52px 40px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.form-head {
  margin-bottom: 22px;
}

.kicker {
  font-size: 11px;
  letter-spacing: 3.2px;
  color: var(--orange);
}

.form-head h1 {
  font-size: 32px;
  letter-spacing: 2px;
  margin-top: 8px;
}

.sub {
  font-size: 13px;
  color: var(--ink-3);
  margin-top: 8px;
}

.form-cols {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 16px;
}

.form-cols .field {
  margin-bottom: 14px;
}

.field-2 {
  grid-column: span 2;
}

.agree {
  font-size: 11.5px;
  color: var(--ink-4);
  line-height: 1.8;
  margin-top: 2px;
}

.submit {
  width: 100%;
  margin-top: 16px;
}

.switch {
  font-size: 12.5px;
  color: var(--ink-3);
  text-align: center;
  margin-top: 20px;
}

.switch a {
  color: var(--orange);
}

@media (max-width: 980px) {
  .auth-card {
    grid-template-columns: 1fr;
  }

  .brand-panel {
    min-height: 220px;
  }

  .bp-content {
    padding: 26px 28px;
  }

  .bp-title {
    padding-top: 16px;
    font-size: 26px;
  }

  .bp-list,
  .bp-foot,
  .bp-desc {
    display: none;
  }

  .form-panel {
    padding: 30px 24px 30px;
  }

  .form-cols {
    grid-template-columns: 1fr;
  }

  .field-2 {
    grid-column: span 1;
  }
}
</style>
