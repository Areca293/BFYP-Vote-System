const api = require('../../request/votes')
const { visibility, dateParts, timestamp, draftErrors, uuid, detailPath } = require('../../utils/votes')

Page({
  data: {
    title: '', description: '', options: [], maximum: 1, multi: false, limits: [], anonymous: false,
    visibility, visibilityIndex: 0, scheduled: false, starts: {}, ends: {}, today: '',
    loading: false, busy: false, ready: true, error: '', loadError: ''
  },

  onLoad(query) {
    this.id = query.id || ''
    this.draftKey = uuid()
    const today = dateParts(Date.now()).date
    this.setData({
      today,
      starts: dateParts(Date.now() + 60 * 60 * 1000),
      ends: dateParts(Date.now() + 24 * 60 * 60 * 1000),
      options: [this.option(''), this.option('')],
      limits: [2],
      ready: !this.id
    })
    if (this.id) this.loadDraft()
  },

  option(text) {
    this.optionCounter = (this.optionCounter || 0) + 1
    return { key: this.optionCounter, text }
  },

  async loadDraft() {
    this.setData({ loading: true, loadError: '', ready: false })
    try {
      const current = await api.request('/votes/' + this.id)
      if (!current.manage || current.poll.state !== 'DRAFT') {
        this.setData({ loadError: '只有管理者可以编辑未发布的草稿' })
        return
      }
      const options = current.options.map(item => this.option(item.text))
      this.setData({
        title: current.poll.title,
        description: current.description || '',
        options,
        limits: options.slice(1).map((_, index) => index + 2),
        multi: current.poll.maxChoices > 1,
        maximum: current.poll.maxChoices,
        anonymous: current.poll.anonymous,
        visibilityIndex: visibility.findIndex(item => item.id === current.visibility),
        scheduled: Boolean(current.poll.startsAt),
        starts: current.poll.startsAt ? dateParts(current.poll.startsAt) : this.data.starts,
        ends: dateParts(current.poll.endsAt),
        ready: true
      })
    } catch (error) {
      this.setData({ loadError: error.message })
    } finally {
      this.setData({ loading: false })
    }
  },

  textInput(event) {
    const field = event.currentTarget.dataset.field
    this.setData({ [field]: event.detail.value, error: '' })
  },

  editOption(event) {
    const index = event.currentTarget.dataset.index
    this.setData({ [`options[${index}].text`]: event.detail.value, error: '' })
  },

  addOption() {
    if (this.data.options.length < 20) this.setOptions(this.data.options.concat(this.option('')))
  },

  removeOption(event) {
    const index = Number(event.currentTarget.dataset.index)
    if (this.data.options.length > 2) this.setOptions(this.data.options.filter((_, position) => position !== index))
  },

  setOptions(options) {
    this.setData({
      options,
      limits: options.slice(1).map((_, index) => index + 2),
      maximum: Math.min(options.length, this.data.maximum),
      error: ''
    })
  },

  chooseMode(event) {
    const multi = event.currentTarget.dataset.mode === 'multi'
    this.setData({ multi, maximum: multi ? Math.max(this.data.maximum, 2) : 1, error: '' })
  },

  chooseLimit(event) {
    this.setData({ maximum: this.data.limits[Number(event.detail.value)], error: '' })
  },

  chooseVisibility(event) {
    this.setData({ visibilityIndex: Number(event.detail.value), error: '' })
  },

  toggle(event) {
    this.setData({ [event.currentTarget.dataset.field]: event.detail.value, error: '' })
  },

  pickDateTime(event) {
    this.setData({ [event.currentTarget.dataset.field]: event.detail.value, error: '' })
  },

  async save() {
    if (this.data.busy || !this.data.ready) return
    const { title, description, options, anonymous, maximum, visibilityIndex, scheduled, starts, ends } = this.data
    const body = {
      draftKey: this.draftKey,
      title,
      description,
      options: options.map(item => item.text),
      maxChoices: maximum,
      anonymous,
      visibility: visibility[visibilityIndex].id,
      startsAt: scheduled ? timestamp(starts.date, starts.time) : null,
      endsAt: timestamp(ends.date, ends.time)
    }
    const error = draftErrors(body)
    if (error) {
      this.setData({ error })
      return
    }
    if (!api.session()) {
      api.signIn()
      return
    }
    this.setData({ busy: true, error: '' })
    try {
      const result = await api.request(this.id ? '/votes/' + this.id : '/votes', this.id ? 'PUT' : 'POST', body)
      this.id = String(result.poll.id)
      const previous = getCurrentPages().slice(-2)[0]
      if (previous && previous.route === 'pages/vote/index' && previous.id === this.id) wx.navigateBack()
      else wx.redirectTo({ url: detailPath(this.id) })
    } catch (error) {
      this.setData({ error: error.message })
      if (error.code === 'SIGN_IN') api.signIn()
    } finally {
      this.setData({ busy: false })
    }
  }
})
