const api = require('../../utils/api')

Page({
  data: {
    id: null,
    order: null,
    statusText: {
      PENDING_PAYMENT: '待支付',
      PAID: '待取餐',
      COMPLETED: '已完成',
      CANCELLED: '已取消'
    }
  },

  onLoad(q) {
    this.setData({ id: Number(q.id) })
  },

  onShow() {
    if (this.data.id) this.load()
  },

  async load() {
    wx.showNavigationBarLoading()
    try {
      await getApp().ensureSession()
      const order = await api.get(`/api/orders/${this.data.id}`)
      this.setData({ order })
    } catch (e) {
      wx.showToast({ title: e.message || '加载失败', icon: 'none' })
    } finally {
      wx.hideNavigationBarLoading()
    }
  },

  async pay() {
    wx.showLoading({ title: '支付中' })
    try {
      await getApp().ensureSession()
      const order = await api.post(`/api/orders/${this.data.id}/pay`, {})
      this.setData({ order })
      wx.showToast({ title: '支付成功', icon: 'success' })
    } catch (e) {
      wx.showToast({ title: e.message || '支付失败', icon: 'none' })
    } finally {
      wx.hideLoading()
    }
  }
})
