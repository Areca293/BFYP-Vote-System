const api = require('../../request/votes')

Page({
  data: { member: null, busy: false, error: '' },

  onShow() {
    this.refresh()
  },

  async refresh() {
    const current = api.session()
    this.setData({ member: current ? current.member : null, error: '', busy: Boolean(current) })
    if (!current) return
    try {
      this.setData({ member: await api.request('/members/me') })
    } catch (error) {
      if (error.code === 'SIGN_IN') this.setData({ member: null })
      else this.setData({ error: error.message })
    } finally {
      this.setData({ busy: false })
    }
  },

  signIn() {
    api.signIn()
  },

  openHistory(event) {
    if (!api.session()) {
      api.signIn()
      return
    }
    wx.navigateTo({ url: '/pages/mine/index?scope=' + event.currentTarget.dataset.scope })
  },

  async logout() {
    if (this.data.busy) return
    this.setData({ busy: true, error: '' })
    try {
      await api.request('/members/logout', 'POST', {})
      api.forgetSession()
      this.setData({ member: null })
      wx.showToast({ title: '已退出', icon: 'success' })
    } catch (error) {
      this.setData({ error: error.message })
    } finally {
      this.setData({ busy: false })
    }
  }
})
