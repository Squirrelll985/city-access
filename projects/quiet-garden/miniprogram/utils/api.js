const config = require('./config');

const TOKEN_KEY = 'jingyuan_token';
const USER_KEY = 'jingyuan_user';

function getToken() {
  return wx.getStorageSync(TOKEN_KEY) || '';
}

function getUser() {
  return wx.getStorageSync(USER_KEY) || null;
}

function setSession(token, user) {
  wx.setStorageSync(TOKEN_KEY, token);
  if (user) wx.setStorageSync(USER_KEY, user);
  const app = getApp();
  if (app) {
    app.globalData.token = token;
    app.globalData.user = user || null;
  }
}

function updateUser(user) {
  wx.setStorageSync(USER_KEY, user);
  const app = getApp();
  if (app) app.globalData.user = user;
}

function clearSession() {
  wx.removeStorageSync(TOKEN_KEY);
  wx.removeStorageSync(USER_KEY);
  const app = getApp();
  if (app) {
    app.globalData.token = '';
    app.globalData.user = null;
  }
}

function redirectToLogin() {
  clearSession();
  const pages = getCurrentPages();
  const current = pages.length ? pages[pages.length - 1].route : '';
  if (current !== 'pages/login/login') {
    wx.reLaunch({ url: '/pages/login/login' });
  }
}

function requireLogin() {
  if (!getToken()) {
    redirectToLogin();
    return false;
  }
  return true;
}

function request(path, options = {}) {
  const method = options.method || 'GET';
  const auth = options.auth !== false;
  const token = getToken();
  return new Promise((resolve, reject) => {
    wx.request({
      url: `${config.baseUrl}${path}`,
      method,
      data: options.data || undefined,
      timeout: 12000,
      header: {
        'Content-Type': 'application/json',
        ...(auth && token ? { Authorization: `Bearer ${token}` } : {}),
      },
      success(response) {
        const body = response.data || {};
        if (response.statusCode >= 200 && response.statusCode < 300 && body.ok) {
          resolve(body.data);
          return;
        }
        const error = {
          status: response.statusCode,
          code: body.error ? body.error.code : 'REQUEST_FAILED',
          message: body.error ? body.error.message : '网络请求失败，请稍后重试',
          data: body.error || {},
        };
        if (response.statusCode === 401 && auth) {
          redirectToLogin();
        }
        reject(error);
      },
      fail(error) {
        reject({
          status: 0,
          code: 'NETWORK_ERROR',
          message: error.errMsg && error.errMsg.includes('timeout')
            ? '请求超时，请检查服务器是否已启动'
            : '无法连接服务器，请检查网络设置',
        });
      },
    });
  });
}

module.exports = {
  TOKEN_KEY,
  USER_KEY,
  clearSession,
  getToken,
  getUser,
  redirectToLogin,
  request,
  requireLogin,
  setSession,
  updateUser,
  get: (path, data) => request(path, { data }),
  post: (path, data) => request(path, { method: 'POST', data }),
  patch: (path, data) => request(path, { method: 'PATCH', data }),
  del: (path, data) => request(path, { method: 'DELETE', data }),
};
