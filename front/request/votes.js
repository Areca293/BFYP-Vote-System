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

function baseUrl() {
  const device = typeof wx.getDeviceInfo === 'function' ? wx.getDeviceInfo() : wx.getSystemInfoSync()
  return device.platform === 'devtools' ? config.developmentUrl : config.httpsUrl
}

function headers(account) {
  return account ? { Authorization: 'Bearer ' + account.token } : {}
}

function unwrap(status, result, account, resolve, reject) {
  if (status < 200 || status >= 300 || !result || typeof result.code !== 'string') {
    reject({ code: 'NETWORK', message: '服务暂时不可用，请重试' })
  } else if (result.code !== '0') {
    if (result.code === 'SIGN_IN' && account && session() && session().token === account.token) forgetSession()
    reject({ code: result.code, message: result.msg || '操作失败，请重试' })
  } else {
    resolve(result.data)
  }
}

function call(path, run) {
  return new Promise((resolve, reject) => {
    const base = baseUrl()
    if (!base) {
      reject({ code: 'UNCONFIGURED', message: '请配置真机的 HTTPS 服务地址' })
      return
    }
    run(base + '/api' + path, session(), resolve, reject)
  })
}

function request(path, method = 'GET', data) {
  return call(path, (url, account, resolve, reject) => {
    wx.request({
      url,
      method,
      data,
      header: Object.assign({ 'content-type': 'application/json' }, headers(account)),
      timeout: 10000,
      success({ statusCode, data: result }) {
        unwrap(statusCode, result, account, resolve, reject)
      },
      fail() {
        reject({ code: 'NETWORK', message: '连接失败，请检查网络后重试' })
      }
    })
  })
}

function upload(path, filePath, fields, progress) {
  return call(path, (url, account, resolve, reject) => {
    const task = wx.uploadFile({
      url,
      filePath,
      name: 'file',
      formData: fields,
      header: headers(account),
      timeout: 120000,
      success({ statusCode, data }) {
        let result
        try {
          result = JSON.parse(data)
        } catch (error) {
          reject({ code: 'UPLOAD_FAILED', message: '上传失败，请检查文件大小和网络' })
          return
        }
        unwrap(statusCode, result, account, resolve, reject)
      },
      fail() {
        reject({ code: 'NETWORK', message: '上传失败，请检查网络后重试' })
      }
    })
    if (progress) task.onProgressUpdate(({ progress: value }) => progress(value))
  })
}

function uploadMedia(filePath, progress) {
  return upload('/vote-media', filePath, {}, progress)
}

function updateWechatProfile(nickname, avatarPath) {
  const path = '/members/wechat/profile'
  return avatarPath ? upload(path, avatarPath, { nickname }) : request(path, 'POST', { nickname })
}

function mediaUrl(id) {
  const base = baseUrl()
  return base ? base + '/api/vote-media/' + encodeURIComponent(id) : ''
}

function download(path) {
  return call(path, (url, account, resolve, reject) => {
    wx.downloadFile({
      url,
      header: headers(account),
      timeout: 120000,
      success({ statusCode, tempFilePath }) {
        if (statusCode === 200) resolve(tempFilePath)
        else reject(new Error('媒体暂时无法预览'))
      },
      fail() {
        reject(new Error('媒体加载失败'))
      }
    })
  })
}

function downloadMedia(id) {
  return download('/vote-media/' + encodeURIComponent(id))
}

function downloadWechatAvatar() {
  return download('/members/wechat/avatar')
}

function signIn() {
  wx.navigateTo({ url: '/pages/login/index' })
}

module.exports = {
  request, session, saveSession, forgetSession, signIn, uploadMedia, mediaUrl, downloadMedia,
  updateWechatProfile, downloadWechatAvatar
}
