<script setup lang="ts">
import { ref } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { useAuthStore } from '@/stores/auth';

const router = useRouter();
const route = useRoute();
const auth = useAuthStore();

const username = ref('');
const password = ref('');
const err = ref('');
const loading = ref(false);

async function onLogin() {
  err.value = '';
  loading.value = true;
  try {
    await auth.login(username.value.trim(), password.value);
    const redirect = (route.query.redirect as string) || '/home';
    router.replace(redirect);
  } catch (e: unknown) {
    err.value = e instanceof Error ? e.message : '登录失败';
  } finally {
    loading.value = false;
  }
}

async function onRegister() {
  err.value = '';
  loading.value = true;
  try {
    await auth.register(username.value.trim(), password.value);
    router.replace('/home');
  } catch (e: unknown) {
    err.value = e instanceof Error ? e.message : '注册失败';
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <div class="login-wrap">
    <div class="card login-card">
      <h1>系统登录</h1>
      <p class="sub">基于 Three.js 的人体肌肉运动可视化模拟</p>
      <label class="label">用户名</label>
      <input v-model="username" class="input" autocomplete="username" />
      <label class="label" style="margin-top: 12px">密码</label>
      <input v-model="password" type="password" class="input" autocomplete="current-password" />
      <p v-if="err" class="err">{{ err }}</p>
      <div class="actions">
        <button class="btn btn-primary" type="button" :disabled="loading" @click="onLogin">登录</button>
        <button class="btn" type="button" :disabled="loading" @click="onRegister">注册并进入</button>
      </div>
      <p class="hint">演示账号：<code>admin</code> / <code>admin123</code>（需先执行数据库与 seed）</p>
    </div>
  </div>
</template>

<style scoped>
.login-wrap {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: radial-gradient(ellipse at top, rgba(56, 189, 248, 0.12), transparent 50%), var(--bg);
}
.login-card {
  width: 100%;
  max-width: 420px;
}
h1 {
  margin: 0 0 8px;
  font-size: 22px;
}
.sub {
  margin: 0 0 20px;
  color: var(--muted);
  font-size: 13px;
}
.actions {
  display: flex;
  gap: 12px;
  margin-top: 20px;
}
.err {
  color: var(--danger);
  font-size: 13px;
  margin-top: 10px;
}
.hint {
  margin-top: 16px;
  font-size: 12px;
  color: var(--muted);
}
code {
  color: var(--accent2);
}
</style>
