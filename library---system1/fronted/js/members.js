const MemberView = {
    title: 'Members',
    actions: () => '<button class="btn btn-primary" id="add-member">Add member</button>',

    async render(container) {
        container.innerHTML = '<section class="panel"><div id="member-list"></div></section>';
        UI.$('#add-member').onclick = () => this.openForm();
        await this.loadList();
    },

    async loadList() {
        const box = UI.$('#member-list');
        const members = await API.get('/members');
        if (!members.length) {
            box.innerHTML = UI.empty('No members yet', 'Add a member so they can borrow books.');
            return;
        }
        box.innerHTML = `<table class="table">
            <thead><tr><th>Name</th><th>Email</th><th>Phone</th><th>Borrowed</th><th></th></tr></thead>
            <tbody>${members.map((m) => `
                <tr>
                    <td><strong>${UI.esc(m.name)}</strong></td>
                    <td>${UI.esc(m.email) || '<span class="muted">-</span>'}</td>
                    <td>${UI.esc(m.phone) || '<span class="muted">-</span>'}</td>
                    <td>${m.activeLoans} book${m.activeLoans === 1 ? '' : 's'}</td>
                    <td class="row-actions">
                        <button class="btn btn-small btn-ghost" data-edit="${m.id}">Edit</button>
                        <button class="btn btn-small btn-danger" data-del="${m.id}">Delete</button>
                    </td>
                </tr>`).join('')}</tbody></table>`;

        box.querySelectorAll('[data-edit]').forEach((btn) =>
            btn.onclick = () => this.openForm(members.find((m) => m.id == btn.dataset.edit)));
        box.querySelectorAll('[data-del]').forEach((btn) =>
            btn.onclick = () => this.remove(members.find((m) => m.id == btn.dataset.del)));
    },

    openForm(member) {
        const editing = !!member;
        UI.openForm({
            title: editing ? 'Edit member' : 'Add member',
            submitLabel: editing ? 'Save changes' : 'Add member',
            fields: [
                { name: 'name', label: 'Full name', value: member?.name },
                { name: 'email', label: 'Email', type: 'email', value: member?.email },
                { name: 'phone', label: 'Phone', value: member?.phone },
            ],
            onSubmit: async (values) => {
                if (editing) await API.put('/members/' + member.id, values);
                else await API.post('/members', values);
                UI.toast(editing ? 'Member updated' : 'Member added');
                this.loadList();
            },
        });
    },

    async remove(member) {
        const ok = await UI.confirmDialog({ title: 'Delete member', message: `Delete ${member.name}? Their loan history stays in the records.` });
        if (!ok) return;
        try {
            await API.del('/members/' + member.id);
            UI.toast('Member deleted');
            this.loadList();
        } catch (e) {
            UI.toast(e.message, 'error');
        }
    },
};