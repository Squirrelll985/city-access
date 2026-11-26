import * as echarts from '../../components/ec-canvas/echarts';
const api = require('../../utils/api');
const util = require('../../utils/util');

Page({
  data: {
    loading: true,
    user: { name: '', studentNo: '' },
    initial: '静',
    stats: {
      monthLabel: '',
      sessionCount: 0,
      completedSessions: 0,
      monthMinutes: 0,
      week: [],
    },
    monthHours: '0.0',
    avgText: '0 分钟',
    blacklist: null,
    ec: {
      lazyLoad: true,
      disableTouch: true,
    },
    version: '1.0.0',
  },

  onShow() {
    if (!api.requireLogin()) return;
    this.loadProfile();
  },

  onReady() {
    this.pageReady = true;
    if (this.data.stats) this.renderChart();
  },

  async loadProfile() {
    this.setData({ loading: true });
    try {
      const [user, stats] = await Promise.all([
        api.get('/me'),
        api.get('/stats'),
      ]);
      this.setData({
        loading: false,
        user,
        initial: (user.name || '静').slice(0, 1),
        stats,
        monthHours: util.formatHours(stats.totalMinutes),
        avgText: util.formatDuration(stats.avgMinutes),
        blacklist: user.blacklisted ? {
          until: user.blacklistUntil.slice(5, 16).replace(/-/g, '.'),
          reason: user.blacklistReason,
        } : null,
      });
      api.updateUser(user);
      this.renderChart();
    } catch (error) {
      this.setData({ loading: false });
      wx.showToast({ title: error.message || '加载失败', icon: 'none' });
    }
  },

  renderChart() {
    if (!this.pageReady || !this.data.stats) return;
    const option = this.buildChartOption();
    if (this.chartInstance) {
      this.chartInstance.setOption(option);
      return;
    }
    const component = this.selectComponent('#week-chart');
    if (!component) return;
    this.chartComponent = component;
    component.init((canvas, width, height, dpr) => {
      const chart = echarts.init(canvas, null, {
        width,
        height,
        devicePixelRatio: dpr,
      });
      canvas.setChart(chart);
      chart.setOption(option);
      this.chartInstance = chart;
      return chart;
    });
  },

  buildChartOption() {
    const week = this.data.stats.week || [];
    return {
      backgroundColor: 'transparent',
      animationDuration: 500,
      grid: { left: 42, right: 16, top: 34, bottom: 28 },
      tooltip: {
        trigger: 'axis',
        backgroundColor: '#234c3a',
        borderWidth: 0,
        textStyle: { color: '#f8f2e5', fontSize: 11 },
        formatter: (params) => {
          const item = params[0];
          return `${item.name}\n自习 ${item.value} 分钟`;
        },
      },
      xAxis: {
        type: 'category',
        data: week.map((item) => item.label),
        axisLine: { lineStyle: { color: '#e3ddd0' } },
        axisTick: { show: false },
        axisLabel: { color: '#8d938a', fontSize: 10 },
      },
      yAxis: {
        type: 'value',
        minInterval: 30,
        axisLine: { show: false },
        axisTick: { show: false },
        axisLabel: { color: '#9ba096', fontSize: 9 },
        splitLine: { lineStyle: { color: '#eee9dd', type: 'dashed' } },
      },
      series: [{
        type: 'bar',
        barWidth: 16,
        data: week.map((item, index) => ({
          value: item.minutes,
          itemStyle: {
            color: index === week.length - 1 ? '#234c3a' : '#cdb891',
            borderRadius: [4, 4, 0, 0],
          },
        })),
        label: {
          show: true,
          position: 'top',
          color: '#777f76',
          fontSize: 9,
          formatter: (params) => (params.value > 0 ? params.value : ''),
        },
      }],
    };
  },

  goReservations() {
    wx.switchTab({ url: '/pages/reservations/reservations' });
  },

  goFavorites() {
    const app = getApp();
    app.globalData.favoriteOnly = true;
    wx.switchTab({ url: '/pages/rooms/rooms' });
  },

  goFeedback() {
    wx.navigateTo({ url: '/pages/feedback/feedback' });
  },

  goEdit() {
    wx.navigateTo({ url: '/pages/edit-profile/edit-profile' });
  },

  showRules() {
    wx.showModal({
      title: '预约与签到规则',
      content: '1. 可提前 7 天预约，单次最长 6 小时。\n2. 开场前 30 分钟可免费取消；开场后 15 分钟内需完成签到。\n3. 超时未签到记为爽约并释放座位；7 天内累计 3 次爽约将暂停预约 24 小时。\n4. 使用中可暂离 5—60 分钟，超时未返回座位自动释放。',
      showCancel: false,
      confirmText: '知道了',
      confirmColor: '#234c3a',
    });
  },

  showAbout() {
    wx.showModal({
      title: '关于静园自习',
      content: '静园自习室座位预约系统\n版本 1.0.0\n课程设计作品，用于校园自习空间预约与座位管理。',
      showCancel: false,
      confirmText: '关闭',
      confirmColor: '#234c3a',
    });
  },

  async logout() {
    const result = await new Promise((resolve) => {
      wx.showModal({
        title: '退出登录',
        content: '退出后需要重新进行微信授权，确定退出吗？',
        confirmText: '退出',
        confirmColor: '#9c4b3f',
        success: resolve,
        fail: () => resolve({ confirm: false }),
      });
    });
    if (!result.confirm) return;
    api.clearSession();
    wx.reLaunch({ url: '/pages/login/login' });
  },
});
