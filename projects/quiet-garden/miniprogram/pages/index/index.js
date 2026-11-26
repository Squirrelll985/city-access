const api = require('../../utils/api');
const util = require('../../utils/util');

Page({
  data: {
    loading: true,
    greeting: '',
    dateLabel: '',
    user: null,
    initial: '静',
    current: null,
    favorites: [],
    recommended: [],
    stats: null,
    blacklist: null,
    refreshing: false,
  },

  onShow() {
    if (!api.requireLogin()) return;
    this.loadHome(!this.data.user);
  },

  onPullDownRefresh() {
    this.loadHome(false).finally(() => wx.stopPullDownRefresh());
  },

  async loadHome(showSkeleton) {
    if (showSkeleton) this.setData({ loading: true });
    try {
      const data = await api.get('/home');
      const stats = {
        ...data.stats,
        hours: util.formatHours(data.stats.totalMinutes),
        avgText: util.formatDuration(data.stats.avgMinutes),
      };
      const current = data.currentReservation ? {
        ...data.currentReservation,
        statusClass: util.statusClass(data.currentReservation.status),
        timeRange: `${data.currentReservation.startTime} — ${data.currentReservation.endTime}`,
        dateLabel: data.currentReservation.date.slice(5).replace('-', '月') + '日',
        leaveText: data.currentReservation.leaveUntil
          ? `暂离至 ${data.currentReservation.leaveUntil.slice(11, 16)}`
          : '',
        statusHint: data.currentReservation.leaveUntil
          ? `暂离至 ${data.currentReservation.leaveUntil.slice(11, 16)}`
          : data.currentReservation.status === 'checked_in'
            ? '已签到，专注进行中'
            : data.currentReservation.canCheckIn
              ? '已到签到时间，请及时入座'
              : '开场前 30 分钟可取消预约',
      } : null;
      const favorites = data.favorites.slice(0, 4).map((room) => ({
        ...room,
        vacancy: Math.max(0, room.freeSeats),
        occupancy: room.totalSeats ? Math.round((room.totalSeats - room.freeSeats) / room.totalSeats * 100) : 0,
      }));
      this.setData({
        loading: false,
        greeting: util.greeting(),
        dateLabel: this.buildDateLabel(),
        user: data.user,
        initial: (data.user.name || '静').slice(0, 1),
        current,
        favorites,
        recommended: data.recommended,
        stats,
        blacklist: data.user.blacklisted ? {
          until: data.user.blacklistUntil.slice(5, 16).replace(/-/g, '.'),
          reason: data.user.blacklistReason,
        } : null,
      });
      wx.setStorageSync('jingyuan_user', data.user);
    } catch (error) {
      this.setData({ loading: false });
      wx.showToast({ title: error.message || '加载失败', icon: 'none' });
    }
  },

  buildDateLabel() {
    const now = new Date();
    const weekdays = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'];
    return `${now.getMonth() + 1} 月 ${now.getDate()} 日 · ${weekdays[now.getDay()]}`;
  },

  goRooms() {
    wx.switchTab({ url: '/pages/rooms/rooms' });
  },

  goRoom(event) {
    const id = event.currentTarget.dataset.id;
    wx.navigateTo({ url: `/pages/room/room?id=${id}` });
  },

  goReservations() {
    wx.switchTab({ url: '/pages/reservations/reservations' });
  },

  goProfile() {
    wx.switchTab({ url: '/pages/profile/profile' });
  },

  async toggleFavorite(event) {
    const id = event.currentTarget.dataset.id;
    const room = this.data.recommended.find((item) => item.id === id);
    const favorites = this.data.favorites.find((item) => item.id === id);
    const isFavorite = Boolean(room ? room.favorite : favorites && favorites.favorite);
    try {
      await api.request(`/rooms/${id}/favorite`, { method: isFavorite ? 'DELETE' : 'POST' });
      wx.showToast({ title: isFavorite ? '已取消收藏' : '已收藏', icon: 'none' });
      this.loadHome(false);
    } catch (error) {
      wx.showToast({ title: error.message, icon: 'none' });
    }
  },
});
