<template>
  <div class="login-page">
    <div class="bg-layer" aria-hidden="true">
      <div class="bg-image" :style="{ backgroundImage: `url(${loginBg})` }"></div>
      <div class="bg-overlay"></div>
      <div class="bg-soft-light"></div>
      <div class="bg-floating-blur blur-one"></div>
      <div class="bg-floating-blur blur-two"></div>
      <div class="bg-floating-blur blur-three"></div>
      <div class="bg-right-fog"></div>
      <div class="bg-vignette"></div>
    </div>

    <div class="login-content">
      <section class="brand-area" aria-label="系统介绍">
        <div class="badge">校园公益 · 资源循环</div>
        <h1>衣物捐赠管理平台</h1>
        <p class="lead">透明流转 · 精准匹配 · 去向可溯。让每一件爱心衣物都有清晰旅程。</p>
        <ul class="bullets">
          <li>用户在线登记捐赠与上传实景照片</li>
          <li>管理员审核、匹配需求并维护流转节点</li>
          <li>受赠机构确认签收，全程信息公开</li>
        </ul>
      </section>

      <div class="login-card">
        <div class="card-head">
          <h2>欢迎登录</h2>
          <p class="hint">请选择入口，系统将校验您的账号身份</p>
        </div>

        <el-segmented v-model="portal" block :options="segmentOptions" class="seg" />

        <el-form :model="form" class="form" @submit.prevent="submit">
          <template v-if="portal === 'user'">
            <div class="portal-desc">适用于平台注册用户（角色：用户）。</div>
            <el-form-item label="账号">
              <el-input v-model="form.username" placeholder="学号 / 工号 / 注册用户名" clearable />
            </el-form-item>
            <el-form-item label="密码">
              <el-input
                v-model="form.password"
                type="password"
                show-password
                placeholder="请输入密码"
                autocomplete="current-password"
              />
            </el-form-item>
          </template>
          <template v-else-if="portal === 'admin'">
            <div class="portal-desc warn">仅限校内管理员使用，请勿泄露账号。</div>
            <el-form-item label="管理员账号">
              <el-input v-model="form.username" placeholder="管理员用户名" clearable />
            </el-form-item>
            <el-form-item label="密码">
              <el-input
                v-model="form.password"
                type="password"
                show-password
                autocomplete="current-password"
              />
            </el-form-item>
          </template>
          <template v-else>
            <div class="portal-desc">合作慈善组织、村镇接收点等（角色：受赠机构）。</div>
            <el-form-item label="机构账号">
              <el-input v-model="form.username" placeholder="注册时用户名" clearable />
            </el-form-item>
            <el-form-item label="密码">
              <el-input
                v-model="form.password"
                type="password"
                show-password
                autocomplete="current-password"
              />
            </el-form-item>
          </template>

          <el-form-item>
            <el-button type="primary" native-type="submit" :loading="loading" class="btn-go" round>
              登 录
            </el-button>
          </el-form-item>
        </el-form>

        <div v-if="portal === 'user'" class="foot-links">
          <router-link to="/register">没有账号？用户注册</router-link>
        </div>
        <div v-else-if="portal === 'recipient'" class="foot-links">
          <router-link to="/register">机构首次使用请先注册</router-link>
        </div>

        <el-divider content-position="center">演示账号</el-divider>
        <div class="demo">
          <template v-if="portal === 'user'">
            <span>用户 demo_student / 123456</span>
          </template>
          <template v-else-if="portal === 'admin'">
            <span>管理员 admin / admin123</span>
          </template>
          <template v-else>
            <div class="demo-stack">
              <span>campus_aid / 123456（校地合作公益服务站）</span>
              <span>demo_org / 123456（石狮市闽爱公益服务中心）</span>
            </div>
          </template>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import http from '../api/http';
import { useAuthStore } from '../stores/auth';
import loginBg from '../assets/images/login-bg.png';

const router = useRouter();
const auth = useAuthStore();
const loading = ref(false);
const portal = ref('user');

const segmentOptions = [
  { label: '用户登录', value: 'user' },
  { label: '管理员登录', value: 'admin' },
  { label: '受赠机构', value: 'recipient' },
];

const form = reactive({ username: '', password: '' });

function redirectByRole(role) {
  if (role === 'ADMIN') router.push('/admin/dashboard');
  else if (role === 'RECIPIENT') router.push('/recipient/mine');
  else router.push('/app');
}

async function submit() {
  loading.value = true;
  try {
    const { data } = await http.post('/api/auth/login', {
      username: form.username,
      password: form.password,
    });
    const role = data.user.role;
    if (portal.value === 'admin') {
      if (role !== 'ADMIN') {
        throw new Error('该账号不是管理员，请切换「用户登录」或「受赠机构」入口');
      }
    } else if (portal.value === 'user') {
      if (role === 'ADMIN') {
        throw new Error('管理员请使用「管理员登录」入口');
      }
      if (role === 'RECIPIENT') {
        throw new Error('受赠机构账号请使用「受赠机构」入口登录');
      }
    } else if (portal.value === 'recipient') {
      if (role !== 'RECIPIENT') {
        throw new Error('该账号不是受赠机构，请选择正确入口');
      }
    }
    auth.setSession(data.token, data.user);
    redirectByRole(role);
  } catch (e) {
    ElMessage.error(e.message || '登录失败');
  } finally {
    loading.value = false;
  }
}
</script>

<style scoped>
.login-page {
  position: relative;
  width: 100vw;
  max-width: 100%;
  min-height: 100vh;
  overflow: hidden;
  color: #3f4a3a;
  background: #eef1e8;
}

.bg-layer,
.bg-image,
.bg-overlay,
.bg-soft-light,
.bg-right-fog,
.bg-vignette {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

.bg-layer {
  z-index: 0;
}

.bg-image {
  z-index: 1;
  background-size: cover;
  background-position: center center;
  background-repeat: no-repeat;
  transform: scale(1.025);
  filter: saturate(0.92) contrast(0.97) brightness(1.03);
}

.bg-overlay {
  z-index: 2;
  background: linear-gradient(
    135deg,
    rgba(255, 248, 240, 0.2) 0%,
    rgba(255, 252, 246, 0.08) 52%,
    rgba(250, 245, 235, 0.02) 100%
  );
}

.bg-soft-light {
  z-index: 3;
  background:
    radial-gradient(ellipse 62% 52% at 18% 18%, rgba(255, 237, 202, 0.24), transparent 68%),
    radial-gradient(ellipse 50% 46% at 76% 30%, rgba(235, 248, 233, 0.18), transparent 70%);
  animation: soft-breathe 9s ease-in-out infinite;
}

.bg-floating-blur {
  position: absolute;
  z-index: 3;
  border-radius: 50%;
  filter: blur(70px);
  will-change: transform, opacity;
}

.blur-one {
  top: -14vw;
  left: -11vw;
  width: 42vw;
  height: 42vw;
  background: radial-gradient(circle, rgba(255, 222, 151, 0.52), transparent 68%);
  opacity: 0.32;
  animation: drift-a 15s ease-in-out infinite;
}

.blur-two {
  top: -9vw;
  right: 6vw;
  width: 34vw;
  height: 34vw;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.82), transparent 68%);
  opacity: 0.5;
  animation: drift-b 18s ease-in-out infinite;
}

.blur-three {
  bottom: -18vw;
  left: 24vw;
  width: 38vw;
  height: 38vw;
  background: radial-gradient(circle, rgba(183, 219, 171, 0.4), transparent 68%);
  opacity: 0.4;
  animation: drift-c 16s ease-in-out infinite;
}

.bg-right-fog {
  z-index: 4;
  background: radial-gradient(
    ellipse 66% 82% at 78% 50%,
    rgba(255, 255, 255, 0.72) 0%,
    rgba(255, 255, 255, 0.42) 36%,
    rgba(255, 255, 255, 0) 70%
  );
}

.bg-vignette {
  z-index: 5;
  background: radial-gradient(ellipse at center, transparent 48%, rgba(70, 55, 38, 0.1) 100%);
  box-shadow:
    inset 0 0 140px rgba(43, 33, 24, 0.1),
    inset 0 -80px 120px rgba(255, 251, 244, 0.25);
}

.login-content {
  position: relative;
  z-index: 10;
  width: 100%;
  min-height: 100vh;
  box-sizing: border-box;
  display: grid;
  grid-template-columns: minmax(320px, 1.05fr) minmax(380px, 0.95fr);
  align-items: center;
  gap: 64px;
  padding: 56px clamp(24px, 6vw, 96px);
}

.brand-area {
  max-width: 520px;
}

.badge {
  display: inline-block;
  margin-bottom: 20px;
  padding: 7px 13px;
  font-size: 12px;
  color: #57714f;
  border: 1px solid rgba(105, 135, 93, 0.22);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.36);
}

h1 {
  margin: 0 0 18px;
  font-size: clamp(34px, 4.2vw, 58px);
  line-height: 1.15;
  font-weight: 800;
  letter-spacing: 0;
  color: #35483a;
  text-shadow: 0 2px 18px rgba(255, 255, 255, 0.42);
}

.lead {
  max-width: 460px;
  margin: 0 0 24px;
  font-size: 15px;
  line-height: 1.8;
  color: rgba(52, 70, 56, 0.74);
}

.bullets {
  margin: 0;
  padding-left: 20px;
  font-size: 14px;
  line-height: 2;
  color: rgba(52, 70, 56, 0.72);
}

.bullets li::marker {
  color: #76b56d;
}

.login-card {
  width: min(100%, 460px);
  justify-self: end;
  box-sizing: border-box;
  padding: 34px 30px 28px;
  border: 1px solid rgba(255, 255, 255, 0.48);
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.82);
  backdrop-filter: blur(14px) saturate(130%);
  -webkit-backdrop-filter: blur(14px) saturate(130%);
  box-shadow:
    0 22px 60px rgba(60, 45, 32, 0.14),
    0 8px 22px rgba(60, 45, 32, 0.08);
  animation: card-enter 0.8s var(--ease-out-expo) both;
  transition: transform 0.45s var(--ease-out-expo), box-shadow 0.45s ease, border-color 0.3s ease;
}

.login-card:hover {
  transform: translateY(-5px);
  border-color: rgba(255, 255, 255, 0.62);
  box-shadow:
    0 30px 72px rgba(60, 45, 32, 0.18),
    0 10px 26px rgba(60, 45, 32, 0.1);
}

.card-head h2 {
  margin: 0 0 8px;
  font-size: 24px;
  color: #34453a;
}

.hint {
  margin: 0 0 20px;
  font-size: 13px;
  color: #7b8377;
}

.seg {
  margin-bottom: 22px;
}

.seg :deep(.el-segmented) {
  width: 100%;
  --el-border-radius-base: 10px;
  --el-segmented-bg-color: rgba(244, 242, 234, 0.72);
  --el-segmented-item-selected-bg-color: #ffffff;
  --el-segmented-item-selected-text-color: #4d7c48;
  --el-segmented-item-hover-bg-color: rgba(255, 255, 255, 0.7);
}

.portal-desc {
  margin: -4px 0 12px;
  font-size: 12px;
  line-height: 1.5;
  color: #7b8377;
}

.portal-desc.warn {
  padding: 8px 10px;
  color: #8a6d3b;
  border: 1px solid #eadfbd;
  border-radius: 8px;
  background: #fbf4e5;
}

.form :deep(.el-form-item__label) {
  font-weight: 600;
  color: #5f6b5a;
}

.form :deep(.el-input__wrapper) {
  background: rgba(255, 255, 255, 0.72);
  box-shadow: 0 0 0 1px rgba(120, 130, 110, 0.18) inset;
}

.form :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px rgba(118, 181, 109, 0.32) inset;
}

.form :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow:
    0 0 0 1px #76b56d inset,
    0 0 0 4px rgba(118, 181, 109, 0.14) !important;
}

.btn-go {
  width: 100%;
  height: 46px;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.04em;
  border: 0 !important;
  background: linear-gradient(135deg, #7bb96f, #5f9b57) !important;
  box-shadow: 0 12px 26px -12px rgba(95, 155, 87, 0.72) !important;
  transition: transform 0.22s var(--ease-out-expo), box-shadow 0.25s ease, filter 0.2s ease !important;
}

.btn-go:hover:not(:disabled) {
  transform: translateY(-2px);
  filter: brightness(1.03);
  box-shadow: 0 18px 34px -12px rgba(95, 155, 87, 0.78) !important;
}

.btn-go:active:not(:disabled) {
  transform: translateY(0);
}

.foot-links {
  margin-top: -8px;
  margin-bottom: 8px;
  text-align: center;
}

.foot-links a {
  font-size: 13px;
  color: #5f9b57;
  text-decoration: none;
}

.foot-links a:hover {
  text-decoration: underline;
}

.demo {
  text-align: center;
  font-size: 12px;
  color: #9aa092;
}

.demo-stack {
  display: flex;
  flex-direction: column;
  gap: 8px;
  line-height: 1.5;
  text-align: left;
}

@keyframes card-enter {
  from {
    opacity: 0;
    transform: translateY(22px) scale(0.98);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

@keyframes soft-breathe {
  0%,
  100% {
    opacity: 0.72;
  }
  50% {
    opacity: 1;
  }
}

@keyframes drift-a {
  0%,
  100% {
    transform: translate3d(0, 0, 0) scale(1);
  }
  50% {
    transform: translate3d(2vw, 1.5vw, 0) scale(1.06);
  }
}

@keyframes drift-b {
  0%,
  100% {
    transform: translate3d(0, 0, 0) scale(1);
  }
  50% {
    transform: translate3d(-1.5vw, -2vw, 0) scale(1.08);
  }
}

@keyframes drift-c {
  0%,
  100% {
    transform: translate3d(0, 0, 0) scale(1);
  }
  50% {
    transform: translate3d(1vw, -1vw, 0) scale(1.05);
  }
}

@media (max-width: 1080px) {
  .login-content {
    grid-template-columns: minmax(280px, 1fr) minmax(360px, 1fr);
    gap: 32px;
    padding: 40px 28px;
  }
}

@media (max-width: 860px) {
  .login-content {
    grid-template-columns: 1fr;
    align-content: center;
    padding: 28px 20px;
  }

  .brand-area {
    max-width: 640px;
    margin: 0 auto;
    text-align: center;
  }

  .lead,
  .bullets {
    margin-left: auto;
    margin-right: auto;
  }

  .bullets {
    display: none;
  }

  .login-card {
    width: min(100%, 440px);
    justify-self: center;
  }

  .bg-right-fog {
    background: radial-gradient(
      ellipse 82% 72% at 50% 58%,
      rgba(255, 255, 255, 0.72) 0%,
      rgba(255, 255, 255, 0.28) 50%,
      rgba(255, 255, 255, 0) 78%
    );
  }
}

@media (max-width: 560px) {
  .login-page,
  .login-content {
    min-height: 100svh;
  }

  .login-content {
    padding: 18px 14px;
  }

  .brand-area {
    max-width: 100%;
  }

  h1 {
    font-size: 30px;
  }

  .lead {
    font-size: 14px;
  }

  .badge {
    margin-bottom: 12px;
  }

  .login-card {
    width: 100%;
    padding: 26px 20px 22px;
    border-radius: 20px;
  }
}
</style>
