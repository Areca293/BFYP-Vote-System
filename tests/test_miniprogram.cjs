const assert = require('node:assert/strict')
const test = require('node:test')
const { randomUUID } = require('node:crypto')
const { visibility, draftErrors, detailPath, dateParts, timestamp } = require('../front/utils/votes')

const base = process.env.BFYP_TEST_URL || 'http://127.0.0.1:18888'
const storage = new Map()
const pageStack = []
let navigation
let toast
let dropNext = false
let dropReceipt = false
let shareEnabled = false

global.getCurrentPages = () => pageStack
global.wx = {
  getDeviceInfo: () => ({ platform: 'devtools' }),
  getSystemInfoSync: () => ({ platform: 'devtools' }),
  getStorageSync: key => storage.get(key),
  setStorageSync: (key, value) => storage.set(key, value),
  removeStorageSync: key => storage.delete(key),
  navigateTo: ({ url }) => { navigation = url },
  redirectTo: ({ url }) => { navigation = url },
  switchTab: ({ url }) => { navigation = url },
  navigateBack: () => { navigation = 'back' },
  hideShareMenu: () => { shareEnabled = false },
  showShareMenu: () => { shareEnabled = true },
  showToast: ({ title }) => { toast = title },
  setNavigationBarTitle() {},
  request({ url, method, data, header, success, fail }) {
    if (dropNext) {
      dropNext = false
      fail()
      return
    }
    const route = new URL(url)
    fetch(base + route.pathname + route.search, {
      method,
      headers: header,
      body: method !== 'GET' && data !== undefined ? JSON.stringify(data) : undefined
    }).then(async res => {
      const body = await res.json()
      if (dropReceipt && route.pathname.endsWith('/ballots')) {
        dropReceipt = false
        fail()
      } else success({ statusCode: res.status, data: body })
    }).catch(fail)
  }
}

const tinyPng = Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jR1sAAAAASUVORK5CYII=', 'base64')

wx.chooseMedia = ({ success }) => success({ tempFiles: [{ tempFilePath: 'wx-tmp/test.png' }] })
wx.uploadFile = ({ url, name, filePath, formData, header, success, fail }) => {
  assert.equal(filePath, 'wx-tmp/test.png')
  const route = new URL(url)
  const form = new FormData()
  for (const [field, value] of Object.entries(formData || {})) form.append(field, value)
  form.append(name, new Blob([tinyPng], { type: 'image/png' }), 'test.png')
  fetch(base + route.pathname, { method: 'POST', headers: header, body: form })
    .then(async response => success({ statusCode: response.status, data: await response.text() })).catch(fail)
  return { onProgressUpdate: progress => progress({ progress: 50 }) }
}

wx.downloadFile = ({ url, header, success, fail }) => {
  const route = new URL(url)
  fetch(base + route.pathname, { headers: header })
    .then(res => success({ statusCode: res.status, tempFilePath: 'wx-tmp/download.png' })).catch(fail)
}

function page(name) {
  let definition
  global.Page = config => { definition = config }
  const filename = require.resolve('../front/pages/' + name + '/index.js')
  delete require.cache[filename]
  require(filename)
  return Object.assign({}, definition, {
    route: 'pages/' + name + '/index',
    data: structuredClone(definition.data),
    setData(changes) {
      for (const [path, value] of Object.entries(changes)) {
        const parts = path.replace(/\[(\d+)\]/g, '.$1').split('.')
        const key = parts.pop()
        const target = parts.reduce((object, part) => object[part], this.data)
        target[key] = value
      }
    }
  })
}

function event(dataset, value) {
  return { currentTarget: { dataset }, detail: { value } }
}

async function register(tag) {
  const login = page('login')
  login.changeMode()
  login.input(event({ field: 'name' }, 'mini-' + tag + '-' + randomUUID().slice(0, 7)))
  login.input(event({ field: 'password' }, 'FakePass!2026'))
  await login.submit()
  assert.equal(toast, '账号已创建')
}

test('date pickers and validation distinguish duplicates and expired drafts', () => {
  const input = { title: '活动', description: '', options: ['甲', '乙'], maxChoices: 1, startsAt: null, endsAt: 600 }
  assert.equal(draftErrors(input, 0), '')
  assert.match(draftErrors({ ...input, options: [' A ', 'a'] }, 0), /重复/)
  assert.match(draftErrors(input, 600), /截止/)
  assert.match(draftErrors({ ...input, startsAt: 601 }, 0), /截止/)
  const dates = dateParts(new Date(2026, 11, 2, 9, 15).getTime())
  assert.equal(timestamp(dates.date, dates.time), new Date(2026, 11, 2, 9, 15).getTime())
})

test('normal page controllers create, publish, share, vote, retry and display results with real API', async () => {
  const list = page('paperPage')
  dropNext = true
  await list.load()
  assert.match(list.data.error, /连接失败/)
  await list.load()
  assert.equal(list.data.error, '')
  await register('owner')
  const ownerSession = require('../front/request/votes').session()
  list.createPoll()
  assert.equal(navigation, '/pages/editor/index')
  const editor = page('editor')
  editor.onLoad({})
  await editor.save()
  assert.match(editor.data.error, /标题/)
  const title = '班级展览档期与活动流程投票：请在二十个备选方案中选出你最希望参与的两项'
  editor.textInput(event({ field: 'title' }, title))
  for (let i = 0; i < 20; i++) {
    editor.editOption(event({ index: i }, '方案 ' + (i + 1)))
    if (i < 19 && i > 0) editor.addOption()
  }
  editor.addOption()
  assert.equal(editor.data.options.length, 20)
  editor.chooseMode(event({ mode: 'multi' }))
  editor.chooseVisibility(event({}, visibility.findIndex(rule => rule.id === 'AFTER_VOTE')))
  editor.toggle(event({ field: 'anonymous' }, true))
  await editor.save()
  const id = navigation.split('id=')[1]
  assert.equal(navigation, detailPath(id))
  const preview = page('vote')
  preview.onLoad({ id })
  await preview.load()
  assert.equal(preview.data.detail.poll.state, 'DRAFT')
  assert.equal(preview.data.options.length, 20)
  assert.equal(shareEnabled, false)
  await preview.publish()
  assert.equal(toast, '投票已发布')
  const card = preview.onShareAppMessage()
  assert.deepEqual(card, { title, path: detailPath(id) })
  assert.equal(shareEnabled, true)

  const profile = page('user')
  await profile.logout()
  assert.equal(toast, '已退出')
  await register('voter')
  const opened = page('vote')
  opened.onLoad({ id: card.path.split('id=')[1] })
  await opened.load()
  assert.equal(opened.data.detail.resultsVisible, false)
  assert.equal(opened.data.detail.canVote, true)
  assert.equal(opened.data.detail.poll.title, title)
  const [a, b, c] = opened.data.options
  opened.choose(event({ id: a.id }))
  opened.choose(event({ id: b.id }))
  opened.choose(event({ id: c.id }))
  assert.match(opened.data.actionError, /最多可选 2 项/)
  dropReceipt = true
  await opened.submit()
  assert.match(opened.data.actionError, /连接失败/)
  assert.deepEqual(opened.data.selected, [a.id, b.id])
  await opened.submit()
  assert.equal(toast, '已提交投票')
  assert.equal(opened.data.detail.ballots, 1)
  assert.deepEqual(opened.data.options.slice(0, 3).map(item => item.percentage), [50, 50, 0])
  assert.equal(opened.data.detail.voterNote, null)

  const receipts = page('mine')
  receipts.onLoad({ scope: 'voted' })
  await receipts.load()
  assert.ok(receipts.data.items.some(item => item.id === Number(id)))
  const api = require('../front/request/votes')
  assert.notEqual(api.session().member.id, ownerSession.member.id)
  assert.equal(opened.data.detail.manage, false)
})

test('expired or absent accounts and empty personal lists render actionable feedback', async () => {
  const api = require('../front/request/votes')
  delete wx.getDeviceInfo
  api.forgetSession()
  const mine = page('mine')
  mine.onLoad({ scope: 'mine' })
  await mine.load()
  assert.equal(mine.data.signInRequired, true)
  mine.signIn()
  assert.equal(navigation, '/pages/login/index')
  await register('empty')
  await mine.load()
  assert.deepEqual(mine.data.items, [])
  assert.equal(mine.data.error, '')
  api.saveSession({ member: api.session().member, token: 'A'.repeat(43) })
  const archive = page('vote')
  archive.onLoad({ id: '1' })
  await archive.load()
  assert.equal(archive.data.detail.poll.legacy, true)
  assert.equal(archive.data.signedIn, false)
  assert.equal(api.session(), null)
})

test('WeChat login handles backend configuration errors and opens a BFYP session on success', async () => {
  const api = require('../front/request/votes')
  api.forgetSession()
  wx.login = ({ success }) => success({ code: 'local-wechat-code' })
  const login = page('login')
  await login.wechatLogin()
  assert.match(login.data.error, /尚未配置微信登录/)
  assert.equal(api.session(), null)
  const original = wx.request
  try {
    wx.request = ({ url, data, success }) => {
      assert.match(url, /\/api\/members\/wechat$/)
      assert.deepEqual(data, { code: 'local-wechat-code' })
      success({ statusCode: 200, data: { code: '0', data: { member: { id: 51, name: '微信用户', wechatLinked: true }, token: 'test-token' } } })
    }
    await login.wechatLogin()
    assert.equal(api.session().member.id, 51)
    assert.equal(toast, '微信登录成功')
    assert.equal(navigation, '/pages/wechat-profile/index?first=1')
    page('wechat-profile').skip()
    assert.equal(navigation, '/pages/user/index')
    login.finish({ ...api.session(), member: { ...api.session().member, nickname: '已设置昵称' } }, '微信登录成功')
    assert.equal(navigation, '/pages/user/index')
  } finally {
    wx.request = original
    api.forgetSession()
  }
})

test('native editor uploads a photo, attaches it to an option and renders the published media', async () => {
  await register('media')
  const editor = page('editor')
  editor.onLoad({})
  editor.textInput(event({ field: 'title' }, '图片投票联调'))
  editor.editOption(event({ index: 0 }, '图文方案'))
  editor.editOption(event({ index: 1 }, '文字方案'))
  await editor.chooseMedia(event({ key: editor.data.options[0].key }))
  const asset = editor.data.options[0].media
  assert.equal(asset.kind, 'image')
  assert.equal(asset.localSrc, 'wx-tmp/test.png')
  await editor.save()
  const id = navigation.split('id=')[1]
  const detail = page('vote')
  detail.onLoad({ id })
  await detail.load()
  assert.equal(detail.data.options[0].media.id, asset.id)
  await detail.publish()
  const photo = await fetch(base + '/api/vote-media/' + asset.id)
  assert.equal(photo.headers.get('content-type'), 'image/png')
  assert.deepEqual(Buffer.from(await photo.arrayBuffer()), tinyPng)
})

test('optional WeChat profile saves a selected avatar, preserves it on nickname edit and protects downloads', {
  skip: !process.env.BFYP_TEST_WECHAT_TOKEN
}, async () => {
  const api = require('../front/request/votes')
  const token = process.env.BFYP_TEST_WECHAT_TOKEN
  const avatarPath = '/api/members/wechat/avatar'
  await register('profile')
  const localToken = api.session().token
  await assert.rejects(api.updateWechatProfile('本地账号', ''), { code: 'WECHAT_REQUIRED' })
  api.saveSession({ token })
  const profile = page('wechat-profile')
  await profile.onLoad({ first: '1' })
  assert.equal(profile.data.ready, true)
  assert.equal(profile.data.first, true)
  const auth = { headers: { Authorization: 'Bearer ' + token } }
  const before = await api.request('/members/me')
  profile.chooseAvatar({ detail: { avatarUrl: 'wx-tmp/test.png' } })
  profile.skip()
  assert.equal((await api.request('/members/me')).avatarVersion, before.avatarVersion)
  assert.equal((await fetch(base + avatarPath, auth)).status, before.avatarVersion ? 200 : 404)
  assert.equal(profile.data.avatar, 'wx-tmp/test.png')
  await profile.save(event({}, { nickname: '首次保存' }))
  assert.equal(api.session().member.nickname, '首次保存')
  assert.equal(toast, '资料已保存')
  const version = api.session().member.avatarVersion
  assert.equal(version, (before.avatarVersion || 0) + 1)
  const response = await fetch(base + avatarPath, auth)
  assert.equal(response.headers.get('content-type'), 'image/png')
  assert.equal(response.headers.get('cache-control'), 'no-store')
  assert.deepEqual(Buffer.from(await response.arrayBuffer()), tinyPng)
  assert.equal((await fetch(base + avatarPath)).status, 404)
  assert.equal((await fetch(base + avatarPath, { headers: { Authorization: 'Bearer ' + localToken } })).status, 404)

  const edit = page('wechat-profile')
  dropNext = true
  await edit.onLoad({})
  assert.match(edit.data.error, /连接失败/)
  await edit.loadProfile()
  assert.equal(edit.data.nickname, '首次保存')
  await edit.save(event({}, { nickname: '  微信昵称🌿  ' }))
  assert.equal((await api.request('/members/me')).nickname, '微信昵称🌿')
  assert.equal(api.session().member.avatarVersion, version)
  const account = page('user')
  await account.refresh()
  assert.equal(account.data.member.nickname, '微信昵称🌿')
  account.editWechatProfile()
  assert.equal(navigation, '/pages/wechat-profile/index')
  await assert.rejects(api.updateWechatProfile('甲'.repeat(65), ''), { code: 'INVALID_NICKNAME' })
  await api.updateWechatProfile('', '')
  assert.ok(!(await api.request('/members/me')).nickname)
  api.forgetSession()
})
