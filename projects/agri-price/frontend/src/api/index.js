const BASE = "/api";
const TOKEN_KEY = "agri_token";
const CACHE_TTL = 60_000;
const cache = new Map();

export function clearCache() {
  cache.clear();
}

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || "";
}

export function setToken(token) {
  localStorage.setItem(TOKEN_KEY, token);
  clearCache();
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY);
  clearCache();
}

async function request(path, { params = {}, method = "GET", body } = {}) {
  const cacheKey = `${method}:${path}:${JSON.stringify(params)}`;
  if (method === "GET") {
    const hit = cache.get(cacheKey);
    if (hit && Date.now() - hit.at < CACHE_TTL) {
      return hit.value;
    }
  }

  const query = new URLSearchParams(
    Object.entries(params).filter(
      ([, value]) => value !== undefined && value !== null && value !== ""
    )
  ).toString();

  const headers = {};
  const token = getToken();
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }
  if (body !== undefined) {
    headers["Content-Type"] = "application/json";
  }

  const response = await fetch(`${BASE}${path}${query ? `?${query}` : ""}`, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  });

  if (response.status === 401) {
    clearToken();
    throw new Error("登录已过期，请重新登录");
  }

  const payload = await response.json().catch(() => null);
  if (!response.ok) {
    throw new Error(payload?.detail || `请求失败：${response.status}`);
  }
  if (payload.code !== 0) {
    throw new Error(payload.msg || "接口返回异常");
  }
  if (method === "GET") {
    cache.set(cacheKey, { at: Date.now(), value: payload.data });
  } else {
    clearCache();
  }
  return payload.data;
}

export const register = (username, password) =>
  request("/auth/register", { method: "POST", body: { username, password } });

export async function login(username, password) {
  const data = await request("/auth/login", {
    method: "POST",
    body: { username, password },
  });
  setToken(data.token);
  return data;
}

export const fetchMe = () => request("/auth/me");

export const fetchKpi = (params) => request("/kpi", { params });
export const fetchTrend = (params) => request("/trend", { params });
export const fetchRanking = (params) => request("/ranking", { params });
export const fetchIndex = (params) => request("/index", { params });

export const fetchUsers = () => request("/users");
export const updateUser = (id, payload) =>
  request(`/users/${id}`, { method: "PATCH", body: payload });
export const resetUserPassword = (id, password) =>
  request(`/users/${id}/password`, { method: "POST", body: { password } });
