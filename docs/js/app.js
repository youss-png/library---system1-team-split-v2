// FILE:  fronted/js/app.js
// OWNER: Member 4 (Frontend: app shell, API helper, Dashboard)
// WHAT IT DOES:
//   Navigation. Keeps VIEWS = { dashboard, books, members, loans } (the view objects from the other files).
//   On load: GET /api/auth/me (if not logged in, go to login.html), fill the user box, build the menu by role
//   (admin: Dashboard, Books, Members, Loans. user: Books, My loans), show the page named in the URL hash (#books).
//   Also: Change password popup (POST /api/auth/password) and Log out (POST /api/auth/logout).

/* Navigation: shows one view at a time, remembers it in the URL hash, and adapts to who is logged in. */
const VIEWS = {
    dashboard: DashboardView,
    books: BookView,
    members: MemberView,
    loans: LoanView,
};
const ADMIN_ONLY = ['dashboard', 'members'];

const allowed = (name) => !!VIEWS[name] && (Session.isAdmin() || !ADMIN_ONLY.includes(name));
const homeView = () => (Session.isAdmin() ? 'dashboard' : 'books');

function buildNav() {
    UI.$('#nav').innerHTML = Object.keys(VIEWS).filter(allowed)
        .map((name) => `<button class="nav-item" data-view="${name}">${UI.esc(VIEWS[name].title)}</button>`).join('');
}

async function show(requested) {
    const name = allowed(requested) ? requested : homeView();
    const view = VIEWS[name];

    document.querySelectorAll('.nav-item').forEach((b) => b.classList.toggle('is-active', b.dataset.view === name));
    UI.$('#page-title').textContent = view.title;
    UI.$('#page-actions').innerHTML = view.actions();
    document.title = view.title + ' - Library Management System';

    try {
        await view.render(UI.$('#view'));
    } catch (e) {
        UI.$('#view').innerHTML = UI.empty('Something went wrong', e.message);
    }
}

function openChangePassword() {
    UI.openForm({
        title: 'Change password',
        submitLabel: 'Change password',
        fields: [
            { name: 'currentPassword', label: 'Current password', type: 'password' },
            { name: 'newPassword', label: 'New password', type: 'password', placeholder: 'At least 6 characters' },
        ],
        onSubmit: async (values) => {
            await API.post('/auth/password', values);
            UI.toast('Password changed');
        },
    });
}

document.addEventListener('DOMContentLoaded', async () => {
    UI.init();

    try {
        Session.user = await API.get('/auth/me');
    } catch (e) {
        location.href = 'login.html';
        return;
    }

    UI.$('#user-name').textContent = Session.user.name;
    UI.$('#user-role').textContent = Session.isAdmin() ? 'Admin' : 'Member';
    buildNav();

    UI.$('#nav').addEventListener('click', (e) => {
        if (e.target.dataset.view) location.hash = e.target.dataset.view;
    });
    UI.$('#change-password').onclick = openChangePassword;
    UI.$('#logout').onclick = async () => {
        await API.post('/auth/logout').catch(() => {});
        API.clearToken();
        location.href = 'login.html';
    };
    window.addEventListener('hashchange', () => show(location.hash.slice(1)));
    show(location.hash.slice(1));
});
