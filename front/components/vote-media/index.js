const api = require('../../request/votes')

Component({
  properties: {
    asset: { type: Object, value: null },
    privateMedia: { type: Boolean, value: false }
  },
  data: { src: '', error: '' },

  observers: {
    'asset, privateMedia': function (asset, privateMedia) {
      this.load(asset, privateMedia)
    }
  },

  lifetimes: {
    detached() { this.loadId = (this.loadId || 0) + 1 }
  },

  methods: {
    async load(asset, privateMedia) {
      const run = (this.loadId || 0) + 1
      this.loadId = run
      this.setData({ src: '', error: '' })
      if (!asset) return
      try {
        const src = asset.localSrc || (privateMedia ? await api.downloadMedia(asset.id) : api.mediaUrl(asset.id))
        if (run === this.loadId) this.setData({ src })
      } catch (error) {
        if (run === this.loadId) this.setData({ error: error.message })
      }
    },
    retry() {
      this.load(this.data.asset, this.data.privateMedia)
    },
    showImage() {
      if (this.data.src) wx.previewImage({ urls: [this.data.src] })
    },
    displayError() {
      this.setData({ src: '', error: '媒体加载失败，请重试' })
    }
  }
})
