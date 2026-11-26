const api = require('../../utils/api');
const util = require('../../utils/util');

Page({
  data: {
    categories: ['设施报修', '环境问题', '服务建议', '其他'],
    category: '设施报修',
    rooms: [],
    roomOptions: ['不指定自习室'],
    roomIndex: 0,
    content: '',
    contact: '',
    submitting: false,
    list: [],
    loading: true,
    error: '',
  },

  onLoad() {
    if (!api.requireLogin()) return;
    this.loadData();
  },

  onShow() {
    if (this.loaded) this.loadFeedback();
  },

  async loadData() {
    try {
      const [rooms, list] = await Promise.all([
        api.get('/rooms'),
        api.get('/feedback'),
      ]);
      this.setData({
        rooms,
        roomOptions: ['不指定自习室', ...rooms.map((room) => room.name)],
        list: list.map((item) => this.mapFeedback(item)),
        loading: false,
      });
      this.loaded = true;
    } catch (error) {
      this.setData({ loading: false });
      wx.showToast({ title: error.message || '加载失败', icon: 'none' });
    }
  },

  async loadFeedback() {
    try {
      const list = await api.get('/feedback');
      this.setData({ list: list.map((item) => this.mapFeedback(item)) });
    } catch (error) {
      // 静默失败，保留已有内容
    }
  },

  mapFeedback(item) {
    return {
      ...item,
      statusClass: util.statusClass(item.status),
      statusText: util.statusText(item.status),
      timeText: item.createdAt.slice(5, 16).replace(/-/g, '.'),
      replyTime: item.repliedAt ? item.repliedAt.slice(5, 16).replace(/-/g, '.') : '',
    };
  },

  chooseCategory(event) {
    this.setData({ category: event.currentTarget.dataset.value, error: '' });
  },

  changeRoom(event) {
    this.setData({ roomIndex: Number(event.detail.value) });
  },

  handleContent(event) {
    this.setData({ content: event.detail.value, error: '' });
  },

  handleContact(event) {
    this.setData({ contact: event.detail.value });
  },

  async submit() {
    const content = this.data.content.trim();
    if (content.length < 5) {
      this.setData({ error: '请至少填写 5 个字的反馈内容' });
      return;
    }
    if (this.data.submitting) return;
    this.setData({ submitting: true, error: '' });
    const roomId = this.data.roomIndex > 0 ? this.data.rooms[this.data.roomIndex - 1].id : null;
    try {
      await api.post('/feedback', {
        category: this.data.category,
        roomId,
        content,
        contact: this.data.contact.trim(),
      });
      this.setData({ submitting: false, content: '', contact: '', roomIndex: 0 });
      wx.showToast({ title: '反馈已提交', icon: 'none' });
      this.loadFeedback();
    } catch (error) {
      this.setData({ submitting: false, error: error.message });
    }
  },
});
