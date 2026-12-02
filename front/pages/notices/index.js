const api = require('../../request/votes')
const { formatDate } = require('../../utils/votes')

Page({
  data: { notices: [], loading: true, error: '', noticeId: 0, detail: null },

  onLoad(query) {
    const id = Number(query.id)
    if (Number.isInteger(id) && id > 0) this.setData({ noticeId: id })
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
      const { noticeId } = this.data
      if (noticeId) {
        const notice = await api.request('/notices/' + noticeId)
        this.setData({ detail: Object.assign({}, notice, { date: formatDate(notice.createdAt) }) })
      } else {
        const notices = await api.request('/notices')
        this.setData({ notices: notices.map(notice => Object.assign({}, notice, { date: formatDate(notice.createdAt) })) })
      }
    } catch (error) {
      this.setData({ error: error.message })
    } finally {
      this.setData({ loading: false })
      this.inFlight = false
    }
  }
})
