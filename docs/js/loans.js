const LoanView = {
    get title() { return Session.isAdmin() ? 'Loans' : 'My loans'; },
    filter: 'all',
    loans: [],

    actions: () => (Session.isAdmin() ? '<button class="btn btn-primary" id="new-loan">Lend a book</button>' : ''),

    async render(container) {
        container.innerHTML = `
            <div class="tabs" id="loan-tabs">
                <button data-filter="all">All</button>
                <button data-filter="active">On loan</button>
                <button data-filter="overdue">Overdue</button>
                <button data-filter="returned">Returned</button>
            </div>
            <section class="panel"><div id="loan-list"></div></section>`;

        const lend = UI.$('#new-loan');
        if (lend) lend.onclick = () => this.openForm();
        UI.$('#loan-tabs').addEventListener('click', (e) => {
            if (!e.target.dataset.filter) return;
            this.filter = e.target.dataset.filter;
            this.draw();
        });
        await this.load();
    },

    async load() {
        this.loans = await API.get('/loans');
        this.draw();
    },

    draw() {
        const admin = Session.isAdmin();
        document.querySelectorAll('#loan-tabs button').forEach((b) =>
            b.classList.toggle('is-active', b.dataset.filter === this.filter));

        const box = UI.$('#loan-list');
        const list = this.loans.filter((l) => this.filter === 'all' || l.status === this.filter);
        if (!list.length) {
            box.innerHTML = this.loans.length
                ? UI.empty('Nothing in this list')
                : (admin
                    ? UI.empty('No loans yet', 'Use "Lend a book" to record the first one.')
                    : UI.empty("You haven't borrowed any books yet", 'Open Books and press Borrow on a book you like.'));
            return;
        }
        box.innerHTML = `<table class="table">
            <thead><tr><th>Book</th>${admin ? '<th>Member</th>' : ''}<th>Lent</th><th>Due</th><th>Status</th><th></th></tr></thead>
            <tbody>${list.map((l) => `
                <tr>
                    <td><strong>${UI.esc(l.bookTitle)}</strong></td>
                    ${admin ? `<td>${UI.esc(l.memberName)}</td>` : ''}
                    <td>${UI.formatDate(l.loanDate)}</td>
                    <td>${l.returnDate ? 'Returned ' + UI.formatDate(l.returnDate) : UI.formatDate(l.dueDate)}</td>
                    <td>${UI.statusBadge(l.status)}</td>
                    <td class="row-actions">
                        ${l.status === 'returned' ? '' : `<button class="btn btn-small btn-primary" data-return="${l.id}">Return book</button>`}
                    </td>
                </tr>`).join('')}</tbody></table>`;

        box.querySelectorAll('[data-return]').forEach((btn) => btn.onclick = async () => {
            try {
                await API.post(`/loans/${btn.dataset.return}/return`);
                UI.toast('Book returned');
                this.load();
            } catch (e) {
                UI.toast(e.message, 'error');
            }
        });
    },

    async openForm() {
        const [books, members] = await Promise.all([API.get('/books'), API.get('/members')]);
        const available = books.filter((b) => b.available > 0);
        if (!available.length) return UI.toast('No books are available to lend right now', 'error');
        if (!members.length) return UI.toast('Add a member first', 'error');

        UI.openForm({
            title: 'Lend a book',
            submitLabel: 'Lend book',
            fields: [
                { name: 'bookId', label: 'Book', type: 'select',
                  options: available.map((b) => ({ value: b.id, label: `${b.title} (${b.available} available)` })) },
                { name: 'memberId', label: 'Member', type: 'select',
                  options: members.map((m) => ({ value: m.id, label: m.name })) },
                { name: 'days', label: 'Loan period in days', type: 'number', value: 14, min: 1, max: 60 },
            ],
            onSubmit: async (values) => {
                await API.post('/loans', values);
                UI.toast('Book lent');
                this.load();
            },
        });
    },
};