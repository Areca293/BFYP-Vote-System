'use strict';

const pollStates = { DRAFT: '草稿', SCHEDULED: '未开始', OPEN: '进行中', CLOSED: '已结束' };

function localDateTime(ms) {
    const date = new Date(ms);
    const local = new Date(ms - date.getTimezoneOffset() * 60000);
    return local.toISOString().slice(0, 16);
}

new Vue({
    el: '#votes',
    data: {
        statistics: new URLSearchParams(location.search).get('view') === 'stats',
        visibility: { PUBLIC: '所有人可见', AFTER_VOTE: '投票后可见', AFTER_CLOSE: '结束后可见', OWNER: '仅管理者可见' },
        filter: 'all', items: [], totals: null, detail: null, hasMore: false, form: null, formId: null,
        error: '', message: '', loading: false, busy: false, uploading: false
    },
    computed: {
        tied() {
            return this.detail && this.detail.options.filter(option => option.leading).length > 1;
        }
    },
    created() {
        this.loadList();
        if (this.statistics) {
            voteRequest('/echarts/getTotal').then(totals => { this.totals = totals; }).catch(this.showError);
        }
    },
    methods: {
        showError(error) {
            this.error = error.message || '操作失败，请重试';
        },
        assetUrl,
        status(poll) {
            if (poll.removed) return '回收站';
            return poll.legacy ? '历史投票' : pollStates[poll.state];
        },
        format(ms) {
            return ms ? localDateTime(ms).replace('T', ' ') : '—';
        },
        async loadList(append = false) {
            const run = (this.listRun || 0) + 1;
            this.listRun = run;
            this.loading = true;
            const before = append && this.items.length ? '&before=' + this.items[this.items.length - 1].id : '';
            try {
                const result = await voteRequest('/api/votes?scope=admin&filter=' + this.filter + before);
                if (run !== this.listRun) return;
                this.items = (append ? this.items : []).concat(result.items);
                this.hasMore = result.hasMore;
            } catch (error) {
                if (run === this.listRun) this.showError(error);
            } finally {
                if (run === this.listRun) this.loading = false;
            }
        },
        async open(id) {
            if (this.busy || this.uploading) return;
            const run = (this.detailRun || 0) + 1;
            this.detailRun = run;
            this.form = null;
            this.error = '';
            this.message = '';
            try {
                const detail = await voteRequest('/api/votes/' + id);
                if (run === this.detailRun) this.detail = detail;
            } catch (error) {
                if (run === this.detailRun) this.showError(error);
            }
        },
        newDraft() {
            if (this.busy || this.uploading) return;
            this.error = '';
            this.message = '';
            this.formId = null;
            this.form = {
                title: '', description: '', options: ['', ''], media: [], optionMedia: [null, null],
                maxChoices: 1, anonymous: false, visibility: 'PUBLIC',
                startsAt: '', endsAt: localDateTime(Date.now() + 86400000), draftKey: crypto.randomUUID()
            };
        },
        editDraft() {
            const { poll, description, visibility, options, media } = this.detail;
            this.error = '';
            this.message = '';
            this.formId = poll.id;
            this.form = {
                title: poll.title, description, visibility, options: options.map(option => option.text),
                media: media.slice(), optionMedia: options.map(option => option.media),
                maxChoices: poll.maxChoices, anonymous: poll.anonymous,
                startsAt: poll.startsAt ? localDateTime(poll.startsAt) : '', endsAt: localDateTime(poll.endsAt)
            };
        },
        addOption() {
            if (this.uploading) return;
            this.form.options.push('');
            this.form.optionMedia.push(null);
        },
        removeOption(index) {
            if (this.uploading) return;
            this.form.options.splice(index, 1);
            this.form.optionMedia.splice(index, 1);
            this.form.maxChoices = Math.min(this.form.maxChoices, this.form.options.length);
        },
        async upload(event, index) {
            const file = event.target.files[0];
            event.target.value = '';
            if (!file || this.uploading || this.busy) return;
            this.uploading = true;
            this.error = '';
            const data = new FormData();
            data.append('file', file);
            try {
                const asset = await voteRequest('/api/vote-media', 'POST', data);
                if (index === undefined) this.form.media.push(asset);
                else this.$set(this.form.optionMedia, index, asset);
            } catch (error) {
                this.showError(error);
            } finally {
                this.uploading = false;
            }
        },
        async save() {
            if (this.busy || this.uploading) return;
            const { startsAt, endsAt, media, optionMedia, ...draft } = this.form;
            const data = Object.assign(draft, {
                mediaIds: media.map(asset => asset.id),
                optionMediaIds: optionMedia.map(asset => asset ? asset.id : null),
                startsAt: startsAt ? new Date(startsAt).getTime() : null,
                endsAt: new Date(endsAt).getTime()
            });
            const id = this.formId;
            this.busy = true;
            this.error = '';
            try {
                this.detail = await voteRequest('/api/votes' + (id ? '/' + id : ''), id ? 'PUT' : 'POST', data);
                this.form = null;
                this.message = '草稿已保存';
                await this.loadList();
            } catch (error) {
                this.showError(error);
            } finally {
                this.busy = false;
            }
        },
        async act(action) {
            const messages = { publish: '投票已发布', close: '投票已结束', remove: '投票已移至回收站', restore: '投票已恢复' };
            const questions = { close: '确认提前结束投票？已收到的选票会保留。', remove: '将投票移至回收站？投票和选票会保留，管理员可以恢复。' };
            if (this.busy || (questions[action] && !confirm(questions[action]))) return;
            this.busy = true;
            this.error = '';
            const path = '/api/votes/' + this.detail.poll.id;
            try {
                if (action === 'remove' || action === 'restore') {
                    if (action === 'remove') await voteRequest(path, 'DELETE');
                    else await voteRequest(path + '/restore', 'POST', {});
                    this.detail = null;
                } else {
                    this.detail = await voteRequest(path + '/' + action, 'POST', {});
                }
                this.message = messages[action];
                await this.loadList();
            } catch (error) {
                this.showError(error);
            } finally {
                this.busy = false;
            }
        }
    }
});
