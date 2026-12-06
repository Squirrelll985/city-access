import { defineStore } from 'pinia';
import { normalizeUserForDisplay } from '../utils/userDisplay';

const TOKEN_KEY = 'cd_token';
const USER_KEY = 'cd_user';
const cachedUser = JSON.parse(localStorage.getItem(USER_KEY) || 'null');

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    user: normalizeUserForDisplay(cachedUser),
  }),
  getters: {
    isLoggedIn: (s) => !!s.token,
    role: (s) => s.user?.role || '',
  },
  actions: {
    setSession(token, user) {
      const normalizedUser = normalizeUserForDisplay(user);
      this.token = token;
      this.user = normalizedUser;
      localStorage.setItem(TOKEN_KEY, token);
      localStorage.setItem(USER_KEY, JSON.stringify(normalizedUser));
    },
    logout() {
      this.token = '';
      this.user = null;
      localStorage.removeItem(TOKEN_KEY);
      localStorage.removeItem(USER_KEY);
    },
  },
});
