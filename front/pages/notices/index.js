const api = require('../../request/votes')
const { formatDate } = require('../../utils/votes')

Page({
  data: { notices: [], loading: true, error: '' },

  onLoad() {
    this.load()
  },

  onPullDownRefresh() {
    this.load().finally(() => wx.stopPullDownRefresh())
  },

  async load() {
    if (this.inFlight) return
    this.inFlight = true
    this.setData({ loading: true, error: '' })
    try {
      const notices = await api.request('/notices')
      this.setData({ notices: notices.map(notice => Object.assign({}, notice, { date: formatDate(notice.createdAt) })) })
    } catch (error) {
      this.setData({ error: error.message })
    } finally {
      this.setData({ loading: false })
      this.inFlight = false
    }
  }
})
