const api = require('./utils/api')

App({
  globalData: {
    cartMap: {},
    user: null,
    token: null
  },

  _loginPromise: null,

  onLaunch() {
    this._loginPromise = this.doWxLogin()
  },

  /** 重新用当前微信 code 登录（个人中心里调用） */
  wxLogin() {
    this._loginPromise = this.doWxLogin()
    return this._loginPromise
  },

  doWxLogin() {
    return new Promise((resolve, reject) => {
      wx.login({
        success: async (res) => {
          if (!res.code) {
            reject(new Error('未获取到微信 code'))
            return
          }
          try {
            const login = await api.post('/api/auth/login', { code: res.code }, false)
            const token = login.token != null ? String(login.token) : ''
            wx.setStorageSync('token', token)
            wx.setStorageSync('user', login.user)
            this.globalData.token = token
            this.globalData.user = login.user
            resolve(login)
          } catch (e) {
            reject(e)
          }
        },
        fail: (err) => reject(new Error(err.errMsg || 'wx.login 失败'))
      })
    })
  },

  /**
   * 需要带 token 的请求前调用，避免启动后立刻下单/支付出现 401。
   */
  async ensureSession() {
    if (wx.getStorageSync('token')) return
    try {
      await (this._loginPromise || this.wxLogin())
    } catch (e) {
      this._loginPromise = this.doWxLogin()
      await this._loginPromise
    }
    if (!wx.getStorageSync('token')) {
      throw new Error('未登录：请确认后端已启动，或稍后重试')
    }
  },

  staffLogin() {
    return api.post('/api/auth/login', { code: 'dev-staff' }, false).then((login) => {
      const token = login.token != null ? String(login.token) : ''
      wx.setStorageSync('token', token)
      wx.setStorageSync('user', login.user)
      this.globalData.token = token
      this.globalData.user = login.user
      return login.user
    })
  },

  cartList() {
    const m = this.globalData.cartMap
    return Object.keys(m)
      .map((id) => m[id])
      .filter((x) => x && x.qty > 0)
  },

  setCartQty(dish, qty) {
    const id = String(dish.id)
    if (!qty || qty <= 0) {
      delete this.globalData.cartMap[id]
    } else {
      this.globalData.cartMap[id] = {
        dishId: dish.id,
        name: dish.name,
        price: dish.price,
        qty
      }
    }
  },

  cartCount() {
    return this.cartList().reduce((a, b) => a + b.qty, 0)
  }
})
