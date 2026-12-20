// FILE:  fronted/js/dashboard.js
// OWNER: Member 4 (Frontend: app shell, API helper, Dashboard)
// WHAT IT DOES:
//   Defines the global DashboardView = { title, actions(), render(container) } (admin only page).
//   Uses GET /api/stats and GET /api/loans. Shows stat cards (titles, available, on loan, overdue, members)
//   and a table of books waiting to come back.

const DashboardView = {
    title: 'Dashboard',
    actions: () => '',

    async render(container) {
        const [stats, loans] = await Promise.all([API.get('/stats'), API.get('/loans')]);
        const open = loans.filter((l) => l.status !== 'returned').reverse().slice(0, 6);

        const cards = [
            ['Book titles', stats.titles, `${stats.copies} copies in total`],
            ['Available now', stats.available, 'copies on the shelf'],
            ['On loan', stats.activeLoans, 'books out with members'],
            ['Returned', stats.returnedLoans, 'books brought back'],
            ['Overdue', stats.overdue, stats.overdue ? 'need to be returned' : 'nothing late'],
            ['Members', stats.members, 'registered readers'],
        ].map(([label, value, note], i) => `
            <div class="stat ${i === 3 && stats.overdue ? 'stat-alert' : ''}">
                <span class="stat-value">${value}</span>
                <span class="stat-label">${label}</span>
                <span class="stat-note">${note}</span>
            </div>`).join('');

        const rows = open.map((l) => `
            <tr>
                <td>${UI.esc(l.bookTitle)}</td>
                <td>${UI.esc(l.memberName)}</td>
                <td>${UI.formatDate(l.dueDate)}</td>
                <td>${UI.statusBadge(l.status)}</td>
            </tr>`).join('');

        container.innerHTML = `
            <section class="stats">${cards}</section>
            <section class="panel">
                <div class="panel-head"><h2>Books waiting to come back</h2></div>
                ${open.length ? `<table class="table">
                    <thead><tr><th>Book</th><th>Member</th><th>Due</th><th>Status</th></tr></thead>
                    <tbody>${rows}</tbody></table>`
                    : UI.empty('No books are out right now', 'Lend a book from the Loans page and it will show up here.')}
            </section>`;
    },
};
