const config = require('./vote-config')
const SESSION = 'bfyp.member.v1'

function session() {
  return wx.getStorageSync(SESSION) || null
}

function saveSession(value) {
  wx.setStorageSync(SESSION, value)
}

function forgetSession() {
  wx.removeStorageSync(SESSION)
}

function request(path, method = 'GET', data) {
  const account = session()
  const device = typeof wx.getDeviceInfo === 'function' ? wx.getDeviceInfo() : wx.getSystemInfoSync()
  const simulated = device.platform === 'devtools'
  const base = simulated ? config.developmentUrl : config.httpsUrl
  return new Promise((resolve, reject) => {
    if (!base) {
      reject({ code: 'UNCONFIGURED', message: '请配置真机的 HTTPS 服务地址' })
      return
    }
    const header = { 'content-type': 'application/json' }
    if (account) header.Authorization = 'Bearer ' + account.token
    wx.request({
      url: base + '/api' + path,
      method,
      data,
      header,
      timeout: 10000,
      success({ statusCode, data: result }) {
        if (statusCode < 200 || statusCode >= 300 || !result || typeof result.code !== 'string') {
          reject({ code: 'NETWORK', message: '服务暂时不可用，请重试' })
        } else if (result.code !== '0') {
          if (result.code === 'SIGN_IN' && account && session() && session().token === account.token) forgetSession()
          reject({ code: result.code, message: result.msg || '操作失败，请重试' })
        } else {
          resolve(result.data)
        }
      },
      fail() {
        reject({ code: 'NETWORK', message: '连接失败，请检查网络后重试' })
      }
    })
  })
}

function signIn() {
  wx.navigateTo({ url: '/pages/login/index' })
}

module.exports = { request, session, saveSession, forgetSession, signIn }
