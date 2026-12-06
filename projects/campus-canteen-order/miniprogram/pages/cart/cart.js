const api = require('../../utils/api')
const app = getApp()

function moneyCent(priceStr, qty) {
  const p = Number(priceStr)
  if (Number.isNaN(p)) return 0
  return Math.round(p * 100) * qty
}

Page({
  data: {
    lines: [],
    totalCent: 0,
    remark: ''
  },

  onShow() {
    this.refresh()
  },

  refresh() {
    const lines = app.cartList().map((x) => ({
      ...x,
      lineTotal: (Number(x.price) * x.qty).toFixed(2)
    }))
    const totalCent = lines.reduce((a, b) => a + moneyCent(b.price, b.qty), 0)
    this.setData({ lines, totalCent })
  },

  onRemark(e) {
    this.setData({ remark: e.detail || '' })
  },

  goMenu() {
    wx.navigateTo({ url: '/pages/menu/menu' })
  },

  async submit() {
    const items = app.cartList().map((x) => ({ dishId: x.dishId, quantity: x.qty }))
    if (!items.length) return
    wx.showLoading({ title: '提交中' })
    try {
      await app.ensureSession()
      const order = await api.post('/api/orders', { items, remark: this.data.remark || '' })
      app.globalData.cartMap = {}
      wx.hideLoading()
      wx.showToast({ title: '已提交', icon: 'success' })
      wx.navigateTo({ url: `/pages/order-detail/order-detail?id=${order.id}` })
    } catch (e) {
      wx.hideLoading()
      wx.showToast({ title: e.message || '失败', icon: 'none' })
    }
  }
})
