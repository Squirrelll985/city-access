const api = require('../../utils/api');
const util = require('../../utils/util');

Page({
  data: {
    loading: true,
    submitting: false,
    room: null,
    roomId: null,
    dates: [],
    date: '',
    dateIndex: 0,
    start: '',
    end: '',
    startOptions: [],
    endOptions: [],
    startIndex: 0,
    endIndex: 0,
    durationText: '',
    seats: [],
    rows: 0,
    cols: 0,
    selectedSeat: null,
    availableCount: 0,
    seatLegend: [
      { key: 'available', label: '空闲' },
      { key: 'reserved', label: '已预约' },
      { key: 'occupied', label: '使用中' },
      { key: 'leave', label: '暂离' },
    ],
    notice: '',
  },

  onLoad(options) {
    if (!api.requireLogin()) return;
    const roomId = Number(options.id);
    if (!roomId) {
      wx.showToast({ title: '自习室不存在', icon: 'none' });
      setTimeout(() => wx.navigateBack(), 800);
      return;
    }
    this.setData({ roomId, dates: util.buildDateOptions(7) });
    this.loadRoom();
  },

  onShow() {
    if (this.initialized && this.data.roomId && this.data.date) {
      this.fetchSeats(this.data.date, this.data.start, this.data.end);
    }
  },

  onPullDownRefresh() {
    if (this.data.roomId) {
      this.fetchSeats(this.data.date, this.data.start, this.data.end)
        .finally(() => wx.stopPullDownRefresh());
    } else {
      wx.stopPullDownRefresh();
    }
  },

  async loadRoom() {
    try {
      const room = await api.get(`/rooms/${this.data.roomId}`);
      const dates = this.data.dates;
      const preferred = this.defaultSlot(room, dates[0].date);
      if (!preferred) {
        wx.showToast({ title: '当前没有可预约时段', icon: 'none' });
        this.setData({ loading: false });
        return;
      }
      wx.setNavigationBarTitle({ title: room.name });
      this.setData({ room, date: preferred.date, start: preferred.start, end: preferred.end });
      await this.fetchSeats(preferred.date, preferred.start, preferred.end);
      this.initialized = true;
    } catch (error) {
      this.setData({ loading: false });
      wx.showToast({ title: error.message || '加载失败', icon: 'none' });
    }
  },

  defaultSlot(room, date) {
    const now = new Date();
    const nowMinutes = now.getHours() * 60 + now.getMinutes();
    const open = util.timeToMinutes(room.openTime);
    const close = util.timeToMinutes(room.closeTime);
    let candidate = date === util.formatDate(now) ? Math.max(nowMinutes + 10, open) : open;
    const offset = (candidate - open) % 60;
    if (offset !== 0) candidate += 60 - offset;
    if (candidate + 60 > close) {
      if (date === util.formatDate(now)) {
        const tomorrow = this.data.dates[1];
        if (!tomorrow) return null;
        return this.defaultSlot(room, tomorrow.date);
      }
      return null;
    }
    return {
      date,
      start: util.minutesToTime(candidate),
      end: util.minutesToTime(Math.min(candidate + 120, close)),
    };
  },

  makeEndOptions(start) {
    const room = this.data.room;
    if (!room) return [];
    const startMinutes = util.timeToMinutes(start);
    const close = util.timeToMinutes(room.closeTime);
    const result = [];
    const max = Math.min(startMinutes + 6 * 60, close);
    for (let cursor = startMinutes + 60; cursor <= max; cursor += 60) {
      const value = util.minutesToTime(cursor);
      result.push({ value, label: value });
    }
    return result;
  },

  async fetchSeats(date, start, end, retried = false) {
    if (!this.data.roomId) return;
    this.setData({ loading: true });
    try {
      const query = `date=${date}&start=${start}&end=${end}`;
      const data = await api.get(`/rooms/${this.data.roomId}/seats?${query}`);
      const availableStarts = data.slots
        .filter((slot) => !slot.disabled)
        .map((slot) => ({ value: slot.start, label: slot.start }));
      if (!availableStarts.length) {
        if (date === this.data.dates[0].date && this.data.dates[1]) {
          const tomorrow = this.data.dates[1].date;
          const slot = this.defaultSlot(data.room, tomorrow);
          this.setData({ loading: false });
          return this.fetchSeats(tomorrow, slot.start, slot.end, true);
        }
        this.setData({ loading: false, availableCount: 0 });
        wx.showToast({ title: '该日期已无可预约时段', icon: 'none' });
        return;
      }
      let chosenStart = start;
      if (!availableStarts.some((item) => item.value === chosenStart)) {
        chosenStart = availableStarts[0].value;
      }
      const endOptions = this.makeEndOptions(chosenStart);
      let chosenEnd = end;
      if (!endOptions.some((item) => item.value === chosenEnd)) {
        chosenEnd = endOptions.length ? endOptions[Math.min(1, endOptions.length - 1)].value : '';
      }
      if (!retried && (chosenStart !== data.start || chosenEnd !== data.end)) {
        this.setData({ loading: false });
        return this.fetchSeats(date, chosenStart, chosenEnd, true);
      }
      if (!chosenEnd) {
        this.setData({ loading: false });
        wx.showToast({ title: '请选择有效的结束时间', icon: 'none' });
        return;
      }
      const dateIndex = Math.max(0, this.data.dates.findIndex((item) => item.date === date));
      const startIndex = Math.max(0, availableStarts.findIndex((item) => item.value === chosenStart));
      const endIndex = Math.max(0, endOptions.findIndex((item) => item.value === chosenEnd));
      const selectedSeat = null;
      const seats = data.seats.map((seat) => ({
        ...seat,
        shortNo: seat.seatNo.slice(-2),
        typeText: util.seatTypeText(seat.type),
      }));
      this.setData({
        loading: false,
        room: data.room,
        date,
        dateIndex,
        start: chosenStart,
        end: chosenEnd,
        startOptions: availableStarts,
        endOptions,
        startIndex,
        endIndex,
        durationText: `${(util.timeToMinutes(chosenEnd) - util.timeToMinutes(chosenStart)) / 60} 小时`,
        seats,
        rows: data.rows,
        cols: data.cols,
        selectedSeat,
        availableCount: seats.filter((seat) => seat.status === 'available').length,
        notice: data.notice,
      });
    } catch (error) {
      this.setData({ loading: false });
      wx.showToast({ title: error.message || '座位加载失败', icon: 'none' });
    }
  },

  chooseDate(event) {
    const index = Number(event.currentTarget.dataset.index);
    if (index === this.data.dateIndex) return;
    const date = this.data.dates[index].date;
    const slot = this.defaultSlot(this.data.room, date);
    if (!slot) {
      wx.showToast({ title: '该日期暂无可预约时段', icon: 'none' });
      return;
    }
    this.fetchSeats(date, slot.start, slot.end);
  },

  changeStart(event) {
    const index = Number(event.detail.value);
    const start = this.data.startOptions[index].value;
    const options = this.makeEndOptions(start);
    if (!options.length) return;
    const end = options[Math.min(1, options.length - 1)].value;
    this.setData({ selectedSeat: null });
    this.fetchSeats(this.data.date, start, end);
  },

  changeEnd(event) {
    const index = Number(event.detail.value);
    const end = this.data.endOptions[index].value;
    if (!end) return;
    this.setData({ selectedSeat: null });
    this.fetchSeats(this.data.date, this.data.start, end);
  },

  selectSeat(event) {
    const id = Number(event.currentTarget.dataset.id);
    const seat = this.data.seats.find((item) => item.id === id);
    if (!seat) return;
    if (seat.status !== 'available') {
      wx.showToast({ title: `${seat.seatNo} 号座当前${seat.statusText}`, icon: 'none' });
      return;
    }
    if (this.data.selectedSeat && this.data.selectedSeat.id === id) {
      this.setData({ selectedSeat: null });
      return;
    }
    this.setData({ selectedSeat: seat });
  },

  async toggleFavorite() {
    if (!this.data.room) return;
    try {
      const result = await api.request(`/rooms/${this.data.room.id}/favorite`, {
        method: this.data.room.favorite ? 'DELETE' : 'POST',
      });
      this.setData({ 'room.favorite': result.favorite });
      wx.showToast({ title: result.favorite ? '已收藏' : '已取消收藏', icon: 'none' });
    } catch (error) {
      wx.showToast({ title: error.message, icon: 'none' });
    }
  },

  confirmBooking() {
    const { selectedSeat, room, date, start, end } = this.data;
    if (!selectedSeat || !room) {
      wx.showToast({ title: '请先选择空闲座位', icon: 'none' });
      return;
    }
    wx.showModal({
      title: '确认预约',
      content: `${room.name}\n${date} ${start}-${end}\n${selectedSeat.seatNo} 号座`,
      confirmText: '提交预约',
      confirmColor: '#234c3a',
      success: (result) => {
        if (result.confirm) this.submitBooking();
      },
    });
  },

  async submitBooking() {
    if (this.data.submitting) return;
    const { selectedSeat, date, start, end } = this.data;
    this.setData({ submitting: true });
    try {
      const reservation = await api.post('/reservations', {
        seatId: selectedSeat.id,
        date,
        startTime: start,
        endTime: end,
      });
      this.setData({ submitting: false, selectedSeat: null });
      wx.showModal({
        title: '预约成功',
        content: `预约单 ${reservation.orderNo}\n请在 ${start} 后 15 分钟内到馆签到。`,
        confirmText: '查看预约',
        cancelText: '继续选座',
        confirmColor: '#234c3a',
        success: (result) => {
          if (result.confirm) {
            wx.switchTab({ url: '/pages/reservations/reservations' });
          } else {
            this.fetchSeats(date, start, end);
          }
        },
      });
    } catch (error) {
      this.setData({ submitting: false });
      if (error.code === 'BLACKLISTED') {
        wx.showModal({
          title: '预约功能已暂停',
          content: error.message,
          showCancel: false,
          confirmText: '知道了',
        });
        return;
      }
      wx.showToast({ title: error.message || '预约失败', icon: 'none' });
      if (['SEAT_CONFLICT', 'USER_CONFLICT'].includes(error.code)) {
        this.fetchSeats(date, start, end);
      }
    }
  },

  onShareAppMessage() {
    return {
      title: this.data.room ? `静园自习 · ${this.data.room.name}` : '静园自习',
      path: `/pages/room/room?id=${this.data.roomId}`,
    };
  },
});
