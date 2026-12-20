(() => {
    const $ = (sel) => document.querySelector(sel);
    const loginForm = $('#login-form');
    const registerForm = $('#register-form');
    const errorBox = $('#auth-error');
    const okBox = $('#auth-ok');

    function show(box, message) {
        errorBox.hidden = true;
        okBox.hidden = true;
        if (message) { box.textContent = message; box.hidden = false; }
    }

    function switchTab(tab) {
        document.querySelectorAll('#auth-tabs button').forEach((b) => b.classList.toggle('is-active', b.dataset.tab === tab));
        loginForm.hidden = tab !== 'login';
        registerForm.hidden = tab !== 'register';
        show(errorBox, '');
        (tab === 'login' ? $('#login-username') : $('#reg-name')).focus();
    }

    $('#auth-tabs').addEventListener('click', (e) => { if (e.target.dataset.tab) switchTab(e.target.dataset.tab); });

    loginForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        const data = Object.fromEntries(new FormData(loginForm));
        if (!data.username.trim() || !data.password) return show(errorBox, 'Enter your username and password');
        try {
            await API.post('/auth/login', data);
            location.href = 'index.html';
        } catch (err) {
            show(errorBox, err.message);
        }
    });
    registerForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        const data = Object.fromEntries(new FormData(registerForm));
        if ($('#reg-confirm').value !== data.password) return show(errorBox, "The two passwords don't match");
        try {
            await API.post('/auth/register', data);
            registerForm.reset();
            switchTab('login');
            $('#login-username').value = data.username;
            $('#login-password').focus();
            show(okBox, 'Account created. Sign in to continue.');
        } catch (err) {
            show(errorBox, err.message);
        }
    });
    const card = document.querySelector('.auth-card');
    card.addEventListener('animationend', () => {
        try { sessionStorage.setItem('introSeen', '1'); } catch (e) {}
        const visible = loginForm.hidden ? $('#reg-name') : $('#login-username');
        visible.focus();
    }, { once: true });
    API.get('/auth/me').then(() => { location.href = 'index.html'; }).catch(() => {});
})();
