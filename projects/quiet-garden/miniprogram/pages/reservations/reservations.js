const api = require('../../utils/api');
const util = require('../../utils/util');

function confirmModal(options) {
  return new Promise((resolve) => {
    wx.showModal({
      ...options,
      success: (result) => resolve(result),
      fail: () => resolve({ confirm: false, cancel: true }),
    });
  });
}

Page({
  data: {
    tab: 'active',
    loading: true,
    active: [],
    history: [],
    activeCount: 0,
    blacklist: null,
    refreshing: false,
  },

  onShow() {
    if (!api.requireLogin()) return;
    this.loadAll();
  },

  onHide() {
    this.clearTimer();
  },

  onUnload() {
    this.clearTimer();
  },

  onPullDownRefresh() {
    this.loadAll().finally(() => wx.stopPullDownRefresh());
  },

  async loadAll() {
    this.setData({ loading: true });
    try {
      const [me, active, history] = await Promise.all([
        api.get('/me'),
        api.get('/reservations?type=active'),
        api.get('/reservations?type=history'),
      ]);
      const mappedActive = active.map((item) => this.mapReservation(item));
      const mappedHistory = history.map((item) => this.mapReservation(item));
      this.setData({
        loading: false,
        active: mappedActive,
        history: mappedHistory,
        activeCount: mappedActive.length,
        blacklist: me.blacklisted ? {
          until: me.blacklistUntil.slice(5, 16).replace(/-/g, '.'),
          reason: me.blacklistReason,
        } : null,
      });
      this.startTimer(mappedActive);
    } catch (error) {
      this.setData({ loading: false });
      wx.showToast({ title: error.message || '加载失败', icon: 'none' });
    }
  },

  mapReservation(item) {
    return {
      ...item,
      statusClass: util.statusClass(item.status),
      statusText: util.statusText(item.status),
      dateLabel: `${item.date.slice(5, 7)} 月 ${item.date.slice(8, 10)} 日`,
      timeRange: `${item.startTime} — ${item.endTime}`,
      durationText: item.durationMinutes >= 60
        ? `${item.durationMinutes / 60} 小时`
        : `${item.durationMinutes} 分钟`,
      actualText: util.formatDuration(item.actualMinutes),
      leaveCountdown: util.formatCountdown(item.leaveRemainingSeconds),
      checkedInText: item.checkedInAt ? item.checkedInAt.slice(11, 16) : '',
      cancelDeadlineText: item.cancelDeadline ? item.cancelDeadline.slice(5, 16).replace(/-/g, '.') : '',
      graceTime: item.graceDeadline ? item.graceDeadline.slice(11, 16) : item.startTime,
      cancelHint: item.canCancel
        ? `可在 ${item.cancelDeadline.slice(5, 16).replace(/-/g, '.')} 前取消`
        : `签到时间 ${item.startTime}—${item.graceDeadline.slice(11, 16)}`,
    };
  },

  startTimer(list) {
    this.clearTimer();
    if (!list.some((item) => item.canReturn && item.leaveRemainingSeconds > 0)) return;
    this.timer = setInterval(() => {
      let expired = false;
      const active = this.data.active.map((item) => {
        if (!item.canReturn || item.leaveRemainingSeconds <= 0) return item;
        const next = item.leaveRemainingSeconds - 1;
        if (next <= 0) expired = true;
        return {
          ...item,
          leaveRemainingSeconds: Math.max(0, next),
          leaveCountdown: util.formatCountdown(next),
        };
      });
      this.setData({ active });
      if (expired) {
        this.clearTimer();
        setTimeout(() => this.loadAll(), 1200);
      }
    }, 1000);
  },

  clearTimer() {
    if (this.timer) {
      clearInterval(this.timer);
      this.timer = null;
    }
  },

  switchTab(event) {
    const tab = event.currentTarget.dataset.tab;
    if (tab !== this.data.tab) this.setData({ tab });
  },

  async cancel(event) {
    const id = Number(event.currentTarget.dataset.id);
    const item = this.data.active.find((row) => row.id === id);
    if (!item) return;
    const result = await confirmModal({
      title: '取消预约',
      content: `确定取消 ${item.roomName} ${item.seatNo} 号座吗？开场前 30 分钟可免费取消。`,
      confirmText: '确认取消',
      confirmColor: '#9c4b3f',
    });
    if (!result.confirm) return;
    try {
      await api.post(`/reservations/${id}/cancel`);
      wx.showToast({ title: '预约已取消', icon: 'none' });
      this.loadAll();
    } catch (error) {
      wx.showToast({ title: error.message, icon: 'none' });
    }
  },

  async checkIn(event) {
    const id = Number(event.currentTarget.dataset.id);
    try {
      await api.post(`/reservations/${id}/check-in`);
      wx.showToast({ title: '签到成功，祝学习顺利', icon: 'none' });
      this.loadAll();
    } catch (error) {
      wx.showToast({ title: error.message, icon: 'none' });
      this.loadAll();
    }
  },

  leave(event) {
    const id = Number(event.currentTarget.dataset.id);
    wx.showActionSheet({
      itemList: ['暂离 10 分钟', '暂离 20 分钟', '暂离 30 分钟'],
      success: async (result) => {
        const minutes = [10, 20, 30][result.tapIndex];
        try {
          await api.post(`/reservations/${id}/leave`, { minutes });
          wx.showToast({ title: `已暂离 ${minutes} 分钟`, icon: 'none' });
          this.loadAll();
        } catch (error) {
          wx.showToast({ title: error.message, icon: 'none' });
        }
      },
    });
  },

  async back(event) {
    const id = Number(event.currentTarget.dataset.id);
    try {
      await api.post(`/reservations/${id}/return`);
      wx.showToast({ title: '已返回座位', icon: 'none' });
      this.loadAll();
    } catch (error) {
      wx.showToast({ title: error.message, icon: 'none' });
      this.loadAll();
    }
  },

  async checkOut(event) {
    const id = Number(event.currentTarget.dataset.id);
    const result = await confirmModal({
      title: '结束学习',
      content: '结束后座位将立即释放，已签到时长会计入本月统计。',
      confirmText: '结束并释放',
      confirmColor: '#234c3a',
    });
    if (!result.confirm) return;
    try {
      await api.post(`/reservations/${id}/check-out`);
      wx.showToast({ title: '本次自习已结束', icon: 'none' });
      this.loadAll();
    } catch (error) {
      wx.showToast({ title: error.message, icon: 'none' });
    }
  },

  goRooms() {
    wx.switchTab({ url: '/pages/rooms/rooms' });
  },

  goRoom(event) {
    wx.navigateTo({ url: `/pages/room/room?id=${event.currentTarget.dataset.room}` });
  },
});
