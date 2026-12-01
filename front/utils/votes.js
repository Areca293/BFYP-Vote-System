const stateLabel = {
  DRAFT: '草稿',
  SCHEDULED: '未开始',
  OPEN: '进行中',
  CLOSED: '已结束'
}

const visibility = [
  { id: 'PUBLIC', label: '所有人可见', note: '打开投票即可查看结果' },
  { id: 'AFTER_VOTE', label: '投票后可见', note: '提交选项后可查看结果' },
  { id: 'AFTER_CLOSE', label: '结束后可见', note: '投票结束后公开结果' },
  { id: 'OWNER', label: '仅管理者可见', note: '结果仅对发起人和管理员可见' }
]

function pad(number) {
  return String(number).padStart(2, '0')
}

function dateParts(timestamp) {
  const date = new Date(timestamp)
  return {
    date: `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`,
    time: `${pad(date.getHours())}:${pad(date.getMinutes())}`
  }
}

function timestamp(date, time) {
  if (!date || !time) return null
  const [year, month, day] = date.split('-').map(Number)
  const [hours, minutes] = time.split(':').map(Number)
  return new Date(year, month - 1, day, hours, minutes).getTime()
}

function formatDate(value) {
  if (!value) return ''
  const parts = dateParts(value)
  return parts.date + ' ' + parts.time
}

function pollCard(poll) {
  return Object.assign({}, poll, {
    stateLabel: poll.legacy ? '历史投票' : stateLabel[poll.state],
    modeLabel: poll.legacy ? '历史记录' : poll.maxChoices === 1 ? '单选' : `多选 · 最多 ${poll.maxChoices} 项`,
    timeLabel: poll.legacy ? formatDate(poll.createdAt) + ' 创建'
      : poll.state === 'SCHEDULED' ? formatDate(poll.startsAt) + ' 开始'
        : formatDate(poll.endsAt) + ' 截止'
  })
}

function detailPath(id) {
  return '/pages/vote/index?id=' + encodeURIComponent(id)
}

function shareCard(detail) {
  if (!detail || detail.poll.state === 'DRAFT') return { title: 'BFYP 投票', path: '/pages/paperPage/index' }
  return { title: detail.poll.title, path: detailPath(detail.poll.id) }
}

function draftErrors(form, now = Date.now()) {
  if (!form.title.trim()) return '请填写投票标题'
  if (form.title.trim().length > 50 || form.description.trim().length > 1000) return '标题最多 50 字，说明最多 1000 字'
  if (form.options.length < 2 || form.options.length > 20 || form.options.some(text => !text.trim() || text.trim().length > 50)) {
    return '请填写 2–20 个选项，每项 1–50 字'
  }
  if (new Set(form.options.map(text => text.trim().toLowerCase())).size !== form.options.length) {
    return '选项不能重复'
  }
  if (form.maxChoices < 1 || form.maxChoices > form.options.length) return '请选择可选项数量'
  if (!form.endsAt || form.endsAt <= now || (form.startsAt !== null && form.startsAt >= form.endsAt)) {
    return '截止时间须晚于当前时间和开始时间'
  }
  return ''
}

function uuid() {
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, character => {
    const random = Math.floor(Math.random() * 16)
    return (character === 'x' ? random : (random & 3) | 8).toString(16)
  })
}

module.exports = { visibility, dateParts, timestamp, formatDate, pollCard, detailPath, shareCard, draftErrors, uuid }
