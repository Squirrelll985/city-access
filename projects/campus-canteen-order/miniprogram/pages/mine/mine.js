const app = getApp()

Page({
  data: {
    user: {}
  },

  onShow() {
    const user = wx.getStorageSync('user') || app.globalData.user || {}
    this.setData({ user })
  },

  async staffLogin() {
    try {
      const user = await app.staffLogin()
      this.setData({ user })
      wx.showToast({ title: '已切换', icon: 'success' })
    } catch (e) {
      wx.showToast({ title: e.message || '失败', icon: 'none' })
    }
  },

  goAdmin() {
    wx.navigateTo({ url: '/pages/admin/admin' })
  },

  relogin() {
    app.wxLogin()
    setTimeout(() => {
      const user = wx.getStorageSync('user') || {}
      this.setData({ user })
      wx.showToast({ title: '已刷新', icon: 'none' })
    }, 600)
  }
})
