Page({
  data: {
    banners: [
      { id: 1, image: '/assets/dishes/banner-1.jpg', title: '营养搭配推荐' },
      { id: 2, image: '/assets/dishes/banner-2.jpg', title: '本周人气菜品' },
      { id: 3, image: '/assets/dishes/banner-3.jpg', title: '午餐提前下单' }
    ],
    currentBanner: 0
  },

  onShow() {},

  onBannerChange(e) {
    this.setData({ currentBanner: e.detail.current || 0 })
  },

  onBannerError(e) {
    const index = Number(e.currentTarget.dataset.index)
    if (Number.isNaN(index)) return
    this.setData({
      [`banners[${index}].image`]: '/assets/dishes/default.jpg'
    })
  }
})
