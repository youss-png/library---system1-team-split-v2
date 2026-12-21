// FILE:  fronted/js/api.js
// OWNER: Member 4 (Frontend: app shell, API helper, Dashboard)
// WHAT IT DOES:
//   Defines the global object API with get(url), post(url, data), put(url, data), del(url).
//   Calls /api + url, sends data as form-encoded text, returns the JSON, and throws an Error with the server's message.
//   If the server answers 401 (not logged in) go to login.html - except for the /auth/ urls.
//   Also shows a friendly message when the server can't be reached.

/* Talks to the Java backend when served from it or when a backend URL is configured.
 * On static GitHub Pages without a configured URL, falls back to LocalAPI (localStorage) so the link works immediately. */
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
            if (param === 'reset' || param === 'local') {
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

    function readConfiguredBase() {
        const fromQuery = readQueryBase();
        if (fromQuery) return fromQuery;
        if (window.LIBRARY_API_BASE) return normalizeBase(window.LIBRARY_API_BASE);
        try {
            const stored = localStorage.getItem(BASE_KEY);
            if (stored) return normalizeBase(stored);
        } catch (e) {}
        return '';
    }

    let configuredBase = readConfiguredBase();
    let apiBase = configuredBase || '/api';

    function isStaticPagesHost() {
        return location.hostname.endsWith('.github.io');
    }

    function isLocalMode() {
        return !configuredBase && isStaticPagesHost() && typeof LocalAPI !== 'undefined';
    }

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

    async function request(method, url, data) {
        if (isLocalMode()) {
            try {
                return await LocalAPI.request(method, url, data);
            } catch (err) {
                if (err && err.status === 401 && !url.startsWith('/auth/') && !location.pathname.endsWith('login.html')) {
                    LocalAPI.clearToken();
                    location.href = 'login.html';
                }
                throw err;
            }
        }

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
                throw backendError('Backend server is not responding with JSON. Check the server URL or switch back to GitHub Pages mode.');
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
        getMode: () => (isLocalMode() ? 'local' : 'remote'),
        isStaticPagesHost,
        setBase: (raw) => {
            const trimmed = String(raw || '').trim();
            if (!trimmed || trimmed === '/api') {
                configuredBase = '';
                apiBase = '/api';
                try { localStorage.removeItem(BASE_KEY); } catch (e) {}
            } else {
                configuredBase = normalizeBase(trimmed);
                apiBase = configuredBase;
                try { localStorage.setItem(BASE_KEY, configuredBase); } catch (e) {}
            }
            setToken('');
            if (typeof LocalAPI !== 'undefined') LocalAPI.clearToken();
            return apiBase;
        },
        clearToken: () => {
            setToken('');
            if (typeof LocalAPI !== 'undefined') LocalAPI.clearToken();
        },
    };
})();
