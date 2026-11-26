const api = require('../../utils/api');
const config = require('../../utils/config');

Page({
  data: {
    step: 'login',
    loading: false,
    demoLoading: false,
    error: '',
    ticket: '',
    studentNo: '',
    name: '',
  },

  onLoad() {
    if (api.getToken()) {
      wx.switchTab({ url: '/pages/index/index' });
    }
  },

  handleWxLogin() {
    if (this.data.loading) return;
    this.setData({ loading: true, error: '' });
    wx.login({
      success: (result) => {
        if (!result.code) {
          this.setData({ loading: false, error: '微信登录未返回有效凭证，请重试' });
          return;
        }
        this.loginWithCode(result.code);
      },
      fail: () => {
        this.setData({ loading: false, error: '未能唤起微信登录，请稍后再试' });
      },
    });
  },

  async loginWithCode(code) {
    try {
      let devKey = wx.getStorageSync('jingyuan_dev_key');
      if (!devKey) {
        devKey = `dev_${Date.now()}_${Math.random().toString(36).slice(2, 10)}`;
        wx.setStorageSync('jingyuan_dev_key', devKey);
      }
      const result = await api.post('/auth/wx-login', { code, devKey });
      if (result.needBind) {
        this.setData({ step: 'bind', ticket: result.bindTicket, loading: false });
        return;
      }
      this.finishLogin(result);
    } catch (error) {
      this.setData({ loading: false, error: error.message });
    }
  },

  handleStudentNo(event) {
    this.setData({ studentNo: event.detail.value });
  },

  handleName(event) {
    this.setData({ name: event.detail.value });
  },

  async handleBind() {
    const studentNo = this.data.studentNo.trim().toUpperCase();
    const name = this.data.name.trim();
    if (!/^[A-Za-z0-9]{6,20}$/.test(studentNo)) {
      this.setData({ error: '学号应为 6 至 20 位字母或数字' });
      return;
    }
    if (name.length < 2) {
      this.setData({ error: '请填写真实姓名，至少 2 个字' });
      return;
    }
    this.setData({ loading: true, error: '' });
    try {
      const result = await api.post('/auth/bind', {
        ticket: this.data.ticket,
        studentNo,
        name,
      });
      this.finishLogin(result);
    } catch (error) {
      this.setData({ loading: false, error: error.message });
    }
  },

  async handleDemoLogin() {
    if (this.data.demoLoading) return;
    this.setData({ demoLoading: true, error: '' });
    try {
      const result = await api.post('/auth/demo-login', { studentNo: config.demoStudentNo });
      this.finishLogin(result);
    } catch (error) {
      this.setData({ demoLoading: false, error: error.message });
    }
  },

  finishLogin(result) {
    api.setSession(result.token, result.user);
    this.setData({ loading: false, demoLoading: false });
    wx.reLaunch({ url: '/pages/index/index' });
  },

  backToLogin() {
    this.setData({ step: 'login', error: '', studentNo: '', name: '' });
  },
});
