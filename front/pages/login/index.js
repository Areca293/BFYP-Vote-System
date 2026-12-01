const api = require('../../request/votes')

Page({
  data: { name: '', password: '', register: false, error: '', busy: false },

  input(event) {
    this.setData({ [event.currentTarget.dataset.field]: event.detail.value, error: '' })
  },

  changeMode() {
    this.setData({ register: !this.data.register, password: '', error: '' })
  },

  async submit() {
    if (this.data.busy) return
    const name = this.data.name.trim()
    const { password, register } = this.data
    if (!name || !password) {
      this.setData({ error: '请输入用户名和密码' })
      return
    }
    if (register && (name.length < 2 || name.length > 32 || password.length < 8)) {
      this.setData({ error: '用户名须为 2–32 字，密码至少 8 字符' })
      return
    }
    this.setData({ busy: true, error: '' })
    try {
      const session = await api.request(register ? '/members/register' : '/members/login', 'POST', { name, password })
      api.saveSession(session)
      this.setData({ password: '' })
      wx.showToast({ title: register ? '账号已创建' : '已登录', icon: 'success' })
      if (getCurrentPages().length > 1) wx.navigateBack()
      else wx.switchTab({ url: '/pages/user/index' })
    } catch (error) {
      this.setData({ error: error.message })
    } finally {
      this.setData({ busy: false })
    }
  }
})
