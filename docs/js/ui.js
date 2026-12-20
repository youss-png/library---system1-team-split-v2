const UI = (() => {
    const $ = (sel, root = document) => root.querySelector(sel);

    function esc(value) {
        return String(value ?? '').replace(/[&<>"']/g, (c) => (
            { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]
        ));
    }

    function toast(message, type = 'ok') {
        const el = document.createElement('div');
        el.className = 'toast toast-' + type;
        el.textContent = message;
        $('#toasts').appendChild(el);
        setTimeout(() => el.remove(), 3200);
    }

    function formatDate(iso) {
        if (!iso) return '-';
        const [y, m, d] = iso.split('-').map(Number);
        return new Date(y, m - 1, d).toLocaleDateString(undefined, { day: 'numeric', month: 'short', year: 'numeric' });
    }

    /* A book's spine colour comes from its category, so a shelf of books reads at a glance. */
    const SPINES = ['#1f6f6b', '#b7791f', '#8a3b2e', '#3b4a7a', '#5a7a3a', '#6b4a7a', '#a8563c', '#2f5d8a'];
    function spineColor(category) {
        const text = category || 'general';
        let hash = 0;
        for (const ch of text.toLowerCase()) hash = (hash * 31 + ch.charCodeAt(0)) >>> 0;
        return SPINES[hash % SPINES.length];
    }

    /* ---- Modal form ---- */
    let activeSubmit = null;

    function fieldHtml(f) {
        const id = 'f-' + f.name;
        const value = f.value ?? '';
        let input;
        if (f.type === 'select') {
            const opts = f.options.map((o) =>
                `<option value="${esc(o.value)}" ${String(o.value) === String(value) ? 'selected' : ''}>${esc(o.label)}</option>`).join('');
            input = `<select id="${id}" name="${f.name}">${opts}</select>`;
        } else {
            const list = f.datalist ? ` list="${id}-list"` : '';
            const extra = [f.min != null ? `min="${f.min}"` : '', f.max != null ? `max="${f.max}"` : ''].join(' ');
            input = `<input id="${id}" name="${f.name}" type="${f.type || 'text'}" value="${esc(value)}"
                      placeholder="${esc(f.placeholder || '')}" ${extra}${list} autocomplete="off">`;
            if (f.datalist) input += `<datalist id="${id}-list">${f.datalist.map((d) => `<option value="${esc(d)}">`).join('')}</datalist>`;
        }
        return `<div class="field"><label for="${id}">${esc(f.label)}</label>${input}</div>`;
    }

    function openForm({ title, fields, submitLabel = 'Save', onSubmit }) {
        $('#modal-title').textContent = title;
        $('#modal-body').innerHTML = `<div class="form-grid">${fields.map(fieldHtml).join('')}</div>`;
        $('#modal-submit').textContent = submitLabel;
        const error = $('#modal-error');
        error.hidden = true;
        $('#overlay').hidden = false;
        const first = $('#modal-body input, #modal-body select');
        if (first) first.focus();

        activeSubmit = async () => {
            const values = {};
            fields.forEach((f) => { values[f.name] = $('#f-' + f.name).value; });
            const btn = $('#modal-submit');
            btn.disabled = true;
            try {
                await onSubmit(values);
                closeModal();
            } catch (e) {
                error.textContent = e.message;
                error.hidden = false;
            } finally {
                btn.disabled = false;
            }
        };
    }

    function confirmDialog({ title, message, confirmLabel = 'Delete' }) {
        return new Promise((resolve) => {
            $('#modal-title').textContent = title;
            $('#modal-body').innerHTML = `<p class="confirm-text">${esc(message)}</p>`;
            $('#modal-submit').textContent = confirmLabel;
            $('#modal-error').hidden = true;
            $('#overlay').hidden = false;
            $('#modal-submit').focus();
            activeSubmit = () => { closeModal(); resolve(true); };
            $('#overlay').dataset.onCancel = '1';
            confirmDialog.cancel = () => resolve(false);
        });
    }

    function closeModal() {
        $('#overlay').hidden = true;
        activeSubmit = null;
    }

    function init() {
        $('#modal-form').addEventListener('submit', (e) => {
            e.preventDefault();
            if (activeSubmit) activeSubmit();
        });
        const cancel = () => {
            if (confirmDialog.cancel) { confirmDialog.cancel(); confirmDialog.cancel = null; }
            closeModal();
        };
        $('#modal-cancel').addEventListener('click', cancel);
        $('#overlay').addEventListener('mousedown', (e) => { if (e.target.id === 'overlay') cancel(); });
        document.addEventListener('keydown', (e) => { if (e.key === 'Escape' && !$('#overlay').hidden) cancel(); });
    }

    function statusBadge(status) {
        const labels = { active: 'On loan', overdue: 'Overdue', returned: 'Returned' };
        return `<span class="badge badge-${status}">${labels[status] || status}</span>`;
    }

    function empty(message, hint) {
        return `<div class="empty"><p class="empty-title">${esc(message)}</p>${hint ? `<p>${esc(hint)}</p>` : ''}</div>`;
    }

    return { $, esc, toast, formatDate, spineColor, openForm, confirmDialog, init, statusBadge, empty };
})();