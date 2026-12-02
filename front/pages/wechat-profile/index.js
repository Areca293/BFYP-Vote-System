const api = require('../../request/votes')

Page({
  data: { first: false, ready: false, busy: false, saving: false, nickname: '', avatar: '', error: '' },

  onLoad(query = {}) {
    this.setData({ first: query.first === '1' })
    return this.loadProfile()
  },

  async loadProfile() {
    this.setData({ busy: true, error: '' })
    try {
      const member = await api.request('/members/me')
      if (!member.wechatLinked) {
        this.setData({ error: '请先使用微信登录' })
        return
      }
      this.setData({ nickname: member.nickname || '', ready: true })
      if (member.avatarVersion) this.loadAvatar()
    } catch (error) {
      this.setData({ error: error.message })
    } finally {
      this.setData({ busy: false })
    }
  },

  async loadAvatar() {
    try {
      const avatar = await api.downloadWechatAvatar()
      if (!this.pendingAvatar) this.setData({ avatar })
    } catch (error) {
      // The nickname can still be edited if the existing avatar cannot be loaded.
    }
  },

  chooseAvatar(event) {
    if (this.data.saving || !event.detail.avatarUrl) return
    this.pendingAvatar = event.detail.avatarUrl
    this.setData({ avatar: this.pendingAvatar, error: '' })
  },

  async save(event) {
    const current = api.session()
    if (!this.data.ready || this.data.saving || !current) return
    const nickname = event.detail.value.nickname.trim()
    this.setData({ saving: true, error: '', nickname })
    try {
      const member = await api.updateWechatProfile(nickname, this.pendingAvatar)
      const active = api.session()
      if (active && active.token === current.token) {
        api.saveSession(Object.assign({}, current, { member }))
        wx.showToast({ title: '资料已保存', icon: 'success' })
      }
      this.leave()
    } catch (error) {
      this.setData({ error: error.message })
    } finally {
      this.setData({ saving: false })
    }
  },

  skip() {
    if (!this.data.saving) this.leave()
  },

  leave() {
    if (getCurrentPages().length > 1) wx.navigateBack()
    else wx.switchTab({ url: '/pages/user/index' })
  }
})
