const api = require('../../utils/api');

Page({
  data: {
    name: '',
    phone: '',
    studentNo: '',
    saving: false,
    error: '',
  },

  onLoad() {
    if (!api.requireLogin()) return;
    const cached = api.getUser();
    if (cached) {
      this.setData({
        name: cached.name || '',
        phone: cached.phone || '',
        studentNo: cached.studentNo || '',
      });
    }
    this.loadProfile();
  },

  async loadProfile() {
    try {
      const user = await api.get('/me');
      this.setData({
        name: user.name,
        phone: user.phone || '',
        studentNo: user.studentNo,
      });
      api.updateUser(user);
    } catch (error) {
      this.setData({ error: error.message });
    }
  },

  handleName(event) {
    this.setData({ name: event.detail.value, error: '' });
  },

  handlePhone(event) {
    this.setData({ phone: event.detail.value, error: '' });
  },

  async save() {
    const name = this.data.name.trim();
    const phone = this.data.phone.trim();
    if (name.length < 2) {
      this.setData({ error: '姓名至少需要 2 个字' });
      return;
    }
    if (phone && !/^1[3-9]\d{9}$/.test(phone)) {
      this.setData({ error: '手机号格式不正确' });
      return;
    }
    if (this.data.saving) return;
    this.setData({ saving: true, error: '' });
    try {
      const user = await api.patch('/me', { name, phone });
      api.updateUser(user);
      wx.showToast({ title: '资料已保存', icon: 'none' });
      setTimeout(() => wx.navigateBack(), 600);
    } catch (error) {
      this.setData({ saving: false, error: error.message });
    }
  },
});
