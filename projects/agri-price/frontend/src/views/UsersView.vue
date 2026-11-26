<script setup>
import { onMounted, ref } from "vue";

import { fetchMe, fetchUsers, resetUserPassword, updateUser } from "../api";

const rows = ref([]);
const current = ref("");
const loading = ref(false);
const error = ref("");
const notice = ref("");

async function load() {
  loading.value = true;
  error.value = "";
  try {
    const [list, me] = await Promise.all([fetchUsers(), fetchMe()]);
    rows.value = list;
    current.value = me.username;
  } catch (err) {
    error.value = err?.message || "加载失败";
  } finally {
    loading.value = false;
  }
}

async function action(task, message) {
  error.value = "";
  notice.value = "";
  try {
    await task();
    notice.value = message;
    await load();
  } catch (err) {
    error.value = err?.message || "操作失败";
  }
}

function toggleActive(user) {
  action(
    () => updateUser(user.id, { is_active: user.is_active !== 1 }),
    `已${user.is_active === 1 ? "禁用" : "启用"} ${user.username}`
  );
}

function toggleRole(user) {
  const next = user.role === "admin" ? "viewer" : "admin";
  action(
    () => updateUser(user.id, { role: next }),
    `${user.username} 已设为${next === "admin" ? "管理员" : "普通用户"}`
  );
}

function resetPassword(user) {
  const password = window.prompt(`为 ${user.username} 设置新密码（至少 6 位）`);
  if (!password) return;
  if (password.length < 6) {
    error.value = "密码至少 6 位";
    return;
  }
  action(() => resetUserPassword(user.id, password), `${user.username} 的密码已重置`);
}

onMounted(load);
</script>

<template>
  <div class="view">
    <section class="card">
      <header class="card-head">
        <h2>用户列表</h2>
        <span>共 {{ rows.length }} 个账号</span>
      </header>

      <div class="users-toolbar">
        <span v-if="loading" class="hint">加载中…</span>
        <span v-else-if="error" class="hint error">{{ error }}</span>
        <span v-else-if="notice" class="hint ok">{{ notice }}</span>
        <button type="button" class="ghost-btn" @click="load">刷新</button>
      </div>

      <div class="table-wrap">
        <table class="table">
          <thead>
            <tr>
              <th>ID</th>
              <th>用户名</th>
              <th>角色</th>
              <th>状态</th>
              <th>注册时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="user in rows" :key="user.id">
              <td class="num">{{ user.id }}</td>
              <td>
                {{ user.username }}
                <span v-if="user.username === current" class="tag">当前账号</span>
              </td>
              <td>
                <span class="role-badge" :class="user.role">
                  {{ user.role === "admin" ? "管理员" : "普通用户" }}
                </span>
              </td>
              <td>
                <span class="state" :class="user.is_active ? 'on' : 'off'">
                  {{ user.is_active ? "启用" : "禁用" }}
                </span>
              </td>
              <td>{{ user.created_at }}</td>
              <td class="ops">
                <button type="button" class="ghost-btn" @click="toggleRole(user)">
                  {{ user.role === "admin" ? "设为普通用户" : "设为管理员" }}
                </button>
                <button type="button" class="ghost-btn" @click="toggleActive(user)">
                  {{ user.is_active ? "禁用" : "启用" }}
                </button>
                <button type="button" class="ghost-btn" @click="resetPassword(user)">
                  重置密码
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>
