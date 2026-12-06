const api = require('../../utils/api')
const app = getApp()

Page({
  data: {
    orders: [],
    statusText: {
      PENDING_PAYMENT: '待支付',
      PAID: '待取餐',
      COMPLETED: '已完成',
      CANCELLED: '已取消'
    }
  },

  onShow() {
    this.load()
  },

  async load() {
    wx.showNavigationBarLoading()
    try {
      await app.ensureSession()
      const orders = await api.get('/api/orders')
      const view = (orders || []).map((o) => ({
        ...o,
        createdAt: (o.createdAt || '').replace('T', ' ').slice(0, 16)
      }))
      this.setData({ orders: view })
    } catch (e) {
      wx.showToast({ title: e.message || '加载失败', icon: 'none' })
    } finally {
      wx.hideNavigationBarLoading()
    }
  },

  open(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({ url: `/pages/order-detail/order-detail?id=${id}` })
  }
})
