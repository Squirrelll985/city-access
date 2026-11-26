<script setup>
import { computed, reactive, ref } from "vue";

import { login, register } from "../api";

const emit = defineEmits(["success"]);

const mode = ref("login");
const form = reactive({ username: "", password: "" });
const error = ref("");
const submitting = ref(false);

const isRegister = computed(() => mode.value === "register");
const title = computed(() => (isRegister.value ? "注册账号" : "登录"));
const submitLabel = computed(() => (isRegister.value ? "注册并登录" : "登录"));

function switchMode() {
  mode.value = isRegister.value ? "login" : "register";
  error.value = "";
}

async function submit() {
  if (submitting.value) return;
  error.value = "";

  if (form.username.trim().length < 3) {
    error.value = "用户名至少 3 位";
    return;
  }
  if (form.password.length < 6) {
    error.value = "密码至少 6 位";
    return;
  }

  submitting.value = true;
  try {
    const username = form.username.trim();
    if (isRegister.value) {
      await register(username, form.password);
    }
    const data = await login(username, form.password);
    emit("success", { username: data.username, role: data.role || "viewer" });
  } catch (err) {
    error.value = err?.message || "操作失败，请稍后重试";
  } finally {
    submitting.value = false;
  }
}
</script>

<template>
  <section class="auth-wrap">
    <form class="auth-card" @submit.prevent="submit">
      <h2>{{ title }}</h2>
      <p class="auth-tip">
        {{ isRegister ? "注册后自动登录，密码不少于 6 位" : "请使用已注册账号登录后查看数据" }}
      </p>

      <label>
        用户名
        <input v-model="form.username" autocomplete="username" placeholder="3~32 位" />
      </label>
      <label>
        密码
        <input
          v-model="form.password"
          type="password"
          :autocomplete="isRegister ? 'new-password' : 'current-password'"
          placeholder="不少于 6 位"
        />
      </label>

      <p v-if="error" class="auth-error">{{ error }}</p>

      <button type="submit" :disabled="submitting">
        {{ submitting ? "处理中…" : submitLabel }}
      </button>

      <button type="button" class="link" @click="switchMode">
        {{ isRegister ? "已有账号？去登录" : "没有账号？注册一个" }}
      </button>
    </form>
  </section>
</template>
