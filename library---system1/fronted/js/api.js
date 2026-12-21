// FILE:  fronted/js/api.js
// OWNER: Member 4 (Frontend: app shell, API helper, Dashboard)
// WHAT IT DOES:
//   Defines the global object API with get(url), post(url, data), put(url, data), del(url).
//   Calls /api + url, sends data as form-encoded text, returns the JSON, and throws an Error with the server's message.
//   If the server answers 401 (not logged in) go to login.html - except for the /auth/ urls.
//   Also shows a friendly message when the server can't be reached.

/* Talks to the Java backend. Uses same-origin /api by default, or a configured backend URL when hosted separately (e.g. GitHub Pages). */
const API = (() => {
    const BASE_KEY = 'libraryApiBase';
    const TOKEN_KEY = 'libraryAuthToken';

    function normalizeBase(raw) {
        if (!raw) return '/api';
        let base = String(raw).trim().replace(/\/+$/, '');
        if (!base || base === '/api') return '/api';
        return base.endsWith('/api') ? base : base + '/api';
    }

    function readQueryBase() {
        try {
            const param = new URLSearchParams(location.search).get('api');
            if (!param) return null;
            if (param === 'reset') {
                localStorage.removeItem(BASE_KEY);
                return null;
            }
            if (/^https?:\/\//i.test(param.trim())) {
                const normalized = normalizeBase(param);
                localStorage.setItem(BASE_KEY, normalized);
                return normalized;
            }
        } catch (e) {}
        return null;
    }

    let apiBase = readQueryBase()
        || normalizeBase(window.LIBRARY_API_BASE || (() => {
            try { return localStorage.getItem(BASE_KEY); } catch (e) { return ''; }
        })());

    function getToken() {
        try { return sessionStorage.getItem(TOKEN_KEY) || ''; } catch (e) { return ''; }
    }

    function setToken(token) {
        try {
            if (token) sessionStorage.setItem(TOKEN_KEY, token);
            else sessionStorage.removeItem(TOKEN_KEY);
        } catch (e) {}
    }

    function backendError(message) {
        const err = new Error(message);
        err.isBackendMissing = true;
        return err;
    }

    function isStaticPagesHost() {
        return location.hostname.endsWith('.github.io') && apiBase === '/api';
    }

    async function request(method, url, data) {
        const headers = {};
        const token = getToken();
        if (token) headers['Authorization'] = 'Bearer ' + token;

        const options = { method, headers, credentials: 'include' };
        if (data) {
            headers['Content-Type'] = 'application/x-www-form-urlencoded; charset=UTF-8';
            options.body = new URLSearchParams(data).toString();
        }
        let res;
        try {
            res = await fetch(apiBase + url, options);
        } catch (e) {
            throw backendError("Can't reach the backend server (" + apiBase + "). Make sure the Java backend is running.");
        }

        const contentType = res.headers.get('content-type') || '';
        const isJson = contentType.includes('application/json');
        if (!isJson) {
            if (isStaticPagesHost()) {
                throw backendError('Backend is not connected. GitHub Pages only hosts static files — enter your Java backend URL or run the app at http://localhost:8080.');
            }
            throw backendError("Can't reach the backend API (HTTP " + res.status + "). Make sure the Java server is running and serving /api.");
        }

        const json = await res.json().catch(() => ({}));
        if (res.status === 401 && !url.startsWith('/auth/') && !location.pathname.endsWith('login.html')) {
            setToken('');
            location.href = 'login.html';
        }
        if (!res.ok) throw new Error(json.error || 'Request failed (HTTP ' + res.status + ')');

        if (url === '/auth/login' && json && json.token) {
            setToken(json.token);
        }
        if (url === '/auth/logout') {
            setToken('');
        }
        return json;
    }

    return {
        get: (url) => request('GET', url),
        post: (url, data) => request('POST', url, data || {}),
        put: (url, data) => request('PUT', url, data),
        del: (url) => request('DELETE', url),
        getBase: () => apiBase,
        setBase: (raw) => {
            apiBase = normalizeBase(raw);
            try {
                if (apiBase === '/api') localStorage.removeItem(BASE_KEY);
                else localStorage.setItem(BASE_KEY, apiBase);
            } catch (e) {}
            setToken('');
            return apiBase;
        },
        clearToken: () => setToken(''),
    };
})();
