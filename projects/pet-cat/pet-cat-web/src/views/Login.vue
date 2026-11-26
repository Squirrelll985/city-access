<template>
  <div class="auth-page">
    <div class="wrap">
      <div class="auth-card">
        <section class="brand-panel">
          <img class="bp-img" :src="bannerImage" alt="猫咪" />
          <div class="bp-mask"></div>
          <div class="bp-content">
            <div class="bp-brand">
              <span class="paw">🐾</span>
              <span>喵趣 MIAOQU</span>
            </div>
            <h2 class="bp-title display">回来了，<br />它还在等你。</h2>
            <p class="bp-desc">
              登录后可以继续跟进领养申请、查看预约时间，也能在社区里记录它的日常。
            </p>
            <ul class="bp-list">
              <li><span>01</span> 领养进度和回访记录随时可查</li>
              <li><span>02</span> 洗护与寄养预约统一管理</li>
              <li><span>03</span> 商城订单和物流状态一处查看</li>
            </ul>
            <div class="bp-foot">
              <span class="dot"></span>
              天津电子信息职业技术学院 · 人工智能学院
            </div>
          </div>
        </section>

        <section class="form-panel">
          <div class="form-head">
            <p class="kicker">WELCOME BACK</p>
            <h1 class="display">登录账号</h1>
            <p class="sub">用注册时的账号和密码登录，忘记密码可以联系客服重置。</p>
          </div>

          <label class="field">
            <span>账号</span>
            <input
              v-model="form.username"
              class="input"
              placeholder="请输入登录账号"
              autocomplete="username"
              @keyup.enter="submit"
            />
          </label>
          <label class="field">
            <span>密码</span>
            <input
              v-model="form.password"
              class="input"
              type="password"
              placeholder="请输入密码"
              autocomplete="current-password"
              @keyup.enter="submit"
            />
          </label>

          <button class="btn submit" :disabled="loading" @click="submit">
            {{ loading ? '登录中…' : '登录' }}
          </button>

          <div class="demo">
            <div class="demo-text">
              <p class="demo-title">演示账号</p>
              <p class="demo-account">xiaoyu / 本地设置的密码</p>
            </div>
            <button class="demo-fill" @click="fillDemo">一键填入</button>
          </div>

          <p class="switch">
            还没有账号？
            <router-link to="/register">去注册一个 →</router-link>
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
import { login } from '../api'
import { useUserStore } from '../store/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const form = reactive({ username: '', password: '' })
const loading = ref(false)
const bannerImage = '/upload/banner/2.jpg'

function fillDemo() {
  form.username = 'xiaoyu'
  form.password = ''
}

async function submit() {
  if (!form.username.trim()) {
    ElMessage.warning('请输入账号')
    return
  }
  if (!form.password) {
    ElMessage.warning('请输入密码')
    return
  }
  loading.value = true
  try {
    const res = await login({ username: form.username.trim(), password: form.password })
    store.setLogin(res.data)
    ElMessage.success('登录成功，欢迎回来')
    const redirect = String(route.query.redirect || '')
    router.push(redirect && redirect.startsWith('/') ? redirect : '/')
  } catch (e) {
    /* 账号或密码错误由请求拦截器提示 */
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
  min-height: 560px;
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
  font-size: 38px;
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
  padding: 52px 56px 44px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.form-head {
  margin-bottom: 28px;
}

.kicker {
  font-size: 11px;
  letter-spacing: 3.2px;
  color: var(--orange);
}

.form-head h1 {
  font-size: 34px;
  letter-spacing: 2px;
  margin-top: 8px;
}

.sub {
  font-size: 13px;
  color: var(--ink-3);
  margin-top: 8px;
}

.submit {
  width: 100%;
  margin-top: 6px;
}

.demo {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 22px;
  padding: 12px 16px;
  border-radius: 12px;
  background: var(--cream);
  border: 1px dashed var(--line);
}

.demo-title {
  font-size: 11px;
  color: var(--ink-3);
  letter-spacing: 0.5px;
}

.demo-account {
  font-family: "Times New Roman", Georgia, serif;
  font-size: 14px;
  color: var(--ink);
  letter-spacing: 0.8px;
  margin-top: 2px;
}

.demo-fill {
  border: 0;
  background: transparent;
  font-size: 12px;
  color: var(--orange);
  padding: 4px 0;
}

.demo-fill:hover {
  color: var(--orange-d);
}

.switch {
  font-size: 12.5px;
  color: var(--ink-3);
  text-align: center;
  margin-top: 24px;
}

.switch a {
  color: var(--orange);
}

@media (max-width: 980px) {
  .auth-card {
    grid-template-columns: 1fr;
  }

  .brand-panel {
    min-height: 240px;
  }

  .bp-content {
    padding: 28px 30px;
  }

  .bp-title {
    padding-top: 20px;
    font-size: 28px;
  }

  .bp-list,
  .bp-foot {
    display: none;
  }

  .form-panel {
    padding: 34px 28px 32px;
  }
}
</style>
