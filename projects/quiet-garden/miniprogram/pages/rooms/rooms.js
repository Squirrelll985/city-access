const api = require('../../utils/api');

Page({
  data: {
    loading: true,
    rooms: [],
    buildings: [],
    building: '',
    openNow: false,
    favoriteOnly: false,
    total: 0,
  },

  onLoad() {
    this.loadBuildings();
  },

  onShow() {
    if (!api.requireLogin()) return;
    const app = getApp();
    if (app.globalData.favoriteOnly) {
      app.globalData.favoriteOnly = false;
      this.setData({ favoriteOnly: true });
    }
    this.loadRooms();
  },

  onPullDownRefresh() {
    this.loadRooms().finally(() => wx.stopPullDownRefresh());
  },

  async loadBuildings() {
    try {
      const buildings = await api.get('/rooms/buildings');
      this.setData({ buildings });
    } catch (error) {
      // 楼宇筛选失败不阻断主列表
    }
  },

  async loadRooms() {
    this.setData({ loading: true });
    try {
      const query = [];
      if (this.data.building) query.push(`building=${encodeURIComponent(this.data.building)}`);
      if (this.data.openNow) query.push('openNow=1');
      const rooms = await api.get(`/rooms${query.length ? `?${query.join('&')}` : ''}`);
      const filtered = this.data.favoriteOnly ? rooms.filter((room) => room.favorite) : rooms;
      this.setData({ rooms: filtered, total: filtered.length, loading: false });
    } catch (error) {
      this.setData({ loading: false });
      wx.showToast({ title: error.message || '加载失败', icon: 'none' });
    }
  },

  chooseBuilding(event) {
    const building = event.currentTarget.dataset.name;
    this.setData({ building: this.data.building === building ? '' : building });
    this.loadRooms();
  },

  toggleOpen() {
    this.setData({ openNow: !this.data.openNow });
    this.loadRooms();
  },

  clearFavorite() {
    this.setData({ favoriteOnly: false });
    this.loadRooms();
  },

  goRoom(event) {
    wx.navigateTo({ url: `/pages/room/room?id=${event.currentTarget.dataset.id}` });
  },

  async toggleFavorite(event) {
    const id = event.currentTarget.dataset.id;
    const room = this.data.rooms.find((item) => item.id === id);
    try {
      await api.request(`/rooms/${id}/favorite`, { method: room.favorite ? 'DELETE' : 'POST' });
      wx.showToast({ title: room.favorite ? '已取消收藏' : '已收藏', icon: 'none' });
      this.loadRooms();
    } catch (error) {
      wx.showToast({ title: error.message, icon: 'none' });
    }
  },
});
