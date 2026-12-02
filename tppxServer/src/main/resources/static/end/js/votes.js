'use strict';

const pollStates = { DRAFT: '草稿', SCHEDULED: '未开始', OPEN: '进行中', CLOSED: '已结束' };

async function voteRequest(path, method = 'GET', body) {
    const response = await fetch(path, {
        method,
        headers: body === undefined ? {} : { 'Content-Type': 'application/json' },
        body: body === undefined ? undefined : JSON.stringify(body)
    });
    if (!response.ok) throw new Error('服务暂时不可用，请重试');
    const result = await response.json();
    if (result.code !== '0') throw new Error(result.msg);
    return result.data;
}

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
        error: '', message: '', loading: false, busy: false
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
        status(poll) {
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
            if (this.busy) return;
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
            if (this.busy) return;
            this.error = '';
            this.message = '';
            this.formId = null;
            this.form = {
                title: '', description: '', options: ['', ''], maxChoices: 1, anonymous: false, visibility: 'PUBLIC',
                startsAt: '', endsAt: localDateTime(Date.now() + 86400000), draftKey: crypto.randomUUID()
            };
        },
        editDraft() {
            const { poll, description, visibility, options } = this.detail;
            this.error = '';
            this.message = '';
            this.formId = poll.id;
            this.form = {
                title: poll.title, description, visibility, options: options.map(option => option.text),
                maxChoices: poll.maxChoices, anonymous: poll.anonymous,
                startsAt: poll.startsAt ? localDateTime(poll.startsAt) : '', endsAt: localDateTime(poll.endsAt)
            };
        },
        removeOption(index) {
            this.form.options.splice(index, 1);
            this.form.maxChoices = Math.min(this.form.maxChoices, this.form.options.length);
        },
        async save() {
            if (this.busy) return;
            const { startsAt, endsAt } = this.form;
            const data = Object.assign({}, this.form, {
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
            if (this.busy || (action === 'close' && !confirm('确认提前结束投票？已收到的选票会保留。'))) return;
            this.busy = true;
            this.error = '';
            try {
                this.detail = await voteRequest('/api/votes/' + this.detail.poll.id + '/' + action, 'POST', {});
                this.message = action === 'publish' ? '投票已发布' : '投票已结束';
                await this.loadList();
            } catch (error) {
                this.showError(error);
            } finally {
                this.busy = false;
            }
        }
    }
});
