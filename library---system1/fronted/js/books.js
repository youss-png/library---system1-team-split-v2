const BookView = {
    title: 'Books',
    query: '',
    categories: [],

    actions: () => (Session.isAdmin() ? '<button class="btn btn-primary" id="add-book">Add book</button>' : ''),

    async render(container) {
        container.innerHTML = `
            <div class="toolbar">
                <input class="search" id="book-search" type="search" placeholder="Search by title, author or category"
                       value="${UI.esc(this.query)}" autocomplete="off">
            </div>
            <section class="panel"><div id="book-list"></div></section>`;

        const add = UI.$('#add-book');
        if (add) add.onclick = () => this.openForm();
        let timer;
        UI.$('#book-search').addEventListener('input', (e) => {
            clearTimeout(timer);
            timer = setTimeout(() => { this.query = e.target.value; this.loadList(); }, 200);
        });
        await this.loadList();
    },

    async loadList() {
        const box = UI.$('#book-list');
        const admin = Session.isAdmin();
        const books = await API.get('/books?q=' + encodeURIComponent(this.query));
        this.categories = [...new Set(books.map((b) => b.category).filter(Boolean))];

        if (!books.length) {
            box.innerHTML = this.query
                ? UI.empty('No books match your search', 'Try a different title, author or category.')
                : UI.empty('The shelves are empty', admin ? 'Add your first book with the button above.' : 'Check back soon.');
            return;
        }

        const actionsFor = (b) => admin
            ? `<button class="btn btn-small btn-ghost" data-edit="${b.id}">Edit</button>
               <button class="btn btn-small btn-danger" data-del="${b.id}">Delete</button>`
            : (b.available > 0
                ? `<button class="btn btn-small btn-primary" data-borrow="${b.id}">Borrow</button>`
                : '<span class="muted">All copies are out</span>');

        box.innerHTML = `<table class="table">
            <thead><tr><th>Title</th><th>Category</th><th>Year</th><th>Availability</th><th></th></tr></thead>
            <tbody>${books.map((b) => `
                <tr>
                    <td>
                        <div class="cell-book" style="--spine:${UI.spineColor(b.category)}">
                            <span class="spine"></span>
                            <span><strong>${UI.esc(b.title)}</strong><br><span class="muted">${UI.esc(b.author)}</span></span>
                        </div>
                    </td>
                    <td>${UI.esc(b.category) || '<span class="muted">-</span>'}</td>
                    <td>${b.year || '<span class="muted">-</span>'}</td>
                    <td><span class="badge ${b.available > 0 ? 'badge-ok' : 'badge-overdue'}">${b.available} of ${b.copies} in</span></td>
                    <td class="row-actions">${actionsFor(b)}</td>
                </tr>`).join('')}</tbody></table>`;

        const find = (id) => books.find((b) => b.id == id);
        box.querySelectorAll('[data-edit]').forEach((btn) => btn.onclick = () => this.openForm(find(btn.dataset.edit)));
        box.querySelectorAll('[data-del]').forEach((btn) => btn.onclick = () => this.remove(find(btn.dataset.del)));
        box.querySelectorAll('[data-borrow]').forEach((btn) => btn.onclick = () => this.borrow(find(btn.dataset.borrow)));
    },

    openForm(book) {
        const editing = !!book;
        UI.openForm({
            title: editing ? 'Edit book' : 'Add book',
            submitLabel: editing ? 'Save changes' : 'Add book',
            fields: [
                { name: 'title', label: 'Title', value: book?.title },
                { name: 'author', label: 'Author', value: book?.author },
                { name: 'category', label: 'Category', value: book?.category, datalist: this.categories, placeholder: 'e.g. Programming' },
                { name: 'year', label: 'Publication year', type: 'number', value: book?.year || '', min: 1000 },
                { name: 'copies', label: 'Copies', type: 'number', value: book?.copies ?? 1, min: 1 },
            ],
            onSubmit: async (values) => {
                if (editing) await API.put('/books/' + book.id, values);
                else await API.post('/books', values);
                UI.toast(editing ? 'Book updated' : 'Book added');
                this.loadList();
            },
        });
    },

    /* Regular users borrow for themselves; the server uses the logged-in account. */
    borrow(book) {
        UI.openForm({
            title: 'Borrow "' + book.title + '"',
            submitLabel: 'Borrow book',
            fields: [{ name: 'days', label: 'Loan period in days', type: 'number', value: 14, min: 1, max: 60 }],
            onSubmit: async (values) => {
                await API.post('/loans', { bookId: book.id, days: values.days });
                UI.toast('Book borrowed. You can see it under My loans.');
                this.loadList();
            },
        });
    },

    async remove(book) {
        const ok = await UI.confirmDialog({ title: 'Delete book', message: `Delete "${book.title}" from the library? This can't be undone.` });
        if (!ok) return;
        try {
            await API.del('/books/' + book.id);
            UI.toast('Book deleted');
            this.loadList();
        } catch (e) {
            UI.toast(e.message, 'error');
        }
    },
};