const api = require('../../request/votes')
const { pollCard, detailPath } = require('../../utils/votes')

Page({
  data: { heading: '', items: [], hasMore: false, loading: true, error: '', signInRequired: false },

  onLoad(query) {
    this.scope = query.scope === 'voted' ? 'voted' : 'mine'
    const heading = this.scope === 'voted' ? '我参与的投票' : '我发起的投票'
    this.setData({ heading })
    wx.setNavigationBarTitle({ title: heading })
  },

  onShow() {
    this.load()
  },

  onPullDownRefresh() {
    this.load().finally(() => wx.stopPullDownRefresh())
  },

  async load(append = false) {
    const run = (this.run || 0) + 1
    this.run = run
    const items = this.data.items
    const before = append && items.length ? '&before=' + items[items.length - 1].id : ''
    this.setData({ loading: true, error: '', signInRequired: false })
    try {
      const result = await api.request('/votes?scope=' + this.scope + before)
      if (run === this.run) this.setData({ items: (append ? items : []).concat(result.items.map(pollCard)), hasMore: result.hasMore })
    } catch (error) {
      if (run === this.run) {
        this.setData({ error: error.message, signInRequired: error.code === 'SIGN_IN' })
        if (error.code === 'SIGN_IN') this.setData({ items: [], hasMore: false })
      }
    } finally {
      if (run === this.run) this.setData({ loading: false })
    }
  },

  retry() {
    this.load()
  },

  signIn() {
    api.signIn()
  },

  loadMore() {
    if (!this.data.loading) this.load(true)
  },

  openPoll(event) {
    wx.navigateTo({ url: detailPath(event.currentTarget.dataset.id) })
  }
})
