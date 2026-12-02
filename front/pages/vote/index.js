const api = require('../../request/votes')
const { visibility, formatDate, pollCard, shareCard } = require('../../utils/votes')

Page({
  data: { detail: null, options: [], selected: [], loading: true, busy: false, error: '', actionError: '', signedIn: false },

  onLoad(query) {
    this.id = /^[1-9]\d{0,9}$/.test(query.id || '') ? query.id : ''
    wx.hideShareMenu()
  },

  onShow() {
    this.load()
  },

  onPullDownRefresh() {
    this.load().finally(() => wx.stopPullDownRefresh())
  },

  async load() {
    if (!this.id) {
      this.setData({ loading: false, error: '投票链接无效' })
      return
    }
    const run = (this.run || 0) + 1
    this.run = run
    const account = api.session()
    this.setData({ loading: !this.data.detail, error: '', signedIn: Boolean(account) })
    try {
      const detail = await api.request('/votes/' + this.id)
      if (run !== this.run) return
      const current = api.session()
      if (!detail.memberAuthenticated && account && current && account.token === current.token) api.forgetSession()
      this.render(detail)
    } catch (error) {
      if (run === this.run) {
        this.setData({ error: error.message })
        if (error.code === 'POLL_NOT_FOUND') {
          wx.hideShareMenu()
          this.setData({ detail: null, selected: [], options: [] })
        }
      }
    } finally {
      if (run === this.run) this.setData({ loading: false })
    }
  },

  retry() {
    this.load()
  },

  render(detail) {
    const poll = pollCard(detail.poll)
    const previous = this.data.detail && this.data.detail.poll.id === poll.id ? this.data.selected : []
    const selected = detail.selected.length ? detail.selected
      : detail.canVote ? previous.filter(id => detail.options.some(option => option.id === id)) : []
    const leaders = detail.options.filter(option => option.leading)
    const rule = visibility.find(item => item.id === detail.visibility)
    this.setData({
      detail: Object.assign({}, detail, {
        poll,
        ends: formatDate(poll.endsAt),
        begins: formatDate(poll.startsAt),
        ruleLabel: rule.label,
        ruleNote: rule.note,
        resultLine: detail.selections === 0 ? '暂无有效选票'
          : leaders.length > 1 ? '最高票并列' : '',
        voterNote: detail.voters && detail.voters.join('、')
      }),
      selected,
      options: this.markOptions(detail.options, selected),
      signedIn: Boolean(api.session()),
      error: '',
      actionError: ''
    })
    if (poll.state === 'DRAFT') wx.hideShareMenu()
    else wx.showShareMenu({ menus: ['shareAppMessage'] })
  },

  markOptions(options, selected) {
    return options.map(option => Object.assign({}, option, { chosen: selected.includes(option.id) }))
  },

  choose(event) {
    const { detail, selected, busy } = this.data
    if (!detail.canVote || busy) return
    const id = Number(event.currentTarget.dataset.id)
    const maximum = detail.poll.maxChoices
    let next
    if (selected.includes(id)) next = selected.filter(option => option !== id)
    else if (maximum === 1) next = [id]
    else if (selected.length >= maximum) {
      this.setData({ actionError: `最多可选 ${maximum} 项` })
      return
    } else next = selected.concat(id)
    this.setData({ selected: next, options: this.markOptions(detail.options, next), actionError: '' })
  },

  signIn() {
    api.signIn()
  },

  submit() {
    if (!this.data.detail.canVote || !this.data.selected.length) return
    return this.act('ballots', { optionIds: this.data.selected }, '已提交投票')
  },

  publish() {
    return this.act('publish', {}, '投票已发布')
  },

  close() {
    wx.showModal({
      title: '提前结束投票？',
      content: '结束后停止接受新的投票，已收到的选票会保留。',
      confirmText: '结束投票',
      confirmColor: '#94234f',
      success: ({ confirm }) => {
        if (confirm) this.act('close', {}, '投票已结束')
      }
    })
  },

  edit() {
    wx.navigateTo({ url: '/pages/editor/index?id=' + this.id })
  },

  async act(action, data, success) {
    if (this.data.busy) return
    ++this.run
    this.setData({ busy: true, actionError: '', loading: false })
    try {
      this.render(await api.request('/votes/' + this.id + '/' + action, 'POST', data))
      wx.showToast({ title: success, icon: 'success' })
    } catch (error) {
      if (['POLL_NOT_OPEN', 'ALREADY_VOTED', 'SIGN_IN'].includes(error.code)) await this.load()
      this.setData({ actionError: error.message, signedIn: Boolean(api.session()) })
    } finally {
      this.setData({ busy: false })
    }
  },

  onShareAppMessage() {
    return shareCard(this.data.detail)
  }
})
