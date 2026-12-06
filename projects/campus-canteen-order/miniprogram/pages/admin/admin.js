const api = require('../../utils/api')
const app = getApp()

Page({
  data: {
    stats: { topDishes: [], ordersLast7Days: [] },
    dishes: [],
    pickupCode: ''
  },

  onShow() {
    this.bootstrap()
  },

  async bootstrap() {
    try {
      await app.ensureSession()
      const stats = await api.get('/api/admin/stats')
      const normTop = (stats.topDishes || []).map((x, i) => ({
        dishId: x.dishId ?? x.DISHID ?? i,
        dishName: x.dishName ?? x.DISHNAME ?? '',
        totalQty: x.totalQty ?? x.TOTALQTY ?? 0
      }))
      const normDays = (stats.ordersLast7Days || []).map((x, i) => ({
        dayLabel: String(x.dayLabel ?? x.DAYLABEL ?? ''),
        orderCount: x.orderCount ?? x.ORDERCOUNT ?? 0
      }))
      this.setData({ stats: { topDishes: normTop, ordersLast7Days: normDays } })
    } catch (e) {
      wx.showToast({ title: e.message || '统计加载失败', icon: 'none' })
    }

    try {
      const dishes = await api.get('/api/admin/dishes')
      this.setData({ dishes })
    } catch (e) {
      wx.showToast({ title: e.message || '菜品加载失败', icon: 'none' })
    }
  },

  onPickup(e) {
    this.setData({ pickupCode: e.detail || '' })
  },

  async verify() {
    const code = (this.data.pickupCode || '').trim()
    if (!code) return
    wx.showLoading({ title: '核销中' })
    try {
      await app.ensureSession()
      await api.post('/api/admin/pickup/complete', { code })
      wx.showToast({ title: '已核销', icon: 'success' })
      this.setData({ pickupCode: '' })
    } catch (e) {
      wx.showToast({ title: e.message || '核销失败', icon: 'none' })
    } finally {
      wx.hideLoading()
    }
  },

  async toggleSold(e) {
    const id = e.currentTarget.dataset.id
    const sold = !!e.currentTarget.dataset.sold
    try {
      await app.ensureSession()
      await api.put(`/api/admin/dishes/${id}/sold-out`, { soldOut: sold })
      wx.showToast({ title: '已更新', icon: 'success' })
      this.bootstrap()
    } catch (err) {
      wx.showToast({ title: err.message || '失败', icon: 'none' })
    }
  }
})
