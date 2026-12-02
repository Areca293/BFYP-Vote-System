'use strict';

function plainText(html) {
    const source = (html || '').replace(/<br\s*\/?>|<\/p>/gi, '\n').replace(/<[^>]*>/g, '');
    const decoder = document.createElement('textarea');
    decoder.innerHTML = source.replace(/</g, '&lt;');
    return decoder.value.trim();
}

new Vue({
    el: '#notices',
    data: { items: [], selected: null, removed: false, hasMore: false, form: null, formId: null,
        error: '', message: '', loading: false, busy: false },
    created() { this.load(); },
    methods: {
        plainText,
        status(item) {
            return item.removedAt ? '回收站' : item.status === '是' ? '已发布' : '草稿';
        },
        fail(error) {
            this.error = error.message || '操作失败，请重试';
        },
        async load(append = false, focusId) {
            const run = (this.listRun || 0) + 1;
            this.listRun = run;
            this.loading = true;
            const before = append && this.items.length ? '&before=' + this.items[this.items.length - 1].id : '';
            try {
                const result = await voteRequest('/api/admin/notices?removed=' + this.removed + before);
                if (run !== this.listRun) return;
                this.items = (append ? this.items : []).concat(result.slice(0, 20));
                this.hasMore = result.length > 20;
                if (focusId) this.selected = this.items.find(item => item.id === focusId) || null;
            } catch (error) {
                if (run === this.listRun) this.fail(error);
            } finally {
                if (run === this.listRun) this.loading = false;
            }
        },
        changeFilter() {
            this.items = [];
            this.selected = null;
            this.form = null;
            this.load();
        },
        open(item) {
            if (this.busy) return;
            this.error = '';
            this.message = '';
            this.form = null;
            this.selected = item;
        },
        newNotice() {
            if (this.busy) return;
            this.error = '';
            this.message = '';
            this.formId = null;
            this.form = { title: '', summary: '', body: '' };
        },
        edit() {
            if (this.busy) return;
            this.formId = this.selected.id;
            this.form = { title: this.selected.title, summary: this.selected.summary || '', body: plainText(this.selected.content) };
        },
        async save() {
            if (this.busy) return;
            this.busy = true;
            this.error = '';
            try {
                const data = Object.assign({}, this.form);
                const id = this.formId;
                if (id && data.body === plainText(this.selected.content)) data.body = null;
                const saved = await voteRequest('/api/admin/notices' + (id ? '/' + id : ''), id ? 'PUT' : 'POST', data);
                this.form = null;
                this.removed = false;
                this.message = id ? '公告已保存' : '公告草稿已保存';
                await this.load(false, id || saved);
            } catch (error) {
                this.fail(error);
            } finally {
                this.busy = false;
            }
        },
        async act(action) {
            if (this.busy || (action === 'remove' && !confirm('将公告移至回收站？管理员可以恢复。'))) return;
            const feedback = { publish: '公告已发布', unpublish: '公告已下架', restore: '公告已恢复', remove: '公告已移至回收站' };
            this.busy = true;
            this.error = '';
            const id = this.selected.id;
            const path = '/api/admin/notices/' + id;
            try {
                if (action === 'remove') await voteRequest(path, 'DELETE');
                else await voteRequest(path + '/' + action, 'POST', {});
                this.selected = null;
                this.message = feedback[action];
                await this.load(false, action === 'publish' || action === 'unpublish' ? id : null);
            } catch (error) {
                this.fail(error);
            } finally {
                this.busy = false;
            }
        }
    }
});
