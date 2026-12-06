const { BASE_URL } = require('./config')



function buildQuery(params) {

  if (!params) return ''

  const parts = Object.keys(params)

    .filter((k) => params[k] !== undefined && params[k] !== null && params[k] !== '')

    .map((k) => `${encodeURIComponent(k)}=${encodeURIComponent(params[k])}`)

  return parts.length ? `?${parts.join('&')}` : ''

}



function isNetworkFail(err) {

  if (!err) return true

  const s = `${err.errMsg || err.message || err}`

  return /fail|timeout|abort|connection refused|ECONNREFUSED|无法连接|域名/i.test(s)

}



function request({ url, method = 'GET', data, needAuth = true }) {

  return new Promise((resolve, reject) => {

    const header = { 'content-type': 'application/json' }

    if (needAuth) {
      const token = wx.getStorageSync('token')
      if (!token) {
        reject(new Error('未登录：请稍候再试，或返回首页等待加载完成'))
        return
      }
      header.Authorization = `Bearer ${token}`
    }

    wx.request({

      url: BASE_URL + url,

      method,

      data: method === 'GET' ? undefined : data,

      header,

      success(res) {

        const body = res.data

        if (typeof body !== 'object' || body === null) {

          reject(

            new Error(

              `接口返回不是 JSON（HTTP ${res.statusCode}）。请确认已启动后端，地址为 ${BASE_URL}`

            )

          )

          return

        }

        const okHttp = res.statusCode >= 200 && res.statusCode < 300

        if (okHttp && body.code === 0) {

          resolve(body.data)

          return

        }

        const msg =

          body.message || body.error || `请求失败 HTTP ${res.statusCode}`

        reject(new Error(msg))

      },

      fail(err) {

        if (isNetworkFail(err)) {

          reject(

            new Error(

              `连不上后端 ${BASE_URL}。请：1）确认已在电脑运行 Spring Boot；2）真机预览时把 utils/config.js 改成电脑局域网 IP（不要用 127.0.0.1）；3）开发者工具里已关闭域名校验。原始错误：${err.errMsg || err.message || err}`

            )

          )

          return

        }

        reject(new Error(err.errMsg || err.message || '网络请求失败'))

      }

    })

  })

}



module.exports = {

  BASE_URL,

  get(url, params, needAuth) {

    return request({ url: url + buildQuery(params), method: 'GET', needAuth })

  },

  post(url, data, needAuth) {

    return request({ url, method: 'POST', data, needAuth })

  },

  put(url, data, needAuth) {

    return request({ url, method: 'PUT', data, needAuth })

  }

}
