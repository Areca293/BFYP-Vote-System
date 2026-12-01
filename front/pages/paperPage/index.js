const api = require('../../request/votes')
const { pollCard, detailPath } = require('../../utils/votes')

Page({
  data: {
    filters: [
      { id: 'all', text: '全部' },
      { id: 'open', text: '进行中' },
      { id: 'closed', text: '已结束' }
    ],
    filter: 'all',
    items: [],
    notices: [],
    loading: true,
    moreLoading: false,
    hasMore: false,
    error: ''
  },

  onShow() {
    this.load()
    api.request('/notices').then(notices => this.setData({ notices })).catch(() => {})
  },

  onPullDownRefresh() {
    this.load().finally(() => wx.stopPullDownRefresh())
  },

  filterBy(event) {
    const filter = event.currentTarget.dataset.filter
    if (filter === this.data.filter) return
    this.setData({ filter, items: [], hasMore: false })
    this.load()
  },

  async load(append = false) {
    const run = (this.run || 0) + 1
    this.run = run
    const { items, filter } = this.data
    const before = append && items.length ? '&before=' + items[items.length - 1].id : ''
    this.setData({ loading: !append && !items.length, moreLoading: append, error: '' })
    try {
      const result = await api.request('/votes?filter=' + filter + before)
      if (run !== this.run) return
      this.setData({ items: (append ? items : []).concat(result.items.map(pollCard)), hasMore: result.hasMore })
    } catch (error) {
      if (run === this.run) this.setData({ error: error.message })
    } finally {
      if (run === this.run) this.setData({ loading: false, moreLoading: false })
    }
  },

  retry() {
    this.load()
  },

  loadMore() {
    if (!this.data.moreLoading) this.load(true)
  },

  openPoll(event) {
    wx.navigateTo({ url: detailPath(event.currentTarget.dataset.id) })
  },

  createPoll() {
    wx.navigateTo({ url: '/pages/editor/index' })
  }
})
