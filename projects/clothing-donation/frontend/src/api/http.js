import axios from 'axios';
import { useAuthStore } from '../stores/auth';

const http = axios.create({
  baseURL: import.meta.env.DEV ? '' : 'http://localhost:8080',
});

http.interceptors.request.use((config) => {
  const auth = useAuthStore();
  if (auth.token) {
    config.headers.Authorization = `Bearer ${auth.token}`;
  }
  return config;
});

http.interceptors.response.use(
  (res) => {
    const body = res.data;
    if (body && typeof body === 'object' && body.ok === false) {
      return Promise.reject(new Error(body.message || '请求失败'));
    }
    if (body && typeof body === 'object' && 'data' in body) {
      res.data = body.data;
    }
    return res;
  },
  (err) => {
    const msg = err.response?.data?.message || err.message || '网络错误';
    return Promise.reject(new Error(msg));
  }
);

export default http;
