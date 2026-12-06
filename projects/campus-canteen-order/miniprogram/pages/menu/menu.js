const api = require('../../utils/api')
const app = getApp()
const { getDishImage } = require('../../utils/dish-image')

function splitTags(s) {
  if (!s) return []
  return s.split(/[|,，]/).map((x) => x.trim()).filter(Boolean)
}

Page({
  data: {
    categories: [],
    activeId: null,
    dishes: [],
    qtyMap: {},
    cartCount: 0
  },

  onShow() {
    this.syncCart()
    this.bootstrap()
  },

  async bootstrap() {
    try {
      const categories = await api.get('/api/categories', {}, false)
      const activeId = categories.length ? categories[0].id : null
      this.setData({ categories, activeId })
      if (activeId) await this.loadDishes(activeId)
    } catch (e) {
      wx.showToast({ title: e.message || '加载失败', icon: 'none' })
    }
  },

  syncCart() {
    const list = app.cartList()
    const qtyMap = {}
    list.forEach((x) => {
      qtyMap[x.dishId] = x.qty
    })
    this.setData({ qtyMap, cartCount: app.cartCount() })
  },

  async loadDishes(categoryId) {
    const dishes = await api.get('/api/dishes', { categoryId }, false)
    const withTags = dishes.map((d) => ({
      ...d,
      tagList: splitTags(d.nutritionTags),
      imageSrc: getDishImage(d)
    }))
    this.setData({ dishes: withTags })
  },

  async onCat(e) {
    const id = e.currentTarget.dataset.id
    this.setData({ activeId: id })
    await this.loadDishes(id)
  },

  onStep(e) {
    const id = Number(e.currentTarget.dataset.id)
    const dish = (this.data.dishes || []).find((d) => d.id === id)
    if (!dish) return
    const qty = e.detail
    app.setCartQty(dish, qty)
    this.syncCart()
  },

  onImageError(e) {
    const index = Number(e.currentTarget.dataset.index)
    if (Number.isNaN(index)) return
    this.setData({
      [`dishes[${index}].imageSrc`]: ''
    })
  }
})
