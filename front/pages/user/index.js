const api = require('../../request/votes')

Page({
  data: { member: null, avatar: '', busy: false, error: '' },

  onShow() {
    this.refresh()
  },

  async refresh() {
    const current = api.session()
    const refresh = (this.refreshId || 0) + 1
    this.refreshId = refresh
    const member = current ? current.member : null
    if (!member || !this.data.member || this.data.member.id !== member.id) {
      this.avatarKey = ''
      this.setData({ avatar: '' })
    }
    this.setData({ member, error: '', busy: Boolean(current) })
    if (!current) return
    try {
      const updated = await api.request('/members/me')
      if (this.refreshId !== refresh) return
      this.setData({ member: updated })
      this.loadAvatar(updated, refresh)
    } catch (error) {
      if (this.refreshId !== refresh) return
      if (error.code === 'SIGN_IN') {
        this.avatarKey = ''
        this.setData({ member: null, avatar: '' })
      } else this.setData({ error: error.message })
    } finally {
      if (this.refreshId === refresh) this.setData({ busy: false })
    }
  },

  async loadAvatar(member, refresh) {
    const key = member.avatarVersion ? member.id + ':' + member.avatarVersion : ''
    if (this.avatarKey === key) return
    this.avatarKey = ''
    this.setData({ avatar: '' })
    if (!key) return
    try {
      const avatar = await api.downloadWechatAvatar()
      if (this.refreshId !== refresh) return
      this.avatarKey = key
      this.setData({ avatar })
    } catch (error) {
      // Keep the account usable if the optional avatar is unavailable.
    }
  },

  editWechatProfile() {
    wx.navigateTo({ url: '/pages/wechat-profile/index' })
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
      this.refreshId = (this.refreshId || 0) + 1
      this.avatarKey = ''
      this.setData({ member: null, avatar: '' })
      wx.showToast({ title: '已退出', icon: 'success' })
    } catch (error) {
      if (error.code === 'SIGN_IN') this.refresh()
      else this.setData({ error: error.message })
    } finally {
      this.setData({ busy: false })
    }
  }
})
