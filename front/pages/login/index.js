const api = require('../../request/votes')

Page({
  data: { name: '', password: '', register: false, error: '', busy: false, working: '', localError: false },

  input(event) {
    this.setData({ [event.currentTarget.dataset.field]: event.detail.value, error: '' })
  },

  changeMode() {
    this.setData({ register: !this.data.register, password: '', error: '' })
  },

  async wechatLogin() {
    if (this.data.busy) return
    this.setData({ busy: true, working: 'wechat', error: '', localError: false })
    try {
      const code = await new Promise((resolve, reject) => wx.login({
        success: result => result.code ? resolve(result.code) : reject(new Error('未获得微信登录凭证，请重试')),
        fail: () => reject(new Error('微信登录调用失败，请重试'))
      }))
      const session = await api.request('/members/wechat', 'POST', { code })
      this.finish(session, '微信登录成功')
    } catch (error) {
      this.setData({ error: error.message })
    } finally {
      this.setData({ busy: false, working: '' })
    }
  },

  async submit() {
    if (this.data.busy) return
    const name = this.data.name.trim()
    const { password, register } = this.data
    if (!name || !password) {
      this.setData({ error: '请输入用户名和密码', localError: true })
      return
    }
    if (register && (name.length < 2 || name.length > 32 || password.length < 8)) {
      this.setData({ error: '用户名须为 2–32 字，密码至少 8 字符', localError: true })
      return
    }
    this.setData({ busy: true, working: 'local', error: '', localError: true })
    try {
      const session = await api.request(register ? '/members/register' : '/members/login', 'POST', { name, password })
      this.finish(session, register ? '账号已创建' : '已登录')
    } catch (error) {
      this.setData({ error: error.message })
    } finally {
      this.setData({ busy: false, working: '' })
    }
  },

  finish(session, message) {
    api.saveSession(session)
    this.setData({ password: '' })
    wx.showToast({ title: message, icon: 'success' })
    const member = session.member
    if (member.wechatLinked && !member.nickname && !member.avatarVersion) {
      wx.redirectTo({ url: '/pages/wechat-profile/index?first=1' })
    } else if (getCurrentPages().length > 1) wx.navigateBack()
    else wx.switchTab({ url: '/pages/user/index' })
  }
})
