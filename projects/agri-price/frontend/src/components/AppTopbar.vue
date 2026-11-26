<script setup>
defineProps({
  title: { type: String, required: true },
  subtitle: { type: String, default: "" },
  username: { type: String, default: "" },
  role: { type: String, default: "viewer" },
});

const emit = defineEmits(["logout"]);
</script>

<template>
  <header class="topbar">
    <div class="topbar-title">
      <h1>{{ title }}</h1>
      <p v-if="subtitle">{{ subtitle }}</p>
    </div>
    <div class="topbar-user">
      <span class="avatar">{{ username.slice(0, 1).toUpperCase() }}</span>
      <span class="username">{{ username }}</span>
      <span class="role-badge" :class="role">{{ role === "admin" ? "管理员" : "普通用户" }}</span>
      <button type="button" @click="emit('logout')">退出登录</button>
    </div>
  </header>
</template>
