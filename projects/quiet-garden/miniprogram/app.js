App({
  globalData: {
    favoriteOnly: false,
    user: null,
    baseUrl: 'http://127.0.0.1:3000/api',
  },

  onLaunch() {
    const token = wx.getStorageSync('jingyuan_token');
    if (token) {
      this.globalData.token = token;
    }
  },

  requireLogin() {
    const token = wx.getStorageSync('jingyuan_token');
    if (!token) {
      wx.reLaunch({ url: '/pages/login/login' });
      return false;
    }
    return true;
  },
});
