import { defineStore } from 'pinia';
import { ref, computed } from 'vue';
import api from '@/api/http';

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(localStorage.getItem('token'));
  const username = ref<string | null>(localStorage.getItem('username'));
  const role = ref<string | null>(localStorage.getItem('role'));

  const isAdmin = computed(() => role.value === 'admin');

  function setSession(t: string, user: { username: string; role: string }) {
    token.value = t;
    username.value = user.username;
    role.value = user.role;
    localStorage.setItem('token', t);
    localStorage.setItem('username', user.username);
    localStorage.setItem('role', user.role);
  }

  function clear() {
    token.value = null;
    username.value = null;
    role.value = null;
    localStorage.removeItem('token');
    localStorage.removeItem('username');
    localStorage.removeItem('role');
  }

  async function login(u: string, p: string) {
    const { data } = await api.post('/auth/login', { username: u, password: p });
    if (data.code !== 0) throw new Error(data.message || '登录失败');
    setSession(data.data.token, data.data.user);
  }

  async function register(u: string, p: string) {
    const { data } = await api.post('/auth/register', { username: u, password: p });
    if (data.code !== 0) throw new Error(data.message || '注册失败');
    setSession(data.data.token, data.data.user);
  }

  async function fetchMe() {
    if (!token.value) return;
    const { data } = await api.get('/auth/me');
    if (data.code === 0) {
      username.value = data.data.username;
      role.value = data.data.role;
      localStorage.setItem('username', data.data.username);
      localStorage.setItem('role', data.data.role);
    }
  }

  function logout() {
    clear();
  }

  return { token, username, role, isAdmin, login, register, fetchMe, logout, setSession, clear };
});
